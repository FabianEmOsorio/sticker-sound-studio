package com.fabianosorio.stickersoundstudio.media

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import androidx.annotation.OptIn
import androidx.media3.common.Effect
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.SpeedProvider
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.Crop
import androidx.media3.effect.OverlayEffect
import androidx.media3.effect.Presentation
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import com.fabianosorio.stickersoundstudio.model.BaseMediaSource
import com.fabianosorio.stickersoundstudio.model.StickerProjectState
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

data class ExportSuccessData(
    val contentUri: Uri,
    val fileName: String,
    val durationMs: Long,
    val sizeBytes: Long
)

@OptIn(UnstableApi::class)
class StickerExportEngine(private val context: Context) {

    private var activeTransformer: Transformer? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    private var progressRunnable: Runnable? = null

    fun export(
        state: StickerProjectState,
        onProgress: (Float, String) -> Unit,
        onSuccess: (ExportSuccessData) -> Unit,
        onError: (String) -> Unit
    ) {
        val baseMedia = state.baseMedia
        if (baseMedia == null) {
            onError("Selecciona primero un video o una imagen.")
            return
        }

        cancel()

        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val fileName = "Sticker_$timestamp.mp4"
        val tempOutputFile = File(exportDir, fileName)
        if (tempOutputFile.exists()) tempOutputFile.delete()

        val (outW, outH) = state.outputDimensions
        val finalDurationMs = state.finalDurationMs
        val effectiveSpeed = state.effectiveSpeed

        try {
            val sequences = mutableListOf<EditedMediaItemSequence>()

            // 1. Build video effects (aspect crop -> user zoom/pan crop -> speed -> overlays)
            val videoEffects = mutableListOf<Effect>()
            val baseAudioProcessors = mutableListOf<AudioProcessor>()

            // Fit base media to chosen aspect ratio first
            videoEffects.add(
                Presentation.createForWidthAndHeight(
                    outW,
                    outH,
                    Presentation.LAYOUT_SCALE_TO_FIT_WITH_CROP
                )
            )

            // Apply interactive zoom & pan crop if modified
            val crop = state.cropTransform
            if (crop.scale > 1.01f || abs(crop.offsetX) > 0.005f || abs(crop.offsetY) > 0.005f) {
                val safeScale = crop.scale.coerceIn(1f, 4f)
                val halfSpan = 1f / safeScale
                val maxCenterShift = (1f - halfSpan).coerceAtLeast(0f)
                val cx = (-crop.offsetX * 2f).coerceIn(-maxCenterShift, maxCenterShift)
                val cy = (crop.offsetY * 2f).coerceIn(-maxCenterShift, maxCenterShift)

                val left = (cx - halfSpan).coerceIn(-1f, 0.9f)
                val right = (cx + halfSpan).coerceIn(left + 0.1f, 1f)
                val bottom = (cy - halfSpan).coerceIn(-1f, 0.9f)
                val top = (cy + halfSpan).coerceIn(bottom + 0.1f, 1f)

                videoEffects.add(Crop(left, right, bottom, top))
                videoEffects.add(
                    Presentation.createForWidthAndHeight(
                        outW,
                        outH,
                        Presentation.LAYOUT_SCALE_TO_FIT
                    )
                )
            }

            // Apply synchronized speed change for video + its base audio
            if (baseMedia is BaseMediaSource.Video && abs(effectiveSpeed - 1f) > 0.02f) {
                val speedProvider = object : SpeedProvider {
                    override fun getSpeed(timeUs: Long): Float = effectiveSpeed
                    override fun getNextSpeedChangeTimeUs(timeUs: Long): Long = Long.MAX_VALUE
                }
                val speedPair = Effects.createExperimentalSpeedChangingEffect(speedProvider)
                baseAudioProcessors.add(speedPair.first)
                videoEffects.add(speedPair.second)
            }

            // Apply timed image & text overlays
            if (state.imageLayers.isNotEmpty() || state.textLayers.isNotEmpty()) {
                val compositeOverlay = TimedCanvasOverlay(
                    context = context,
                    canvasWidth = outW,
                    canvasHeight = outH,
                    imageLayers = state.imageLayers,
                    textLayers = state.textLayers
                )
                videoEffects.add(OverlayEffect(listOf(compositeOverlay)))
            }

            // Base audio layer configuration
            val baseAudioLayer = state.audioLayers.firstOrNull { it.isBaseVideoAudio }
            val keepBaseAudio = baseMedia is BaseMediaSource.Video &&
                baseMedia.hasAudio &&
                baseAudioLayer != null &&
                !baseAudioLayer.isMuted &&
                baseAudioLayer.volume > 0.01f

            if (keepBaseAudio && baseAudioLayer != null) {
                baseAudioProcessors.add(
                    OffsetGainFadeAudioProcessor(
                        startOffsetMs = 0L,
                        gain = baseAudioLayer.volume.coerceIn(0f, 2f),
                        fadeOutEnd = baseAudioLayer.fadeOutEnd,
                        maxDurationMs = finalDurationMs
                    )
                )
            }

            // Construct Base EditedMediaItem
            val baseEditedItem = when (baseMedia) {
                is BaseMediaSource.Video -> {
                    val clipConfig = MediaItem.ClippingConfiguration.Builder()
                        .setStartPositionMs(state.baseTrimStartMs.coerceAtLeast(0L))
                        .setEndPositionMs(
                            state.baseTrimEndMs.coerceAtLeast(state.baseTrimStartMs + 500L)
                        )
                        .build()
                    val mediaItem = MediaItem.Builder()
                        .setUri(baseMedia.uri)
                        .setClippingConfiguration(clipConfig)
                        .build()
                    EditedMediaItem.Builder(mediaItem)
                        .setRemoveAudio(!keepBaseAudio)
                        .setEffects(Effects(baseAudioProcessors, videoEffects))
                        .build()
                }

                is BaseMediaSource.Image -> {
                    val mediaItem = MediaItem.Builder()
                        .setUri(baseMedia.uri)
                        .build()
                    EditedMediaItem.Builder(mediaItem)
                        .setDurationUs(finalDurationMs * 1000L)
                        .setFrameRate(30)
                        .setRemoveAudio(true)
                        .setEffects(Effects(emptyList(), videoEffects))
                        .build()
                }
            }

            sequences.add(EditedMediaItemSequence.Builder(listOf(baseEditedItem)).build())

            // 2. Add each extra audio layer as its own parallel EditedMediaItemSequence
            val extraAudioLayers = state.audioLayers.filter {
                !it.isBaseVideoAudio && !it.isMuted && it.volume > 0.01f && it.startOffsetMs < finalDurationMs
            }

            for (layer in extraAudioLayers) {
                val maxPlayableMs = (finalDurationMs - layer.startOffsetMs).coerceAtLeast(250L)
                val clipStart = layer.trimStartMs.coerceAtLeast(0L)
                val clipEnd = minOf(
                    layer.trimEndMs.coerceAtLeast(clipStart + 250L),
                    clipStart + maxPlayableMs
                )

                val audioMediaItem = MediaItem.Builder()
                    .setUri(layer.uri)
                    .setClippingConfiguration(
                        MediaItem.ClippingConfiguration.Builder()
                            .setStartPositionMs(clipStart)
                            .setEndPositionMs(clipEnd)
                            .build()
                    )
                    .build()

                val processor = OffsetGainFadeAudioProcessor(
                    startOffsetMs = layer.startOffsetMs,
                    gain = layer.volume.coerceIn(0f, 2f),
                    fadeOutEnd = layer.fadeOutEnd,
                    maxDurationMs = finalDurationMs
                )

                val editedAudio = EditedMediaItem.Builder(audioMediaItem)
                    .setRemoveVideo(true)
                    .setEffects(Effects(listOf(processor), emptyList()))
                    .build()

                sequences.add(EditedMediaItemSequence.Builder(listOf(editedAudio)).build())
            }

            val composition = Composition.Builder(sequences).build()

            val transformer = Transformer.Builder(context)
                .setVideoMimeType(MimeTypes.VIDEO_H264)
                .setAudioMimeType(MimeTypes.AUDIO_AAC)
                .addListener(object : Transformer.Listener {
                    override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                        stopProgressPolling()
                        onProgress(0.95f, "Guardando en Galería...")
                        try {
                            val savedUri = saveToGallery(tempOutputFile, fileName)
                            val sizeBytes = tempOutputFile.length()
                            val resultDuration = if (exportResult.durationMs > 0) {
                                exportResult.durationMs
                            } else {
                                finalDurationMs
                            }
                            onSuccess(
                                ExportSuccessData(
                                    contentUri = savedUri,
                                    fileName = fileName,
                                    durationMs = resultDuration,
                                    sizeBytes = sizeBytes
                                )
                            )
                        } catch (e: Exception) {
                            onError("Video creado pero falló al guardar en galería: ${e.message}")
                        }
                    }

                    override fun onError(
                        composition: Composition,
                        exportResult: ExportResult,
                        exportException: ExportException
                    ) {
                        stopProgressPolling()
                        onError("Error al exportar: ${exportException.localizedMessage ?: exportException.errorCodeName}")
                    }
                })
                .build()

            activeTransformer = transformer
            onProgress(0.05f, "Procesando capas y audio...")
            transformer.start(composition, tempOutputFile.absolutePath)
            startProgressPolling(transformer, onProgress)
        } catch (e: Exception) {
            stopProgressPolling()
            onError("No se pudo iniciar la exportación: ${e.localizedMessage ?: e.javaClass.simpleName}")
        }
    }

    private fun startProgressPolling(
        transformer: Transformer,
        onProgress: (Float, String) -> Unit
    ) {
        val progressHolder = ProgressHolder()
        val runnable = object : Runnable {
            override fun run() {
                val state = transformer.getProgress(progressHolder)
                if (state == Transformer.PROGRESS_STATE_AVAILABLE) {
                    val p = (progressHolder.progress / 100f).coerceIn(0.05f, 0.92f)
                    onProgress(p, "Renderizando video (${progressHolder.progress}%)...")
                }
                mainHandler.postDelayed(this, 120L)
            }
        }
        progressRunnable = runnable
        mainHandler.postDelayed(runnable, 120L)
    }

    private fun stopProgressPolling() {
        progressRunnable?.let { mainHandler.removeCallbacks(it) }
        progressRunnable = null
    }

    fun cancel() {
        stopProgressPolling()
        try {
            activeTransformer?.cancel()
        } catch (_: Exception) {
        }
        activeTransformer = null
    }

    private fun saveToGallery(sourceFile: File, fileName: String): Uri {
        val resolver = context.contentResolver
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/StickerSoundStudio")
                put(MediaStore.Video.Media.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
                ?: throw IllegalStateException("MediaStore no devolvió URI")

            resolver.openOutputStream(uri)?.use { out ->
                FileInputStream(sourceFile).use { input ->
                    input.copyTo(out)
                }
            }
            values.clear()
            values.put(MediaStore.Video.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            uri
        } else {
            @Suppress("DEPRECATION")
            val moviesDir = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES),
                "StickerSoundStudio"
            ).apply { mkdirs() }
            val destFile = File(moviesDir, fileName)
            FileInputStream(sourceFile).use { input ->
                FileOutputStream(destFile).use { out ->
                    input.copyTo(out)
                }
            }
            val values = ContentValues().apply {
                put(MediaStore.Video.Media.TITLE, fileName)
                put(MediaStore.Video.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                put(MediaStore.Video.Media.DATA, destFile.absolutePath)
            }
            resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
                ?: Uri.fromFile(destFile)
        }
    }
}
