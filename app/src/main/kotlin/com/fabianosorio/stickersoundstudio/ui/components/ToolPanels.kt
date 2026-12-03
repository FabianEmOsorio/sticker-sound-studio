package com.fabianosorio.stickersoundstudio.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import com.fabianosorio.stickersoundstudio.model.AspectPreset
import com.fabianosorio.stickersoundstudio.model.AudioLayer
import com.fabianosorio.stickersoundstudio.model.BaseMediaSource
import com.fabianosorio.stickersoundstudio.model.EditorTab
import com.fabianosorio.stickersoundstudio.model.ImageOverlayLayer
import com.fabianosorio.stickersoundstudio.model.StickerProjectState
import com.fabianosorio.stickersoundstudio.model.TextLayer
import com.fabianosorio.stickersoundstudio.model.TextStylePreset
import com.fabianosorio.stickersoundstudio.ui.StudioViewModel
import com.fabianosorio.stickersoundstudio.ui.theme.AccentAmber
import com.fabianosorio.stickersoundstudio.ui.theme.AccentCyan
import com.fabianosorio.stickersoundstudio.ui.theme.AccentEmerald
import com.fabianosorio.stickersoundstudio.ui.theme.AccentGreen
import com.fabianosorio.stickersoundstudio.ui.theme.AccentPurple
import com.fabianosorio.stickersoundstudio.ui.theme.AccentRose
import com.fabianosorio.stickersoundstudio.ui.theme.StudioBg
import com.fabianosorio.stickersoundstudio.ui.theme.StudioBorder
import com.fabianosorio.stickersoundstudio.ui.theme.StudioSurface
import com.fabianosorio.stickersoundstudio.ui.theme.StudioSurfaceVariant
import com.fabianosorio.stickersoundstudio.ui.theme.TextPrimary
import com.fabianosorio.stickersoundstudio.ui.theme.TextSecondary

@Composable
fun ToolPanelContainer(
    state: StickerProjectState,
    viewModel: StudioViewModel,
    onPickImageOverlay: () -> Unit,
    onPickAudioLayer: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(StudioBg)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        when (state.activeTab) {
            EditorTab.CROP -> CropToolPanel(state, viewModel)
            EditorTab.TIME -> TimeAndSpeedToolPanel(state, viewModel)
            EditorTab.TEXT -> TextToolPanel(state, viewModel)
            EditorTab.OVERLAYS -> ImageOverlayToolPanel(state, viewModel, onPickImageOverlay)
            EditorTab.AUDIO -> AudioMixerToolPanel(state, viewModel, onPickAudioLayer)
        }
    }
}

@Composable
private fun CropToolPanel(state: StickerProjectState, viewModel: StudioViewModel) {
    SectionLabel("Proporción y altura del área")
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        AspectPreset.entries.forEach { preset ->
            val selected = state.aspectPreset == preset
            FilterChip(
                selected = selected,
                onClick = { viewModel.setAspectPreset(preset) },
                label = { Text(preset.label, fontSize = 12.sp) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = AccentCyan.copy(alpha = 0.22f),
                    selectedLabelColor = AccentCyan
                )
            )
        }
    }

    // Direct height adjustment slider (always accessible, switches to CUSTOM smoothly!)
    LabeledSlider(
        label = "Ajustar altura del lienzo",
        valueText = "${(state.customHeightRatio * 100).toInt()}%",
        value = state.customHeightRatio,
        range = 0.55f..1.55f,
        accent = AccentCyan,
        onValueChange = { viewModel.setCustomHeightRatio(it) }
    )

    // Zoom slider (in addition to pinch gesture on canvas)
    LabeledSlider(
        label = "Zoom de recorte (o pellizca en el video)",
        valueText = String.format("%.1fx", state.cropTransform.scale),
        value = state.cropTransform.scale,
        range = 1f..4f,
        accent = AccentCyan,
        onValueChange = { s ->
            viewModel.updateCropTransform(state.cropTransform.copy(scale = s))
        }
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Switch(
                checked = state.showStickerGuide,
                onCheckedChange = { viewModel.toggleStickerGuide() },
                colors = SwitchDefaults.colors(checkedThumbColor = AccentGreen)
            )
            Spacer(Modifier.width(8.dp))
            Text("Guía de bordes de sticker", color = TextPrimary, fontSize = 13.sp)
        }
        OutlinedButton(onClick = { viewModel.resetCrop() }) {
            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("Restablecer", fontSize = 12.sp)
        }
    }
}

