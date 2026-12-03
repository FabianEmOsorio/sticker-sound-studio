package com.fabianosorio.stickersoundstudio.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.fabianosorio.stickersoundstudio.media.PreviewAudioMixer
import com.fabianosorio.stickersoundstudio.model.BaseMediaSource
import com.fabianosorio.stickersoundstudio.model.EditorTab
import com.fabianosorio.stickersoundstudio.model.ExportQuality
import com.fabianosorio.stickersoundstudio.model.ExportState
import com.fabianosorio.stickersoundstudio.model.StickerProjectState
import com.fabianosorio.stickersoundstudio.ui.components.MultiTrackTimeline
import com.fabianosorio.stickersoundstudio.ui.components.StudioPreviewCanvas
import com.fabianosorio.stickersoundstudio.ui.components.ToolPanelContainer
import com.fabianosorio.stickersoundstudio.ui.components.formatSec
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
import kotlinx.coroutines.delay

@Composable
fun StudioScreen(viewModel: StudioViewModel = viewModel()) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current

    // Universal Document Pickers (compatible with Huawei EMUI, Xiaomi MIUI/HyperOS, and Nothing OS)
    val videoPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let {
            tryPersistPermission(context, it)
            viewModel.loadBaseVideo(it)
        }
    }
    val baseImagePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let {
            tryPersistPermission(context, it)
            viewModel.loadBaseImage(it)
        }
    }
    val overlayImagePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let {
            tryPersistPermission(context, it)
            viewModel.addImageOverlay(it)
        }
    }
    val audioPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let {
            tryPersistPermission(context, it)
            viewModel.addAudioLayer(it)
        }
    }

    // Legacy storage permission only needed for Android 8-9 (API 26-28, e.g. Huawei Y9 Prime EMUI 9)
    val legacyWritePermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.startExport()
        }
    }

    val triggerExport: () -> Unit = {
        if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED
        ) {
            legacyWritePermissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        } else {
            viewModel.startExport()
        }
    }

    if (state.baseMedia == null) {
        WelcomeHomeScreen(
            onPickVideo = { videoPicker.launch(arrayOf("video/*")) },
            onPickImage = { baseImagePicker.launch(arrayOf("image/*")) }
        )
    } else {
        ActiveEditorScreen(
            state = state,
            viewModel = viewModel,
            onPickImageOverlay = { overlayImagePicker.launch(arrayOf("image/*")) },
            onPickAudioLayer = { audioPicker.launch(arrayOf("audio/*")) },
            onExportClick = triggerExport
        )
    }

    // Export Modal
    if (state.exportState !is ExportState.Idle) {
        ExportStatusDialog(
            exportState = state.exportState,
            onDismiss = { viewModel.dismissExportDialog() },
            onShare = { uri -> shareExportedVideo(context, uri) }
        )
    }
}

@Composable
private fun WelcomeHomeScreen(
    onPickVideo: () -> Unit,
    onPickImage: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(StudioBg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(22.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.padding(top = 18.dp)) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.linearGradient(listOf(AccentGreen, AccentCyan))
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = null,
                    tint = Color(0xFF061A10),
                    modifier = Modifier.size(32.dp)
                )
            }
            Spacer(Modifier.height(18.dp))
            Text(
                text = "Sticker Sound Studio",
                color = TextPrimary,
                fontSize = 28.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Crea videos cortos con sonido, texto, imágenes y mezcla de audio listos para los stickers de WhatsApp.",
                color = TextSecondary,
                fontSize = 14.sp,
                lineHeight = 20.sp
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            StartModeCard(
                title = "Crear desde Video",
                subtitle = "Recorta el área, acelera para ajustar al límite, añade textos, imágenes y más audios.",
                icon = Icons.Rounded.VideoLibrary,
                accent = AccentGreen,
                onClick = onPickVideo
            )
            StartModeCard(
                title = "Imagen + Audio",
                subtitle = "Convierte una foto o meme en sticker animado con una o varias pistas de sonido.",
                icon = Icons.Rounded.Image,
                accent = AccentCyan,
                onClick = onPickImage
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(StudioSurface)
                .border(1.dp, StudioBorder, RoundedCornerShape(14.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                "Flujo rápido hacia WhatsApp",
                color = TextPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                "1. Edita y exporta tu MP4 (se guarda directo en Galería).\n2. Abre WhatsApp → Stickers → Crear.\n3. Selecciona tu video reciente y confirma.",
                color = TextSecondary,
                fontSize = 12.sp,
                lineHeight = 18.sp
            )
        }
    }
}

