package com.fabianosorio.stickersoundstudio.media

import android.content.Context
import android.media.MediaPlayer
import android.media.audiofx.LoudnessEnhancer
import com.fabianosorio.stickersoundstudio.model.AudioLayer
import kotlin.math.abs
import kotlin.math.ln

/**
 * Plays additional (non-base) AudioLayers in sync with the editor timeline playhead,
 * applying each layer's individual volume (0%..200% using LoudnessEnhancer for boost > 100%).
 */
class PreviewAudioMixer(private val context: Context) {

    private data class TrackHolder(
        val layerId: String,
        val uriString: String,
        val player: MediaPlayer,
        val enhancer: LoudnessEnhancer?,
        var isPrepared: Boolean = false
    )

    private val tracks = mutableMapOf<String, TrackHolder>()

    fun syncLayers(layers: List<AudioLayer>) {
        val extraLayers = layers.filter { !it.isBaseVideoAudio }
        val activeIds = extraLayers.map { it.id }.toSet()

        // Release removed layers
        val toRemove = tracks.keys.filter { it !in activeIds }
        for (id in toRemove) {
            releaseTrack(id)
        }

        // Prepare new layers & update volumes
        for (layer in extraLayers) {
            val existing = tracks[layer.id]
            if (existing == null || existing.uriString != layer.uri.toString()) {
                releaseTrack(layer.id)
                createTrack(layer)
            } else {
                applyVolume(existing, layer)
            }
        }
    }

    private fun createTrack(layer: AudioLayer) {
        try {
            val mp = MediaPlayer()
            mp.setDataSource(context, layer.uri)
            val enhancer = try {
                LoudnessEnhancer(mp.audioSessionId)
            } catch (_: Exception) {
                null
            }
            val holder = TrackHolder(
                layerId = layer.id,
                uriString = layer.uri.toString(),
                player = mp,
                enhancer = enhancer,
                isPrepared = false
            )
            tracks[layer.id] = holder
            mp.setOnPreparedListener {
                holder.isPrepared = true
                applyVolume(holder, layer)
            }
            mp.prepareAsync()
        } catch (_: Exception) {
        }
    }

    private fun applyVolume(holder: TrackHolder, layer: AudioLayer) {
        val effectiveVol = if (layer.isMuted) 0f else layer.volume.coerceIn(0f, 2f)
        val baseVol = effectiveVol.coerceAtMost(1f)
        try {
            holder.player.setVolume(baseVol, baseVol)
            holder.enhancer?.let { enh ->
                if (effectiveVol > 1.02f) {
                    // Convert linear gain (>1.0) to millibels: 2000 * log10(gain)
                    val gainMb = (2000.0 * (ln(effectiveVol.toDouble()) / ln(10.0))).toInt()
                        .coerceIn(0, 650)
                    enh.setTargetGain(gainMb)
                    enh.enabled = true
                } else {
                    enh.enabled = false
                }
            }
        } catch (_: Exception) {
        }
    }

    fun updatePlayback(playheadMs: Long, isPlaying: Boolean, layers: List<AudioLayer>) {
        val extraLayers = layers.filter { !it.isBaseVideoAudio }
        for (layer in extraLayers) {
            val holder = tracks[layer.id] ?: continue
            if (!holder.isPrepared) continue
            applyVolume(holder, layer)

            val trackWindowEnd = layer.startOffsetMs + (layer.trimEndMs - layer.trimStartMs).coerceAtLeast(250L)
            val shouldBeActive = isPlaying && !layer.isMuted && layer.volume > 0.01f &&
                playheadMs >= layer.startOffsetMs && playheadMs < trackWindowEnd

            try {
                if (shouldBeActive) {
                    val desiredPos = (playheadMs - layer.startOffsetMs + layer.trimStartMs)
                        .coerceIn(0L, layer.sourceDurationMs)
                        .toInt()
                    if (!holder.player.isPlaying) {
                        holder.player.seekTo(desiredPos)
                        holder.player.start()
                    } else if (abs(holder.player.currentPosition - desiredPos) > 220) {
                        holder.player.seekTo(desiredPos)
                    }
                } else {
                    if (holder.player.isPlaying) {
                        holder.player.pause()
                    }
                }
            } catch (_: Exception) {
            }
        }
    }

    fun pauseAll() {
        tracks.values.forEach { holder ->
            try {
                if (holder.isPrepared && holder.player.isPlaying) {
                    holder.player.pause()
                }
            } catch (_: Exception) {
            }
        }
    }

    private fun releaseTrack(id: String) {
        tracks.remove(id)?.let { holder ->
            try {
                holder.enhancer?.release()
            } catch (_: Exception) {
            }
            try {
                holder.player.release()
            } catch (_: Exception) {
            }
        }
    }

    fun release() {
        tracks.keys.toList().forEach { releaseTrack(it) }
    }
}