@Composable
private fun TimeAndSpeedToolPanel(state: StickerProjectState, viewModel: StudioViewModel) {
    SectionLabel("Límite de duración objetivo (WhatsApp)")
    val presetsSec = listOf(3, 5, 6, 8, 10)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        presetsSec.forEach { sec ->
            val ms = sec * 1000L
            val selected = state.targetDurationLimitMs == ms
            FilterChip(
                selected = selected,
                onClick = { viewModel.setTargetDurationLimit(ms) },
                label = { Text("${sec}s", fontWeight = FontWeight.Bold, fontSize = 12.sp) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = AccentGreen.copy(alpha = 0.25f),
                    selectedLabelColor = AccentGreen
                )
            )
        }
    }

    LabeledSlider(
        label = "Duración personalizada",
        valueText = formatSec(state.targetDurationLimitMs),
        value = state.targetDurationLimitMs.toFloat(),
        range = 1000f..15000f,
        accent = AccentGreen,
        onValueChange = { viewModel.setTargetDurationLimit((it / 250f).toLong() * 250L) }
    )

    // Video trim & speed controls
    val video = state.baseMedia as? BaseMediaSource.Video
    if (video != null) {
        SectionLabel("Recorte del video original (${formatSec(state.rawSelectedDurationMs)} seleccionados)")
        RangeSlider(
            value = state.baseTrimStartMs.toFloat()..state.baseTrimEndMs.toFloat(),
            onValueChange = { range ->
                viewModel.setBaseTrim(range.start.toLong(), range.endInclusive.toLong())
            },
            valueRange = 0f..video.durationMs.toFloat().coerceAtLeast(1000f),
            colors = SliderDefaults.colors(
                thumbColor = AccentCyan,
                activeTrackColor = AccentCyan,
                inactiveTrackColor = StudioSurfaceVariant
            )
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Inicio: ${formatSec(state.baseTrimStartMs)}", color = TextSecondary, fontSize = 11.sp)
            Text("Fin: ${formatSec(state.baseTrimEndMs)}", color = TextSecondary, fontSize = 11.sp)
        }

        // Auto-fit speed toggle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(StudioSurface)
                .border(1.dp, StudioBorder, RoundedCornerShape(10.dp))
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "Acelerar para ajustar al límite",
                    color = TextPrimary,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp
                )
                Text(
                    if (state.autoFitToDuration) {
                        "Velocidad calculada: ${String.format("%.2fx", state.effectiveSpeed)} → Duración final ${formatSec(state.finalDurationMs)}"
                    } else {
                        "Control manual de velocidad"
                    },
                    color = AccentGreen,
                    fontSize = 11.sp
                )
            }
            Switch(
                checked = state.autoFitToDuration,
                onCheckedChange = { viewModel.setAutoFitToDuration(it) },
                colors = SwitchDefaults.colors(checkedThumbColor = AccentGreen)
            )
        }

        if (!state.autoFitToDuration) {
            LabeledSlider(
                label = "Velocidad manual",
                valueText = String.format("%.2fx", state.manualSpeed),
                value = state.manualSpeed,
                range = 0.5f..4.0f,
                accent = AccentCyan,
                onValueChange = { viewModel.setManualSpeed(it) }
            )
        }
    } else {
        Text(
            "Modo Imagen + Audio: la imagen se mostrará durante ${formatSec(state.finalDurationMs)}.",
            color = TextSecondary,
            fontSize = 12.sp
        )
    }
}

