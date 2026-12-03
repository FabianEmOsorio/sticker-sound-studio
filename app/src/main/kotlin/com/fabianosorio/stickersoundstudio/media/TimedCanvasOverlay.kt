package com.fabianosorio.stickersoundstudio.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BitmapOverlay
import com.fabianosorio.stickersoundstudio.model.ImageOverlayLayer
import com.fabianosorio.stickersoundstudio.model.TextLayer
import com.fabianosorio.stickersoundstudio.model.TextStylePreset
import kotlin.math.min

/**
 * Composite BitmapOverlay for Media3 Transformer that renders all timed ImageOverlayLayers
 * and TextLayers onto a canvas matching the output video dimensions.
 *
 * Uses state-key caching: each unique combination of visible layers is rendered once into a
 * distinct Bitmap instance, so Media3 uploads a new GPU texture ONLY when layers appear/disappear.
 */
@OptIn(UnstableApi::class)
class TimedCanvasOverlay(
    private val context: Context,
    private val canvasWidth: Int,
    private val canvasHeight: Int,
    private val imageLayers: List<ImageOverlayLayer>,
    private val textLayers: List<TextLayer>
) : BitmapOverlay() {

    private val decodedImages: Map<String, Bitmap> by lazy {
        imageLayers.mapNotNull { layer ->
            decodeScaledBitmap(layer)?.let { layer.id to it }
        }.toMap()
    }

    private val stateBitmapCache = HashMap<String, Bitmap>()
    private val emptyBitmap: Bitmap by lazy {
        Bitmap.createBitmap(canvasWidth, canvasHeight, Bitmap.Config.ARGB_8888)
    }

    override fun getBitmap(presentationTimeUs: Long): Bitmap {
        val timeMs = presentationTimeUs / 1000L
        val activeImages = imageLayers.filter { timeMs in it.startMs..it.endMs }
        val activeTexts = textLayers.filter { timeMs in it.startMs..it.endMs }

        if (activeImages.isEmpty() && activeTexts.isEmpty()) {
            return emptyBitmap
        }

        val stateKey = buildString {
            activeImages.forEach { append("I:").append(it.id).append(';') }
            activeTexts.forEach { append("T:").append(it.id).append(';') }
        }

        return stateBitmapCache.getOrPut(stateKey) {
            renderCompositeBitmap(activeImages, activeTexts)
        }
    }

    private fun renderCompositeBitmap(
        activeImages: List<ImageOverlayLayer>,
        activeTexts: List<TextLayer>
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(canvasWidth, canvasHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // 1. Draw image overlays first
        val imagePaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        for (layer in activeImages) {
            val src = decodedImages[layer.id] ?: continue
            val targetW = canvasWidth * layer.scale.coerceIn(0.1f, 1.2f)
            val aspect = src.height.toFloat() / src.width.coerceAtLeast(1).toFloat()
            val targetH = targetW * aspect
            val cx = canvasWidth * layer.xFraction
            val cy = canvasHeight * layer.yFraction

            canvas.save()
            canvas.translate(cx, cy)
            canvas.rotate(layer.rotationDeg)
            imagePaint.alpha = (layer.alpha.coerceIn(0f, 1f) * 255).toInt()
            val dst = RectF(-targetW / 2f, -targetH / 2f, targetW / 2f, targetH / 2f)
            canvas.drawBitmap(src, null, dst, imagePaint)
            canvas.restore()
        }

        // 2. Draw text overlays on top
        for (layer in activeTexts) {
            if (layer.text.isBlank()) continue
            drawTextLayer(canvas, layer)
        }

        return bitmap
    }

    private fun drawTextLayer(canvas: Canvas, layer: TextLayer) {
        val scaleFactor = canvasWidth / 340f
        val textSizePx = layer.fontSizeSp * scaleFactor
        val maxTextWidth = (canvasWidth * 0.88f).toInt().coerceAtLeast(120)

        val fillPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = textSizePx
            color = layer.colorArgb
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            if (layer.style == TextStylePreset.NEON_CYAN) {
                setShadowLayer(14f * scaleFactor, 0f, 0f, Color.CYAN)
            } else if (layer.style == TextStylePreset.CLEAN_BOLD) {
                setShadowLayer(6f * scaleFactor, 0f, 2f * scaleFactor, 0xCC000000.toInt())
            }
        }

        val layout = StaticLayout.Builder
            .obtain(layer.text, 0, layer.text.length, fillPaint, maxTextWidth)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setIncludePad(false)
            .build()

        // Measure tightest line width for nice pill backgrounds
        var maxLineW = 0f
        for (i in 0 until layout.lineCount) {
            maxLineW = maxOf(maxLineW, layout.getLineWidth(i))
        }
        val textH = layout.height.toFloat()
        val cx = canvasWidth * layer.xFraction
        val cy = canvasHeight * layer.yFraction

        canvas.save()
        canvas.translate(cx, cy)
        canvas.rotate(layer.rotationDeg)

        // Optional pill background
        if (layer.style == TextStylePreset.PILL_DARK || layer.style == TextStylePreset.PILL_ACCENT) {
            val padH = 14f * scaleFactor
            val padV = 8f * scaleFactor
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (layer.style == TextStylePreset.PILL_DARK) {
                    0xCC12141A.toInt()
                } else {
                    0xE625D366.toInt() // WhatsApp vibrant green accent
                }
            }
            val rect = RectF(
                -maxLineW / 2f - padH,
                -textH / 2f - padV,
                maxLineW / 2f + padH,
                textH / 2f + padV
            )
            canvas.drawRoundRect(rect, 14f * scaleFactor, 14f * scaleFactor, bgPaint)
        }

        canvas.translate(-maxTextWidth / 2f, -textH / 2f)

        // Meme Classic black outline stroke
        if (layer.style == TextStylePreset.MEME_CLASSIC) {
            val strokePaint = TextPaint(fillPaint).apply {
                style = Paint.Style.STROKE
                strokeWidth = 6f * scaleFactor
                strokeJoin = Paint.Join.ROUND
                color = Color.BLACK
            }
            val strokeLayout = StaticLayout.Builder
                .obtain(layer.text, 0, layer.text.length, strokePaint, maxTextWidth)
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .setIncludePad(false)
                .build()
            strokeLayout.draw(canvas)
        }

        layout.draw(canvas)
        canvas.restore()
    }

    private fun decodeScaledBitmap(layer: ImageOverlayLayer): Bitmap? {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(layer.uri)?.use {
                BitmapFactory.decodeStream(it, null, bounds)
            }
            val maxDim = maxOf(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
            val targetMax = min(canvasWidth, 720)
            var sampleSize = 1
            while (maxDim / (sampleSize * 2) >= targetMax) {
                sampleSize *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            context.contentResolver.openInputStream(layer.uri)?.use {
                BitmapFactory.decodeStream(it, null, opts)
            }
        } catch (_: Exception) {
            null
        }
    }

    override fun release() {
        super.release()
        decodedImages.values.forEach { if (!it.isRecycled) it.recycle() }
        stateBitmapCache.values.forEach { if (!it.isRecycled) it.recycle() }
        stateBitmapCache.clear()
        if (!emptyBitmap.isRecycled) emptyBitmap.recycle()
    }
}
