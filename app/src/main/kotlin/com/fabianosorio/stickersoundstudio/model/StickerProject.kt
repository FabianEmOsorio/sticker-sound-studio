package com.fabianosorio.stickersoundstudio.model

import android.net.Uri
import java.util.UUID

enum class AspectPreset(val label: String, val ratio: Float) {
    SQUARE_1_1("1:1 WhatsApp", 1f),
    PORTRAIT_4_5("4:5 Vertical", 4f / 5f),
    LANDSCAPE_16_9("16:9 Panorámico", 16f / 9f),
    CUSTOM("Altura libre", 1f)
}

enum class TextStylePreset(val label: String) {
    MEME_CLASSIC("Meme"),
    PILL_DARK("Etiqueta"),
    PILL_ACCENT("Destacado"),
    NEON_CYAN("Neón"),
    CLEAN_BOLD("Limpio")
}

enum class ExportQuality(val label: String, val baseSizePx: Int) {
    STICKER_512("512px (Ligero)", 512),
    HD_720("720px (Nítido)", 720)
}

enum class EditorTab(val label: String) {
    CROP("Encuadre"),
    TIME("Tiempo"),
    TEXT("Texto"),
    OVERLAYS("Imágenes"),
    AUDIO("Audio")
}

sealed class BaseMediaSource {
    abstract val uri: Uri
    abstract val name: String
    abstract val width: Int
    abstract val height: Int

    data class Video(
        override val uri: Uri,
        override val name: String,
        val durationMs: Long,
        override val width: Int,
        override val height: Int,
        val hasAudio: Boolean
    ) : BaseMediaSource()

    data class Image(
        override val uri: Uri,
        override val name: String,
        override val width: Int,
        override val height: Int
    ) : BaseMediaSource()
}

data class CropTransform(
    val scale: Float = 1f,
    val offsetX: Float = 0f, // Normalized -1f..1f relative to canvas width
    val offsetY: Float = 0f  // Normalized -1f..1f relative to canvas height
)

data class TextLayer(
    val id: String = UUID.randomUUID().toString(),
    val text: String = "Tu texto aquí",
    val startMs: Long = 0L,
    val endMs: Long = 5000L,
    val xFraction: Float = 0.5f, // 0f..1f
    val yFraction: Float = 0.82f, // 0f..1f
    val fontSizeSp: Float = 26f,
    val colorArgb: Int = 0xFFFFFFFF.toInt(),
    val style: TextStylePreset = TextStylePreset.MEME_CLASSIC,
    val rotationDeg: Float = 0f
)

data class ImageOverlayLayer(
    val id: String = UUID.randomUUID().toString(),
    val uri: Uri,
    val name: String,
    val startMs: Long = 0L,
    val endMs: Long = 5000L,
    val xFraction: Float = 0.5f,
    val yFraction: Float = 0.35f,
    val scale: Float = 0.38f, // Fraction of canvas width (0.12f..1.0f)
    val rotationDeg: Float = 0f,
    val alpha: Float = 1f
)

data class AudioLayer(
    val id: String = UUID.randomUUID().toString(),
    val uri: Uri,
    val name: String,
    val isBaseVideoAudio: Boolean = false,
    val volume: Float = 1f, // 0.0f..2.0f (0% to 200%)
    val isMuted: Boolean = false,
    val startOffsetMs: Long = 0L, // When this audio starts in the final sticker timeline
    val trimStartMs: Long = 0L,
    val trimEndMs: Long = 5000L,
    val sourceDurationMs: Long = 5000L,
    val fadeOutEnd: Boolean = false
)

sealed class ExportState {
    data object Idle : ExportState()
    data class Exporting(val progress: Float, val statusMessage: String) : ExportState()
    data class Success(
        val contentUri: Uri,
        val fileName: String,
        val durationMs: Long,
        val sizeBytes: Long
    ) : ExportState()
    data class Error(val message: String) : ExportState()
}

data class StickerProjectState(
    val baseMedia: BaseMediaSource? = null,
    val aspectPreset: AspectPreset = AspectPreset.SQUARE_1_1,
    val customHeightRatio: Float = 1f, // height / width when CUSTOM (0.5f..1.6f)
    val cropTransform: CropTransform = CropTransform(),
    val showStickerGuide: Boolean = true,

    // Timing & Speed
    val targetDurationLimitMs: Long = 5000L, // Selectable: 3s, 5s, 6s, 8s, 10s, custom up to 15s
    val baseTrimStartMs: Long = 0L,
    val baseTrimEndMs: Long = 5000L,
    val autoFitToDuration: Boolean = true,
    val manualSpeed: Float = 1f, // Used when autoFitToDuration == false (0.5f..4.0f)

    // Multi-layers
    val textLayers: List<TextLayer> = emptyList(),
    val imageLayers: List<ImageOverlayLayer> = emptyList(),
    val audioLayers: List<AudioLayer> = emptyList(),

    // Selection & playback UI
    val activeTab: EditorTab = EditorTab.CROP,
    val selectedTextId: String? = null,
    val selectedImageId: String? = null,
    val selectedAudioId: String? = null,
    val isPlaying: Boolean = false,
    val currentPlayheadMs: Long = 0L,

    // Export
    val exportQuality: ExportQuality = ExportQuality.STICKER_512,
    val exportState: ExportState = ExportState.Idle
) {
    /** Width / Height ratio of the output canvas */
    val effectiveAspectRatio: Float
        get() = when (aspectPreset) {
            AspectPreset.CUSTOM -> (1f / customHeightRatio.coerceIn(0.5f, 1.6f))
            else -> aspectPreset.ratio
        }

    /** Output pixel dimensions (multiples of 16 for universal Kirin/MediaTek/Snapdragon H.264 compatibility) */
    val outputDimensions: Pair<Int, Int>
        get() {
            val base = exportQuality.baseSizePx
            val aspect = effectiveAspectRatio
            val (w, h) = if (aspect >= 1f) {
                base to (base / aspect).toInt()
            } else {
                (base * aspect).toInt() to base
            }
            val alignedW = (w.coerceAtLeast(256) / 16) * 16
            val alignedH = (h.coerceAtLeast(256) / 16) * 16
            return alignedW to alignedH
        }

    /** Selected segment length of the base video before speed adjustment */
    val rawSelectedDurationMs: Long
        get() = when (baseMedia) {
            is BaseMediaSource.Video -> (baseTrimEndMs - baseTrimStartMs).coerceAtLeast(500L)
            is BaseMediaSource.Image -> targetDurationLimitMs
            null -> targetDurationLimitMs
        }

    /** Effective playback/export speed factor for base video */
    val effectiveSpeed: Float
        get() = when (baseMedia) {
            is BaseMediaSource.Video -> {
                if (autoFitToDuration) {
                    if (rawSelectedDurationMs > targetDurationLimitMs) {
                        (rawSelectedDurationMs.toFloat() / targetDurationLimitMs.toFloat()).coerceIn(1f, 6f)
                    } else {
                        1f
                    }
                } else {
                    manualSpeed.coerceIn(0.5f, 4f)
                }
            }
            else -> 1f
        }

    /** Actual duration of the exported sticker in milliseconds */
    val finalDurationMs: Long
        get() = when (baseMedia) {
            is BaseMediaSource.Video -> {
                val spedDuration = (rawSelectedDurationMs / effectiveSpeed).toLong()
                spedDuration.coerceIn(500L, targetDurationLimitMs)
            }
            is BaseMediaSource.Image -> targetDurationLimitMs.coerceIn(500L, 15000L)
            null -> targetDurationLimitMs
        }
}