@Composable
private fun TextToolPanel(state: StickerProjectState, viewModel: StudioViewModel) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        SectionLabel("Capas de texto (${state.textLayers.size})")
        Button(
            onClick = { viewModel.addTextLayer() },
            colors = ButtonDefaults.buttonColors(containerColor = AccentAmber, contentColor = Color.Black)
        ) {
            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("Añadir texto", fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
    }

    if (state.textLayers.isEmpty()) {
        EmptyHintCard("Toca 'Añadir texto' para crear títulos o subtítulos que aparezcan solo en los segundos que elijas.")
        return
    }

    // Layer chips
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        state.textLayers.forEachIndexed { idx, layer ->
            val selected = state.selectedTextId == layer.id
            FilterChip(
                selected = selected,
                onClick = { viewModel.selectTextLayer(layer.id) },
                label = {
                    Text(
                        layer.text.ifBlank { "Texto ${idx + 1}" }.take(14),
                        fontSize = 12.sp,
                        maxLines = 1
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = AccentAmber.copy(alpha = 0.24f),
                    selectedLabelColor = AccentAmber
                )
            )
        }
    }

    val selectedLayer = state.textLayers.firstOrNull { it.id == state.selectedTextId }
        ?: state.textLayers.first()

    // Text input + delete
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedTextField(
            value = selectedLayer.text,
            onValueChange = { newText ->
                viewModel.updateTextLayer(selectedLayer.id) { it.copy(text = newText) }
            },
            label = { Text("Texto (arrástralo en el video)", fontSize = 11.sp) },
            singleLine = false,
            maxLines = 2,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = AccentAmber,
                unfocusedBorderColor = StudioBorder,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary
            ),
            modifier = Modifier.weight(1f)
        )
        IconButton(onClick = { viewModel.removeTextLayer(selectedLayer.id) }) {
            Icon(Icons.Rounded.Delete, contentDescription = "Eliminar texto", tint = AccentRose)
        }
    }

    // Style presets
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        TextStylePreset.entries.forEach { style ->
            FilterChip(
                selected = selectedLayer.style == style,
                onClick = {
                    viewModel.updateTextLayer(selectedLayer.id) { it.copy(style = style) }
                },
                label = { Text(style.label, fontSize = 11.sp) }
            )
        }
    }

    // Color swatches
    val colors = listOf(
        0xFFFFFFFF.toInt(),
        0xFFFACC15.toInt(),
        0xFF25D366.toInt(),
        0xFF22D3EE.toInt(),
        0xFFF43F5E.toInt(),
        0xFF000000.toInt()
    )
    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("Color:", color = TextSecondary, fontSize = 12.sp)
        colors.forEach { argb ->
            val chosen = selectedLayer.colorArgb == argb
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(Color(argb))
                    .border(
                        width = if (chosen) 2.5.dp else 1.dp,
                        color = if (chosen) AccentAmber else StudioBorder,
                        shape = CircleShape
                    )
                    .clickable {
                        viewModel.updateTextLayer(selectedLayer.id) { it.copy(colorArgb = argb) }
                    }
            )
        }
    }

    LabeledSlider(
        label = "Tamaño",
        valueText = "${selectedLayer.fontSizeSp.toInt()}sp",
        value = selectedLayer.fontSizeSp,
        range = 14f..52f,
        accent = AccentAmber,
        onValueChange = { sz ->
            viewModel.updateTextLayer(selectedLayer.id) { it.copy(fontSizeSp = sz) }
        }
    )

    // Timed visibility interval!
    val totalMs = state.finalDurationMs.toFloat().coerceAtLeast(500f)
    SectionLabel("Intervalo de aparición: ${formatSec(selectedLayer.startMs)} – ${formatSec(selectedLayer.endMs)}")
    RangeSlider(
        value = selectedLayer.startMs.toFloat().coerceIn(0f, totalMs)..selectedLayer.endMs.toFloat().coerceIn(0f, totalMs),
        onValueChange = { range ->
            val s = range.start.toLong().coerceAtLeast(0L)
            val e = range.endInclusive.toLong().coerceAtLeast(s + 200L).coerceAtMost(state.finalDurationMs)
            viewModel.updateTextLayer(selectedLayer.id) { it.copy(startMs = s, endMs = e) }
        },
        valueRange = 0f..totalMs,
        colors = SliderDefaults.colors(
            thumbColor = AccentAmber,
            activeTrackColor = AccentAmber,
            inactiveTrackColor = StudioSurfaceVariant
        )
    )
}

