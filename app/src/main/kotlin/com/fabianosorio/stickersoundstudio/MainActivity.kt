package com.fabianosorio.stickersoundstudio

import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.mutableStateOf
import com.fabianosorio.stickersoundstudio.ui.SharedIncomingMedia
import com.fabianosorio.stickersoundstudio.ui.StudioScreen
import com.fabianosorio.stickersoundstudio.ui.theme.StickerSoundStudioTheme

class MainActivity : ComponentActivity() {

    private val incomingShareState = mutableStateOf<SharedIncomingMedia?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleIncomingIntent(intent)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        setContent {
            StickerSoundStudioTheme {
                StudioScreen(
                    incomingShare = incomingShareState.value,
                    onConsumeIncomingShare = { incomingShareState.value = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent?.action != Intent.ACTION_SEND) return
        val mimeType = intent.type ?: return
        val streamUri: Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(Intent.EXTRA_STREAM)
        }
        if (streamUri != null) {
            when {
                mimeType.startsWith("video/") -> {
                    incomingShareState.value = SharedIncomingMedia(uri = streamUri, isVideo = true)
                }
                mimeType.startsWith("image/") -> {
                    incomingShareState.value = SharedIncomingMedia(uri = streamUri, isVideo = false)
                }
            }
        }
    }
}