@Composable
private fun StartModeCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(StudioSurface)
            .border(1.2.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
            .clickable { onClick() }
            .padding(18.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(accent.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(26.dp))
        }
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(3.dp))
            Text(subtitle, color = TextSecondary, fontSize = 12.sp, lineHeight = 17.sp)
        }
    }
}

@Composable
private fun ActiveEditorScreen(
    state: StickerProjectState,
    viewModel: StudioViewModel,
    onPickImageOverlay: () -> Unit,
    onPickAudioLayer: () -> Unit,
    onExportClick: () -> Unit
) {
    val context = LocalContext.current
    val baseMedia = state.baseMedia

    // ExoPlayer for base video preview
    val exoPlayer = remember {
        ExoPlayer.Builder(context).build().apply {
            repeatMode = Player.REPEAT_MODE_OFF
        }
    }
    val audioMixer = remember { PreviewAudioMixer(context) }

    DisposableEffect(Unit) {
        onDispose {
            audioMixer.release()
            exoPlayer.release()
        }
    }

    // Load video into ExoPlayer when baseMedia changes
    LaunchedEffect(baseMedia) {
        if (baseMedia is BaseMediaSource.Video) {
            exoPlayer.setMediaItem(MediaItem.fromUri(baseMedia.uri))
            exoPlayer.prepare()
            exoPlayer.seekTo(state.baseTrimStartMs)
        } else {
            exoPlayer.stop()
            exoPlayer.clearMediaItems()
        }
    }

    // Sync extra audio layers into PreviewAudioMixer
    LaunchedEffect(state.audioLayers) {
        audioMixer.syncLayers(state.audioLayers)
        val baseAudio = state.audioLayers.firstOrNull { it.isBaseVideoAudio }
        if (baseAudio != null) {
            exoPlayer.volume = if (baseAudio.isMuted) 0f else baseAudio.volume.coerceIn(0f, 1f)
        } else {
            exoPlayer.volume = 0f
        }
    }

    // Sync playback speed
    LaunchedEffect(state.effectiveSpeed) {
        exoPlayer.setPlaybackSpeed(state.effectiveSpeed.coerceIn(0.5f, 6f))
    }

    // Playhead loop & synchronization
    LaunchedEffect(state.isPlaying, state.finalDurationMs, state.baseTrimStartMs, state.effectiveSpeed, baseMedia) {
        if (state.isPlaying) {
            if (baseMedia is BaseMediaSource.Video) {
                val targetVideoPos = state.baseTrimStartMs + (state.currentPlayheadMs * state.effectiveSpeed).toLong()
                exoPlayer.seekTo(targetVideoPos)
                exoPlayer.playWhenReady = true
            }
            var lastTick = System.currentTimeMillis()
            while (state.isPlaying) {
                val now = System.currentTimeMillis()
                val dt = (now - lastTick).coerceIn(0L, 100L)
                lastTick = now

                val nextMs = if (baseMedia is BaseMediaSource.Video) {
                    val rawOffset = (exoPlayer.currentPosition - state.baseTrimStartMs).coerceAtLeast(0L)
                    (rawOffset / state.effectiveSpeed).toLong()
                } else {
                    state.currentPlayheadMs + dt
                }

                if (nextMs >= state.finalDurationMs) {
                    viewModel.setPlayhead(0L)
                    if (baseMedia is BaseMediaSource.Video) {
                        exoPlayer.seekTo(state.baseTrimStartMs)
                    }
                    audioMixer.updatePlayback(0L, true, state.audioLayers)
                } else {
                    viewModel.setPlayhead(nextMs)
                    audioMixer.updatePlayback(nextMs, true, state.audioLayers)
                }
                delay(33L)
            }
        } else {
            exoPlayer.playWhenReady = false
            audioMixer.pauseAll()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(StudioBg)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // 1. Top App Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { viewModel.resetProject() }) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Volver", tint = TextPrimary)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("Estudio", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Text(
                    "Duración: ${formatSec(state.finalDurationMs)} / Límite ${formatSec(state.targetDurationLimitMs)}",
                    color = TextSecondary,
                    fontSize = 11.sp
                )
            }

            // Quality quick toggle pill
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(StudioSurfaceVariant)
                    .clickable {
                        val next = if (state.exportQuality == ExportQuality.STICKER_512) {
                            ExportQuality.HD_720
                        } else {
                            ExportQuality.STICKER_512
                        }
                        viewModel.setExportQuality(next)
                    }
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                Text(
                    text = if (state.exportQuality == ExportQuality.STICKER_512) "512px" else "720px",
                    color = AccentCyan,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(Modifier.width(8.dp))

            Button(
                onClick = onExportClick,
                colors = ButtonDefaults.buttonColors(containerColor = AccentGreen, contentColor = Color(0xFF062110)),
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(4.dp))
                Text("Exportar", fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
            }
        }

        // 2. Interactive Preview Canvas (~34% height)
        StudioPreviewCanvas(
            state = state,
            exoPlayer = if (baseMedia is BaseMediaSource.Video) exoPlayer else null,
            onCropChange = { viewModel.updateCropTransform(it) },
            onSelectText = {
                viewModel.selectTextLayer(it)
                viewModel.selectTab(EditorTab.TEXT)
            },
            onMoveText = { id, nx, ny ->
                viewModel.updateTextLayer(id) { it.copy(xFraction = nx, yFraction = ny) }
            },
            onSelectImage = {
                viewModel.selectImageLayer(it)
                viewModel.selectTab(EditorTab.OVERLAYS)
            },
            onMoveImage = { id, nx, ny ->
                viewModel.updateImageLayer(id) { it.copy(xFraction = nx, yFraction = ny) }
            },
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.38f)
        )

        // 3. Multi-track Visual Timeline
        MultiTrackTimeline(
            state = state,
            onTogglePlay = { viewModel.setPlaying(!state.isPlaying) },
            onSeek = { ms ->
                viewModel.setPlayhead(ms)
                if (baseMedia is BaseMediaSource.Video) {
                    val targetPos = state.baseTrimStartMs + (ms * state.effectiveSpeed).toLong()
                    exoPlayer.seekTo(targetPos)
                }
            },
            onSelectText = { viewModel.selectTextLayer(it) },
            onSelectImage = { viewModel.selectImageLayer(it) },
            onSelectAudio = { viewModel.selectAudioLayer(it) },
            onSelectTab = { viewModel.selectTab(it) }
        )

        // 4. Contextual Tool Panel (~36% height)
        ToolPanelContainer(
            state = state,
            viewModel = viewModel,
            onPickImageOverlay = onPickImageOverlay,
            onPickAudioLayer = onPickAudioLayer,
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.42f)
        )

        // 5. Bottom Tab Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(StudioSurface)
                .border(1.dp, StudioBorder)
                .padding(vertical = 6.dp, horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            EditorTabButton(
                label = "Encuadre",
                icon = Icons.Rounded.Crop,
                selected = state.activeTab == EditorTab.CROP,
                accent = AccentCyan,
                onClick = { viewModel.selectTab(EditorTab.CROP) }
            )
            EditorTabButton(
                label = "Tiempo",
                icon = Icons.Rounded.Speed,
                selected = state.activeTab == EditorTab.TIME,
                accent = AccentGreen,
                onClick = { viewModel.selectTab(EditorTab.TIME) }
            )
            EditorTabButton(
                label = "Texto",
                icon = Icons.Rounded.TextFields,
                selected = state.activeTab == EditorTab.TEXT,
                accent = AccentAmber,
                badgeCount = state.textLayers.size,
                onClick = { viewModel.selectTab(EditorTab.TEXT) }
            )
            EditorTabButton(
                label = "Imágenes",
                icon = Icons.Rounded.Layers,
                selected = state.activeTab == EditorTab.OVERLAYS,
                accent = AccentPurple,
                badgeCount = state.imageLayers.size,
                onClick = { viewModel.selectTab(EditorTab.OVERLAYS) }
            )
            EditorTabButton(
                label = "Audio",
                icon = Icons.Rounded.Audiotrack,
                selected = state.activeTab == EditorTab.AUDIO,
                accent = AccentEmerald,
                badgeCount = state.audioLayers.size,
                onClick = { viewModel.selectTab(EditorTab.AUDIO) }
            )
        }
    }
}

