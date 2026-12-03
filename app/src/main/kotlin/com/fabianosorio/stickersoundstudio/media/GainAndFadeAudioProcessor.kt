package com.fabianosorio.stickersoundstudio.media

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Custom Media3 AudioProcessor that applies:
 * 1. Sample-accurate start offset (prepends silent PCM frames for delayed audio layers).
 * 2. Independent per-layer volume gain (0.0f..2.0f, supporting 0% to 200% boost with safe clamping).
 * 3. Optional smooth fade-out in the last 350ms of the final sticker duration.
 * 4. Hard cap at [maxDurationMs] so long audio files never stretch the sticker duration.
 */
@OptIn(UnstableApi::class)
class OffsetGainFadeAudioProcessor(
    private val startOffsetMs: Long,
    private val gain: Float,
    private val fadeOutEnd: Boolean,
    private val maxDurationMs: Long
) : BaseAudioProcessor() {

    private var bytesPerFrame: Int = 4
    private var sampleRate: Int = 44100
    private var remainingSilenceBytes: Long = 0L
    private var totalEmittedBytes: Long = 0L
    private var maxOutputBytes: Long = Long.MAX_VALUE
    private var fadeStartBytes: Long = Long.MAX_VALUE

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT) {
            return AudioProcessor.AudioFormat.NOT_SET
        }
        sampleRate = inputAudioFormat.sampleRate
        bytesPerFrame = inputAudioFormat.channelCount * 2
        val bytesPerSecond = sampleRate.toLong() * bytesPerFrame.toLong()

        remainingSilenceBytes = ((startOffsetMs.coerceAtLeast(0L) * bytesPerSecond) / 1000L)
            .let { it - (it % bytesPerFrame) }
        maxOutputBytes = ((maxDurationMs.coerceAtLeast(500L) * bytesPerSecond) / 1000L)
            .let { it - (it % bytesPerFrame) }

        val fadeDurationMs = min(350L, maxDurationMs / 3L)
        fadeStartBytes = if (fadeOutEnd && maxDurationMs > fadeDurationMs) {
            (((maxDurationMs - fadeDurationMs) * bytesPerSecond) / 1000L)
                .let { it - (it % bytesPerFrame) }
        } else {
            Long.MAX_VALUE
        }

        totalEmittedBytes = 0L
        return inputAudioFormat
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val inputRemaining = inputBuffer.remaining()
        if (inputRemaining == 0) return

        // If we already hit maxDurationMs, consume and discard extra input
        if (totalEmittedBytes >= maxOutputBytes) {
            inputBuffer.position(inputBuffer.limit())
            return
        }

        val silenceToWrite = min(remainingSilenceBytes, (maxOutputBytes - totalEmittedBytes)).toInt()
            .let { it - (it % bytesPerFrame) }
        val roomAfterSilence = (maxOutputBytes - totalEmittedBytes - silenceToWrite).coerceAtLeast(0L)
        val inputBytesToProcess = min(inputRemaining.toLong(), roomAfterSilence).toInt()
            .let { it - (it % bytesPerFrame) }

        val totalOutBytes = silenceToWrite + inputBytesToProcess
        if (totalOutBytes <= 0) {
            inputBuffer.position(inputBuffer.limit())
            return
        }

        val outBuffer = replaceOutputBuffer(totalOutBytes)

        // 1. Write leading silence for delayed layers
        if (silenceToWrite > 0) {
            val zeros = ByteArray(min(silenceToWrite, 8192))
            var left = silenceToWrite
            while (left > 0) {
                val chunk = min(left, zeros.size)
                outBuffer.put(zeros, 0, chunk)
                left -= chunk
            }
            remainingSilenceBytes -= silenceToWrite
            totalEmittedBytes += silenceToWrite
        }

        // 2. Process PCM-16 samples with per-layer gain + optional fade-out
        val fadeRangeBytes = (maxOutputBytes - fadeStartBytes).coerceAtLeast(1L).toFloat()
        var processed = 0
        while (processed < inputBytesToProcess) {
            val sample = inputBuffer.short.toInt()
            var effectiveGain = gain

            if (fadeOutEnd && totalEmittedBytes >= fadeStartBytes) {
                val fadeProgress = ((totalEmittedBytes - fadeStartBytes).toFloat() / fadeRangeBytes)
                    .coerceIn(0f, 1f)
                effectiveGain *= (1f - fadeProgress)
            }

            val scaled = (sample * effectiveGain).roundToInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            outBuffer.putShort(scaled.toShort())
            processed += 2
            totalEmittedBytes += 2
        }

        // Consume any trailing input bytes if we hit maxOutputBytes mid-buffer
        if (inputBuffer.hasRemaining()) {
            inputBuffer.position(inputBuffer.limit())
        }

        outBuffer.flip()
    }

    override fun onFlush() {
        totalEmittedBytes = 0L
        val bytesPerSecond = sampleRate.toLong() * bytesPerFrame.toLong()
        remainingSilenceBytes = ((startOffsetMs.coerceAtLeast(0L) * bytesPerSecond) / 1000L)
            .let { it - (it % bytesPerFrame) }
    }

    override fun onReset() {
        remainingSilenceBytes = 0L
        totalEmittedBytes = 0L
    }
}