@Composable
private fun ImageOverlayToolPanel(
    state: StickerProjectState,
    viewModel: StudioViewModel,
    onPickImageOverlay: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        SectionLabel("Imágenes superpuestas (${state.imageLayers.size})")
        Button(
            onClick = onPickImageOverlay,
            colors = ButtonDefaults.buttonColors(containerColor = AccentPurple, contentColor = Color.White)
        ) {
            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("Añadir imagen", fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
    }

    if (state.imageLayers.isEmpty()) {
        EmptyHintCard("Superpone memes, PNGs o fotos en momentos específicos de tu video. Arrástralas directo sobre el lienzo.")
        return
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        state.imageLayers.forEach { layer ->
            FilterChip(
                selected = state.selectedImageId == layer.id,
                onClick = { viewModel.selectImageLayer(layer.id) },
                label = { Text(layer.name.take(14), fontSize = 12.sp, maxLines = 1) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = AccentPurple.copy(alpha = 0.26f),
                    selectedLabelColor = AccentPurple
                )
            )
        }
    }

    val selectedLayer = state.imageLayers.firstOrNull { it.id == state.selectedImageId }
        ?: state.imageLayers.first()

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            selectedLayer.name,
            color = TextPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        IconButton(onClick = { viewModel.removeImageLayer(selectedLayer.id) }) {
            Icon(Icons.Rounded.Delete, contentDescription = "Eliminar imagen", tint = AccentRose)
        }
    }

    LabeledSlider(
        label = "Tamaño",
        valueText = "${(selectedLayer.scale * 100).toInt()}%",
        value = selectedLayer.scale,
        range = 0.12f..1.0f,
        accent = AccentPurple,
        onValueChange = { s ->
            viewModel.updateImageLayer(selectedLayer.id) { it.copy(scale = s) }
        }
    )

    LabeledSlider(
        label = "Opacidad",
        valueText = "${(selectedLayer.alpha * 100).toInt()}%",
        value = selectedLayer.alpha,
        range = 0.15f..1.0f,
        accent = AccentPurple,
        onValueChange = { a ->
            viewModel.updateImageLayer(selectedLayer.id) { it.copy(alpha = a) }
        }
    )

    LabeledSlider(
        label = "Rotación",
        valueText = "${selectedLayer.rotationDeg.toInt()}°",
        value = selectedLayer.rotationDeg,
        range = -180f..180f,
        accent = AccentPurple,
        onValueChange = { r ->
            viewModel.updateImageLayer(selectedLayer.id) { it.copy(rotationDeg = r) }
        }
    )

    val totalMs = state.finalDurationMs.toFloat().coerceAtLeast(500f)
    SectionLabel("Intervalo de aparición: ${formatSec(selectedLayer.startMs)} – ${formatSec(selectedLayer.endMs)}")
    RangeSlider(
        value = selectedLayer.startMs.toFloat().coerceIn(0f, totalMs)..selectedLayer.endMs.toFloat().coerceIn(0f, totalMs),
        onValueChange = { range ->
            val s = range.start.toLong().coerceAtLeast(0L)
            val e = range.endInclusive.toLong().coerceAtLeast(s + 200L).coerceAtMost(state.finalDurationMs)
            viewModel.updateImageLayer(selectedLayer.id) { it.copy(startMs = s, endMs = e) }
        },
        valueRange = 0f..totalMs,
        colors = SliderDefaults.colors(
            thumbColor = AccentPurple,
            activeTrackColor = AccentPurple,
            inactiveTrackColor = StudioSurfaceVariant
        )
    )
}

