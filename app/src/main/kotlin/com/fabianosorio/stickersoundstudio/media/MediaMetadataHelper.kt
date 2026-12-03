package com.fabianosorio.stickersoundstudio.media

import android.content.Context
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import com.fabianosorio.stickersoundstudio.model.BaseMediaSource

data class AudioMetadata(
    val name: String,
    val durationMs: Long
)

object MediaMetadataHelper {

    fun getDisplayName(context: Context, uri: Uri, fallback: String = "Archivo"): String {
        return try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) cursor.getString(idx) else null
                    } else null
                } ?: fallback
        } catch (_: Exception) {
            fallback
        }
    }

    fun inspectVideo(context: Context, uri: Uri): BaseMediaSource.Video {
        val name = getDisplayName(context, uri, "Video.mp4")
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, uri)
            val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull() ?: 5000L
            val rawW = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)
                ?.toIntOrNull() ?: 720
            val rawH = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
                ?.toIntOrNull() ?: 720
            val rotation = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)
                ?.toIntOrNull() ?: 0
            val hasAudio = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_AUDIO) == "yes"

            val (w, h) = if (rotation == 90 || rotation == 270) rawH to rawW else rawW to rawH
            BaseMediaSource.Video(
                uri = uri,
                name = name,
                durationMs = durationMs.coerceAtLeast(500L),
                width = w.coerceAtLeast(1),
                height = h.coerceAtLeast(1),
                hasAudio = hasAudio
            )
        } catch (_: Exception) {
            BaseMediaSource.Video(
                uri = uri,
                name = name,
                durationMs = 5000L,
                width = 720,
                height = 720,
                hasAudio = true
            )
        } finally {
            try {
                retriever.release()
            } catch (_: Exception) {
            }
        }
    }

    fun inspectImage(context: Context, uri: Uri): BaseMediaSource.Image {
        val name = getDisplayName(context, uri, "Imagen.png")
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        try {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, options)
            }
        } catch (_: Exception) {
        }
        return BaseMediaSource.Image(
            uri = uri,
            name = name,
            width = options.outWidth.coerceAtLeast(512),
            height = options.outHeight.coerceAtLeast(512)
        )
    }

    fun inspectAudio(context: Context, uri: Uri): AudioMetadata {
        val name = getDisplayName(context, uri, "Audio.mp3")
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, uri)
            val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull() ?: 5000L
            AudioMetadata(name = name, durationMs = durationMs.coerceAtLeast(500L))
        } catch (_: Exception) {
            AudioMetadata(name = name, durationMs = 5000L)
        } finally {
            try {
                retriever.release()
            } catch (_: Exception) {
            }
        }
    }
}
