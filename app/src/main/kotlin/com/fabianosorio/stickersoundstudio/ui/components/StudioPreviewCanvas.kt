package com.fabianosorio.stickersoundstudio.ui.components

import android.graphics.Typeface
import android.view.TextureView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.exoplayer.ExoPlayer
import coil.compose.AsyncImage
import com.fabianosorio.stickersoundstudio.model.BaseMediaSource
import com.fabianosorio.stickersoundstudio.model.CropTransform
import com.fabianosorio.stickersoundstudio.model.EditorTab
import com.fabianosorio.stickersoundstudio.model.ImageOverlayLayer
import com.fabianosorio.stickersoundstudio.model.StickerProjectState
import com.fabianosorio.stickersoundstudio.model.TextLayer
import com.fabianosorio.stickersoundstudio.model.TextStylePreset
import com.fabianosorio.stickersoundstudio.ui.theme.AccentAmber
import com.fabianosorio.stickersoundstudio.ui.theme.AccentCyan
import com.fabianosorio.stickersoundstudio.ui.theme.AccentGreen
import com.fabianosorio.stickersoundstudio.ui.theme.AccentPurple
import com.fabianosorio.stickersoundstudio.ui.theme.StudioBorder
import kotlin.math.roundToInt

@Composable
fun StudioPreviewCanvas(
    state: StickerProjectState,
    exoPlayer: ExoPlayer?,
    onCropChange: (CropTransform) -> Unit,
    onSelectText: (String) -> Unit,
    onMoveText: (String, Float, Float) -> Unit,
    onSelectImage: (String) -> Unit,
    onMoveImage: (String, Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val baseMedia = state.baseMedia ?: return
    val aspect = state.effectiveAspectRatio.coerceIn(0.6f, 2.0f)
    val playhead = state.currentPlayheadMs

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxHeight()
                .aspectRatio(aspect, matchHeightConstraintsFirst = true)
                .clip(RoundedCornerShape(if (state.showStickerGuide) 22.dp else 8.dp))
                .background(Color.Black)
                .border(
                    width = 1.5.dp,
                    color = if (state.activeTab == EditorTab.CROP) AccentCyan else StudioBorder,
                    shape = RoundedCornerShape(if (state.showStickerGuide) 22.dp else 8.dp)
                )
                .pointerInput(state.activeTab, state.cropTransform) {
                    if (state.activeTab == EditorTab.CROP) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            val newScale = (state.cropTransform.scale * zoom).coerceIn(1f, 4f)
                            val w = size.width.coerceAtLeast(1).toFloat()
                            val h = size.height.coerceAtLeast(1).toFloat()
                            val newOx = (state.cropTransform.offsetX + pan.x / w).coerceIn(-0.8f, 0.8f)
                            val newOy = (state.cropTransform.offsetY + pan.y / h).coerceIn(-0.8f, 0.8f)
                            onCropChange(
                                CropTransform(
                                    scale = newScale,
                                    offsetX = newOx,
                                    offsetY = newOy
                                )
                            )
                        }
                    }
                }
        ) {
            val canvasWidthPx = with(LocalDensity.current) { maxWidth.toPx() }
            val canvasHeightPx = with(LocalDensity.current) { maxHeight.toPx() }

            // 1. Base Video or Image with interactive pan & zoom
            val transformModifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = state.cropTransform.scale
                    scaleY = state.cropTransform.scale
                    translationX = state.cropTransform.offsetX * canvasWidthPx
                    translationY = state.cropTransform.offsetY * canvasHeightPx
                }

            when (baseMedia) {
                is BaseMediaSource.Video -> {
                    if (exoPlayer != null) {
                        AndroidView(
                            factory = { ctx ->
                                TextureView(ctx).also { tv ->
                                    exoPlayer.setVideoTextureView(tv)
                                }
                            },
                            update = { tv ->
                                exoPlayer.setVideoTextureView(tv)
                            },
                            modifier = transformModifier
                        )
                        DisposableEffect(exoPlayer) {
                            onDispose {
                                exoPlayer.clearVideoTextureView(null)
                            }
                        }
                    }
                }

                is BaseMediaSource.Image -> {
                    AsyncImage(
                        model = baseMedia.uri,
                        contentDescription = baseMedia.name,
                        contentScale = ContentScale.Crop,
                        modifier = transformModifier
                    )
                }
            }

            // 2. Active Image Overlays (draggable!)
            val activeImages = state.imageLayers.filter { playhead in it.startMs..it.endMs }
            activeImages.forEach { layer ->
                DraggableImageOverlay(
                    layer = layer,
                    isSelected = state.selectedImageId == layer.id && state.activeTab == EditorTab.OVERLAYS,
                    canvasWidthPx = canvasWidthPx,
                    canvasHeightPx = canvasHeightPx,
                    onSelect = { onSelectImage(layer.id) },
                    onMove = { nx, ny -> onMoveImage(layer.id, nx, ny) }
                )
            }

            // 3. Active Text Overlays (draggable!)
            val activeTexts = state.textLayers.filter { playhead in it.startMs..it.endMs }
            activeTexts.forEach { layer ->
                DraggableTextOverlay(
                    layer = layer,
                    isSelected = state.selectedTextId == layer.id && state.activeTab == EditorTab.TEXT,
                    canvasWidthPx = canvasWidthPx,
                    canvasHeightPx = canvasHeightPx,
                    onSelect = { onSelectText(layer.id) },
                    onMove = { nx, ny -> onMoveText(layer.id, nx, ny) }
                )
            }

            // 4. Compact resolution & speed overlay pill (non-destructive)
            val (outW, outH) = state.outputDimensions
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
                    .background(Color(0xAA0B0E14), RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                val speedText = if (state.effectiveSpeed > 1.02f || state.effectiveSpeed < 0.98f) {
                    " • ${String.format("%.1fx", state.effectiveSpeed)}"
                } else ""
                Text(
                    text = "${outW}×${outH}$speedText",
                    color = Color(0xFFE2E8F0),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun DraggableImageOverlay(
    layer: ImageOverlayLayer,
    isSelected: Boolean,
    canvasWidthPx: Float,
    canvasHeightPx: Float,
    onSelect: () -> Unit,
    onMove: (Float, Float) -> Unit
) {
    val density = LocalDensity.current
    val sizeDp = with(density) { (canvasWidthPx * layer.scale).toDp() }
    val offsetX = (canvasWidthPx * layer.xFraction - (canvasWidthPx * layer.scale) / 2f).roundToInt()
    val offsetY = (canvasHeightPx * layer.yFraction - (canvasWidthPx * layer.scale) / 2f).roundToInt()

    Box(
        modifier = Modifier
            .offset { IntOffset(offsetX, offsetY) }
            .size(sizeDp)
            .rotate(layer.rotationDeg)
            .alpha(layer.alpha)
            .then(
                if (isSelected) Modifier.border(1.5.dp, AccentPurple, RoundedCornerShape(6.dp))
                else Modifier
            )
            .pointerInput(layer.id, layer.xFraction, layer.yFraction) {
                detectDragGestures(
                    onDragStart = { onSelect() }
                ) { change, dragAmount ->
                    change.consume()
                    val nx = (layer.xFraction + dragAmount.x / canvasWidthPx).coerceIn(0.05f, 0.95f)
                    val ny = (layer.yFraction + dragAmount.y / canvasHeightPx).coerceIn(0.05f, 0.95f)
                    onMove(nx, ny)
                }
            }
    ) {
        AsyncImage(
            model = layer.uri,
            contentDescription = layer.name,
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
private fun DraggableTextOverlay(
    layer: TextLayer,
    isSelected: Boolean,
    canvasWidthPx: Float,
    canvasHeightPx: Float,
    onSelect: () -> Unit,
    onMove: (Float, Float) -> Unit
) {
    val scaleFactor = (canvasWidthPx / 340f).coerceIn(0.6f, 1.4f)
    val fontSize = (layer.fontSizeSp * scaleFactor * 0.72f).sp
    val textColor = Color(layer.colorArgb)

    val bgColor = when (layer.style) {
        TextStylePreset.PILL_DARK -> Color(0xCC12141A)
        TextStylePreset.PILL_ACCENT -> AccentGreen.copy(alpha = 0.92f)
        else -> Color.Transparent
    }

    val shadow = when (layer.style) {
        TextStylePreset.MEME_CLASSIC -> Shadow(
            color = Color.Black,
            blurRadius = 6f
        )
        TextStylePreset.NEON_CYAN -> Shadow(
            color = Color.Cyan,
            blurRadius = 18f
        )
        TextStylePreset.CLEAN_BOLD -> Shadow(
            color = Color.Black.copy(alpha = 0.8f),
            blurRadius = 6f
        )
        else -> null
    }

    Box(
        modifier = Modifier
            .offset {
                // Center roughly around (xFraction, yFraction)
                val cx = (canvasWidthPx * layer.xFraction).roundToInt()
                val cy = (canvasHeightPx * layer.yFraction).roundToInt()
                IntOffset(
                    x = (cx - (canvasWidthPx * 0.42f)).roundToInt(),
                    y = (cy - 28).coerceAtLeast(0)
                )
            }
            .rotate(layer.rotationDeg)
            .pointerInput(layer.id, layer.xFraction, layer.yFraction) {
                detectDragGestures(
                    onDragStart = { onSelect() }
                ) { change, dragAmount ->
                    change.consume()
                    val nx = (layer.xFraction + dragAmount.x / canvasWidthPx).coerceIn(0.08f, 0.92f)
                    val ny = (layer.yFraction + dragAmount.y / canvasHeightPx).coerceIn(0.08f, 0.92f)
                    onMove(nx, ny)
                }
            }
            .padding(horizontal = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .background(bgColor, RoundedCornerShape(10.dp))
                .then(
                    if (isSelected) Modifier.border(1.5.dp, AccentAmber, RoundedCornerShape(10.dp))
                    else Modifier
                )
                .padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Text(
                text = layer.text.ifBlank { " " },
                style = TextStyle(
                    color = textColor,
                    fontSize = fontSize,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center,
                    shadow = shadow
                )
            )
        }
    }
}
