package com.fabianosorio.stickersoundstudio.media

import android.content.Context
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Lightweight on-device voice/sound recorder (AAC .m4a) so users can record
 * custom voiceovers or sound effects directly inside the Audio tab.
 */
class VoiceRecorderHelper(private val context: Context) {

    private var recorder: MediaRecorder? = null
    private var currentFile: File? = null

    fun startRecording(): Boolean {
        stopAndDiscard()
        return try {
            val dir = File(context.cacheDir, "recordings").apply { mkdirs() }
            val ts = SimpleDateFormat("HHmmss", Locale.US).format(Date())
            val file = File(dir, "Voz_$ts.m4a")
            currentFile = file

            val rec = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            rec.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioEncodingBitRate(128000)
                setAudioSamplingRate(44100)
                setOutputFile(file.absolutePath)
                prepare()
                start()
            }
            recorder = rec
            true
        } catch (_: Exception) {
            stopAndDiscard()
            false
        }
    }

    fun stopAndSave(): Uri? {
        val file = currentFile
        try {
            recorder?.apply {
                stop()
                release()
            }
        } catch (_: Exception) {
            recorder?.release()
        } finally {
            recorder = null
        }
        return if (file != null && file.exists() && file.length() > 0L) {
            Uri.fromFile(file)
        } else {
            null
        }
    }

    fun stopAndDiscard() {
        try {
            recorder?.stop()
        } catch (_: Exception) {
        }
        try {
            recorder?.release()
        } catch (_: Exception) {
        }
        recorder = null
        currentFile?.delete()
        currentFile = null
    }
}
