package com.fabianosorio.stickersoundstudio.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fabianosorio.stickersoundstudio.ui.theme.AccentAmber
import com.fabianosorio.stickersoundstudio.ui.theme.AccentCyan
import com.fabianosorio.stickersoundstudio.ui.theme.AccentEmerald
import com.fabianosorio.stickersoundstudio.ui.theme.AccentGreen
import com.fabianosorio.stickersoundstudio.ui.theme.AccentPurple
import com.fabianosorio.stickersoundstudio.ui.theme.AccentRose
import com.fabianosorio.stickersoundstudio.ui.theme.StudioBorder
import com.fabianosorio.stickersoundstudio.ui.theme.StudioSurface
import com.fabianosorio.stickersoundstudio.ui.theme.StudioSurfaceVariant
import com.fabianosorio.stickersoundstudio.ui.theme.TextPrimary
import com.fabianosorio.stickersoundstudio.ui.theme.TextSecondary

enum class PickerTarget {
    BASE_VIDEO,
    BASE_IMAGE,
    OVERLAY_IMAGE,
    AUDIO_LAYER
}

data class SourcePickerCallbacks(
    val onPickFromPhotoPicker: () -> Unit = {},
    val onPickFromGalleryApps: () -> Unit = {},
    val onPickFromFiles: () -> Unit = {},
    val onCaptureCamera: () -> Unit = {},
    val onExtractAudioFromVideo: () -> Unit = {},
    val onRecordVoice: () -> Unit = {}
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MediaSourcePickerSheet(
    target: PickerTarget,
    callbacks: SourcePickerCallbacks,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val title = when (target) {
        PickerTarget.BASE_VIDEO -> "Elegir video base"
        PickerTarget.BASE_IMAGE -> "Elegir imagen base"
        PickerTarget.OVERLAY_IMAGE -> "Añadir imagen superpuesta"
        PickerTarget.AUDIO_LAYER -> "Añadir capa de audio"
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = StudioSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp)
                .padding(bottom = 22.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = title,
                color = TextPrimary,
                fontSize = 17.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = "Elige desde dónde quieres importar tu archivo:",
                color = TextSecondary,
                fontSize = 12.sp
            )
            Spacer(Modifier.height(2.dp))

            when (target) {
                PickerTarget.BASE_VIDEO -> {
                    PickerOptionRow(
                        icon = Icons.Rounded.PhotoLibrary,
                        title = "Galería y Google Fotos",
                        subtitle = "Selector visual rápido con álbumes y videos en la nube",
                        accent = AccentGreen,
                        onClick = { onDismiss(); callbacks.onPickFromPhotoPicker() }
                    )
                    PickerOptionRow(
                        icon = Icons.Rounded.VideoLibrary,
                        title = "Otras apps (Fotos, Drive, Galería)",
                        subtitle = "Abre el menú para elegir Google Fotos, Galería del teléfono o Drive",
                        accent = AccentCyan,
                        onClick = { onDismiss(); callbacks.onPickFromGalleryApps() }
                    )
                    PickerOptionRow(
                        icon = Icons.Rounded.FolderOpen,
                        title = "Explorador de archivos",
                        subtitle = "Carpetas Downloads, WhatsApp, Telegram o tarjeta SD",
                        accent = AccentAmber,
                        onClick = { onDismiss(); callbacks.onPickFromFiles() }
                    )
                    PickerOptionRow(
                        icon = Icons.Rounded.Videocam,
                        title = "Grabar video ahora",
                        subtitle = "Abre la cámara y pasa el clip directo al editor",
                        accent = AccentPurple,
                        onClick = { onDismiss(); callbacks.onCaptureCamera() }
                    )
                }

                PickerTarget.BASE_IMAGE, PickerTarget.OVERLAY_IMAGE -> {
                    PickerOptionRow(
                        icon = Icons.Rounded.PhotoLibrary,
                        title = "Galería y Google Fotos",
                        subtitle = "Selector visual con álbumes y fotos en la nube",
                        accent = AccentCyan,
                        onClick = { onDismiss(); callbacks.onPickFromPhotoPicker() }
                    )
                    PickerOptionRow(
                        icon = Icons.Rounded.VideoLibrary,
                        title = "Otras apps (Google Fotos, Drive, Galería)",
                        subtitle = "Elige manualmente la app de galería o nube que prefieras",
                        accent = AccentPurple,
                        onClick = { onDismiss(); callbacks.onPickFromGalleryApps() }
                    )
                    PickerOptionRow(
                        icon = Icons.Rounded.FolderOpen,
                        title = "Explorador de archivos (PNG / WEBP)",
                        subtitle = "Ideal para recortes PNG transparentes en Descargas",
                        accent = AccentAmber,
                        onClick = { onDismiss(); callbacks.onPickFromFiles() }
                    )
                    PickerOptionRow(
                        icon = Icons.Rounded.CameraAlt,
                        title = "Tomar foto ahora",
                        subtitle = "Usa la cámara y añádela al instante",
                        accent = AccentGreen,
                        onClick = { onDismiss(); callbacks.onCaptureCamera() }
                    )
                }

                PickerTarget.AUDIO_LAYER -> {
                    PickerOptionRow(
                        icon = Icons.Rounded.Audiotrack,
                        title = "Archivo de audio (MP3, M4A, WAV, OGG)",
                        subtitle = "Desde Música, Descargas, WhatsApp Audio o Google Drive",
                        accent = AccentEmerald,
                        onClick = { onDismiss(); callbacks.onPickFromFiles() }
                    )
                    PickerOptionRow(
                        icon = Icons.Rounded.Movie,
                        title = "Extraer sonido de un Video",
                        subtitle = "Elige cualquier video meme de Galería o Google Fotos y usa solo su audio",
                        accent = AccentCyan,
                        onClick = { onDismiss(); callbacks.onExtractAudioFromVideo() }
                    )
                    PickerOptionRow(
                        icon = Icons.Rounded.Mic,
                        title = "Grabar nota de voz ahora",
                        subtitle = "Graba tu propia voz o efecto de sonido directo en el estudio",
                        accent = AccentRose,
                        onClick = { onDismiss(); callbacks.onRecordVoice() }
                    )
                }
            }
        }
    }
}

@Composable
private fun PickerOptionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(StudioSurfaceVariant)
            .border(1.dp, StudioBorder, RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(accent.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Text(subtitle, color = TextSecondary, fontSize = 11.sp, lineHeight = 15.sp)
        }
    }
}