@Composable
private fun AudioMixerToolPanel(
    state: StickerProjectState,
    viewModel: StudioViewModel,
    onPickAudioLayer: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        SectionLabel("Mezclador de audio (${state.audioLayers.size} capas)")
        Button(
            onClick = onPickAudioLayer,
            colors = ButtonDefaults.buttonColors(containerColor = AccentEmerald, contentColor = Color.Black)
        ) {
            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("Añadir audio", fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
    }

    if (state.audioLayers.isEmpty()) {
        EmptyHintCard("Añade música, efectos de sonido o notas de voz. Puedes mezclar varias capas y ajustar el volumen de cada una por separado.")
        return
    }

    // Independent card for EVERY audio layer (individual volume 0%..200%, mute, offset, fade-out)
    state.audioLayers.forEachIndexed { index, layer ->
        AudioLayerMixerCard(
            layerIndex = index + 1,
            layer = layer,
            finalDurationMs = state.finalDurationMs,
            onUpdate = { transform -> viewModel.updateAudioLayer(layer.id, transform) },
            onDelete = { viewModel.removeAudioLayer(layer.id) }
        )
    }
}

@Composable
private fun AudioLayerMixerCard(
    layerIndex: Int,
    layer: AudioLayer,
    finalDurationMs: Long,
    onUpdate: ((AudioLayer) -> AudioLayer) -> Unit,
    onDelete: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(StudioSurface)
            .border(1.dp, StudioBorder, RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .background(AccentEmerald.copy(alpha = 0.2f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    "Capa $layerIndex",
                    color = AccentEmerald,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = layer.name,
                color = TextPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = { onUpdate { it.copy(isMuted = !it.isMuted) } },
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    imageVector = if (layer.isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                    contentDescription = "Silenciar capa",
                    tint = if (layer.isMuted) AccentRose else AccentEmerald,
                    modifier = Modifier.size(18.dp)
                )
            }
            if (!layer.isBaseVideoAudio) {
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        Icons.Rounded.Delete,
                        contentDescription = "Eliminar audio",
                        tint = AccentRose,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // Individual Volume Slider (0%..200% boost!)
        val volPercent = if (layer.isMuted) 0 else (layer.volume * 100).toInt()
        LabeledSlider(
            label = "Volumen individual",
            valueText = if (layer.isMuted) "Silenciado" else "$volPercent%",
            value = if (layer.isMuted) 0f else layer.volume,
            range = 0f..2.0f,
            accent = if (layer.isMuted) Color.Gray else AccentEmerald,
            onValueChange = { v ->
                onUpdate { it.copy(volume = v, isMuted = v < 0.01f) }
            }
        )

        // Start offset & trim for additional audio layers
        if (!layer.isBaseVideoAudio) {
            val maxOffset = (finalDurationMs - 300L).coerceAtLeast(250L)
            LabeledSlider(
                label = "Entra en el segundo",
                valueText = formatSec(layer.startOffsetMs),
                value = layer.startOffsetMs.toFloat().coerceIn(0f, maxOffset.toFloat()),
                range = 0f..maxOffset.toFloat(),
                accent = AccentCyan,
                onValueChange = { off ->
                    onUpdate { it.copy(startOffsetMs = off.toLong()) }
                }
            )

            if (layer.sourceDurationMs > 1000L) {
                val maxTrimStart = (layer.sourceDurationMs - 500L).coerceAtLeast(500L)
                LabeledSlider(
                    label = "Iniciar pista desde",
                    valueText = formatSec(layer.trimStartMs),
                    value = layer.trimStartMs.toFloat().coerceIn(0f, maxTrimStart.toFloat()),
                    range = 0f..maxTrimStart.toFloat(),
                    accent = AccentCyan,
                    onValueChange = { ts ->
                        onUpdate {
                            it.copy(
                                trimStartMs = ts.toLong(),
                                trimEndMs = it.sourceDurationMs
                            )
                        }
                    }
                )
            }
        }

        // Fade-out option
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Fade-out suave al final", color = TextSecondary, fontSize = 12.sp)
            Switch(
                checked = layer.fadeOutEnd,
                onCheckedChange = { f -> onUpdate { it.copy(fadeOutEnd = f) } },
                colors = SwitchDefaults.colors(checkedThumbColor = AccentEmerald)
            )
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        color = TextSecondary,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold
    )
}

@Composable
private fun LabeledSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    accent: Color,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, color = TextPrimary, fontSize = 12.sp)
            Text(valueText, color = accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = accent,
                activeTrackColor = accent,
                inactiveTrackColor = StudioSurfaceVariant
            ),
            modifier = Modifier.height(28.dp)
        )
    }
}

@Composable
private fun EmptyHintCard(message: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(StudioSurface)
            .border(1.dp, StudioBorder, RoundedCornerShape(10.dp))
            .padding(14.dp)
    ) {
        Text(message, color = TextSecondary, fontSize = 12.sp, lineHeight = 17.sp)
    }
}