@Composable
private fun EditorTabButton(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    accent: Color,
    badgeCount: Int = 0,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) accent.copy(alpha = 0.16f) else Color.Transparent)
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) accent else TextSecondary,
                modifier = Modifier.size(20.dp)
            )
            if (badgeCount > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(13.dp)
                        .clip(CircleShape)
                        .background(accent),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = badgeCount.toString(),
                        color = Color.Black,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            color = if (selected) accent else TextSecondary,
            fontSize = 10.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
        )
    }
}

@Composable
private fun ExportStatusDialog(
    exportState: ExportState,
    onDismiss: () -> Unit,
    onShare: (Uri) -> Unit
) {
    AlertDialog(
        onDismissRequest = {
            if (exportState !is ExportState.Exporting) onDismiss()
        },
        containerColor = StudioSurface,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                when (exportState) {
                    is ExportState.Exporting -> Text("Exportando Sticker...", color = TextPrimary, fontWeight = FontWeight.Bold)
                    is ExportState.Success -> {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = AccentGreen)
                        Spacer(Modifier.width(8.dp))
                        Text("¡Video listo!", color = TextPrimary, fontWeight = FontWeight.Bold)
                    }
                    is ExportState.Error -> {
                        Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = AccentRose)
                        Spacer(Modifier.width(8.dp))
                        Text("Error al exportar", color = TextPrimary, fontWeight = FontWeight.Bold)
                    }
                    ExportState.Idle -> {}
                }
            }
        },
        text = {
            when (exportState) {
                is ExportState.Exporting -> {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(exportState.statusMessage, color = TextSecondary, fontSize = 13.sp)
                        LinearProgressIndicator(
                            progress = { exportState.progress.coerceIn(0f, 1f) },
                            color = AccentGreen,
                            trackColor = StudioSurfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                is ExportState.Success -> {
                    val kb = (exportState.sizeBytes / 1024L).coerceAtLeast(1L)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "Guardado en Galería (Movies/StickerSoundStudio/${exportState.fileName}).",
                            color = TextPrimary,
                            fontSize = 13.sp
                        )
                        Text(
                            "Duración: ${formatSec(exportState.durationMs)} • Peso: ${kb} KB",
                            color = AccentGreen,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "Abre WhatsApp → Stickers → Crear y selecciona este video que aparecerá de primero en tu galería.",
                            color = TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                }
                is ExportState.Error -> {
                    Text(exportState.message, color = TextSecondary, fontSize = 13.sp)
                }
                ExportState.Idle -> {}
            }
        },
        confirmButton = {
            when (exportState) {
                is ExportState.Success -> {
                    Button(
                        onClick = { onShare(exportState.contentUri) },
                        colors = ButtonDefaults.buttonColors(containerColor = AccentGreen, contentColor = Color(0xFF062110))
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Compartir", fontWeight = FontWeight.Bold)
                    }
                }
                is ExportState.Error -> {
                    Button(onClick = onDismiss) { Text("Entendido") }
                }
                else -> {}
            }
        },
        dismissButton = {
            when (exportState) {
                is ExportState.Exporting -> {
                    TextButton(onClick = onDismiss) { Text("Cancelar", color = AccentRose) }
                }
                is ExportState.Success -> {
                    OutlinedButton(onClick = onDismiss) { Text("Seguir editando") }
                }
                else -> {}
            }
        }
    )
}

private fun tryPersistPermission(context: Context, uri: Uri) {
    try {
        context.contentResolver.takePersistableUriPermission(
            uri,
            Intent.FLAG_GRANT_READ_URI_PERMISSION
        )
    } catch (_: Exception) {
    }
}

private fun shareExportedVideo(context: Context, uri: Uri) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "video/mp4"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, "Compartir sticker video"))
}
