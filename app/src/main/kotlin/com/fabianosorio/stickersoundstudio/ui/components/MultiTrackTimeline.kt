package com.fabianosorio.stickersoundstudio.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fabianosorio.stickersoundstudio.model.BaseMediaSource
import com.fabianosorio.stickersoundstudio.model.EditorTab
import com.fabianosorio.stickersoundstudio.model.StickerProjectState
import com.fabianosorio.stickersoundstudio.ui.theme.AccentAmber
import com.fabianosorio.stickersoundstudio.ui.theme.AccentCyan
import com.fabianosorio.stickersoundstudio.ui.theme.AccentEmerald
import com.fabianosorio.stickersoundstudio.ui.theme.AccentGreen
import com.fabianosorio.stickersoundstudio.ui.theme.AccentPurple
import com.fabianosorio.stickersoundstudio.ui.theme.StudioBorder
import com.fabianosorio.stickersoundstudio.ui.theme.StudioSurface
import com.fabianosorio.stickersoundstudio.ui.theme.StudioSurfaceVariant
import com.fabianosorio.stickersoundstudio.ui.theme.TextPrimary
import com.fabianosorio.stickersoundstudio.ui.theme.TextSecondary

@Composable
fun MultiTrackTimeline(
    state: StickerProjectState,
    onTogglePlay: () -> Unit,
    onSeek: (Long) -> Unit,
    onSelectText: (String) -> Unit,
    onSelectImage: (String) -> Unit,
    onSelectAudio: (String) -> Unit,
    onSelectTab: (EditorTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val totalMs = state.finalDurationMs.coerceAtLeast(500L)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(StudioSurface)
            .border(width = 1.dp, color = StudioBorder)
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        // Play controls + scrubber + time readout
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onTogglePlay,
                modifier = Modifier
                    .size(34.dp)
                    .background(AccentGreen, CircleShape)
            ) {
                Icon(
                    imageVector = if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (state.isPlaying) "Pausar" else "Reproducir",
                    tint = Color(0xFF062110),
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(Modifier.width(8.dp))

            Slider(
                value = state.currentPlayheadMs.toFloat().coerceIn(0f, totalMs.toFloat()),
                onValueChange = { onSeek(it.toLong()) },
                valueRange = 0f..totalMs.toFloat(),
                colors = SliderDefaults.colors(
                    thumbColor = AccentGreen,
                    activeTrackColor = AccentGreen,
                    inactiveTrackColor = StudioSurfaceVariant
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(26.dp)
            )

            Spacer(Modifier.width(8.dp))

            Text(
                text = "${formatSec(state.currentPlayheadMs)} / ${formatSec(totalMs)}",
                color = TextPrimary,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        Spacer(Modifier.height(6.dp))

        // Compact multi-track visual strips
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            // Base track
            val baseLabel = when (val m = state.baseMedia) {
                is BaseMediaSource.Video -> "Video: ${m.name}"
                is BaseMediaSource.Image -> "Imagen: ${m.name}"
                null -> "Base"
            }
            TrackBarRow(
                label = baseLabel,
                startFraction = 0f,
                endFraction = 1f,
                playheadFraction = (state.currentPlayheadMs.toFloat() / totalMs).coerceIn(0f, 1f),
                color = AccentCyan,
                isSelected = state.activeTab == EditorTab.TIME || state.activeTab == EditorTab.CROP,
                onClick = { onSelectTab(EditorTab.TIME) }
            )

            // Image overlay tracks (show up to 2 compactly, or all)
            state.imageLayers.forEach { img ->
                TrackBarRow(
                    label = "Img: ${img.name}",
                    startFraction = (img.startMs.toFloat() / totalMs).coerceIn(0f, 1f),
                    endFraction = (img.endMs.toFloat() / totalMs).coerceIn(0f, 1f),
                    playheadFraction = (state.currentPlayheadMs.toFloat() / totalMs).coerceIn(0f, 1f),
                    color = AccentPurple,
                    isSelected = state.selectedImageId == img.id && state.activeTab == EditorTab.OVERLAYS,
                    onClick = {
                        onSelectImage(img.id)
                        onSelectTab(EditorTab.OVERLAYS)
                    }
                )
            }

            // Text tracks
            state.textLayers.forEach { txt ->
                TrackBarRow(
                    label = "T: ${txt.text.ifBlank { "(vacío)" }}",
                    startFraction = (txt.startMs.toFloat() / totalMs).coerceIn(0f, 1f),
                    endFraction = (txt.endMs.toFloat() / totalMs).coerceIn(0f, 1f),
                    playheadFraction = (state.currentPlayheadMs.toFloat() / totalMs).coerceIn(0f, 1f),
                    color = AccentAmber,
                    isSelected = state.selectedTextId == txt.id && state.activeTab == EditorTab.TEXT,
                    onClick = {
                        onSelectText(txt.id)
                        onSelectTab(EditorTab.TEXT)
                    }
                )
            }

            // Audio tracks with volume badge
            state.audioLayers.forEach { aud ->
                val volTag = if (aud.isMuted) "Silencio" else "${(aud.volume * 100).toInt()}%"
                val audStart = (aud.startOffsetMs.toFloat() / totalMs).coerceIn(0f, 1f)
                val audClipDur = if (aud.isBaseVideoAudio) totalMs else (aud.trimEndMs - aud.trimStartMs)
                val audEnd = ((aud.startOffsetMs + audClipDur).toFloat() / totalMs).coerceIn(audStart + 0.05f, 1f)
                TrackBarRow(
                    label = "${aud.name} ($volTag)",
                    startFraction = audStart,
                    endFraction = audEnd,
                    playheadFraction = (state.currentPlayheadMs.toFloat() / totalMs).coerceIn(0f, 1f),
                    color = if (aud.isMuted) Color(0xFF475569) else AccentEmerald,
                    isSelected = state.selectedAudioId == aud.id && state.activeTab == EditorTab.AUDIO,
                    onClick = {
                        onSelectAudio(aud.id)
                        onSelectTab(EditorTab.AUDIO)
                    }
                )
            }
        }
    }
}

@Composable
private fun TrackBarRow(
    label: String,
    startFraction: Float,
    endFraction: Float,
    playheadFraction: Float,
    color: Color,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val safeStart = startFraction.coerceIn(0f, 0.95f)
    val safeEnd = endFraction.coerceIn(safeStart + 0.05f, 1f)

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(22.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(StudioSurfaceVariant)
            .clickable { onClick() }
    ) {
        val totalW = maxWidth
        val barOffset = totalW * safeStart
        val barWidth = (totalW * (safeEnd - safeStart)).coerceAtLeast(24.dp)

        // Active interval segment
        Box(
            modifier = Modifier
                .offset(x = barOffset)
                .width(barWidth)
                .fillMaxHeight()
                .clip(RoundedCornerShape(6.dp))
                .background(color.copy(alpha = if (isSelected) 0.36f else 0.22f))
                .border(
                    width = if (isSelected) 1.2.dp else 0.7.dp,
                    color = color.copy(alpha = if (isSelected) 1f else 0.6f),
                    shape = RoundedCornerShape(6.dp)
                )
                .padding(horizontal = 6.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Text(
                text = label,
                color = TextPrimary,
                fontSize = 10.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        // Playhead indicator needle
        Box(
            modifier = Modifier
                .offset(x = totalW * playheadFraction)
                .width(2.dp)
                .fillMaxHeight()
                .background(Color.White.copy(alpha = 0.85f))
        )
    }
}

fun formatSec(ms: Long): String {
    return String.format("%.1fs", ms / 1000f)
}
