package com.fabianosorio.stickersoundstudio.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.fabianosorio.stickersoundstudio.media.MediaMetadataHelper
import com.fabianosorio.stickersoundstudio.media.StickerExportEngine
import com.fabianosorio.stickersoundstudio.model.AspectPreset
import com.fabianosorio.stickersoundstudio.model.AudioLayer
import com.fabianosorio.stickersoundstudio.model.BaseMediaSource
import com.fabianosorio.stickersoundstudio.model.CropTransform
import com.fabianosorio.stickersoundstudio.model.EditorTab
import com.fabianosorio.stickersoundstudio.model.ExportQuality
import com.fabianosorio.stickersoundstudio.model.ExportState
import com.fabianosorio.stickersoundstudio.model.ImageOverlayLayer
import com.fabianosorio.stickersoundstudio.model.StickerProjectState
import com.fabianosorio.stickersoundstudio.model.TextLayer
import com.fabianosorio.stickersoundstudio.model.TextStylePreset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class StudioViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val exportEngine = StickerExportEngine(appContext)

    private val _state = MutableStateFlow(StickerProjectState())
    val state: StateFlow<StickerProjectState> = _state.asStateFlow()

    fun loadBaseVideo(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val video = MediaMetadataHelper.inspectVideo(appContext, uri)
            val initialAudio = if (video.hasAudio) {
                listOf(
                    AudioLayer(
                        uri = video.uri,
                        name = "Audio original (Video)",
                        isBaseVideoAudio = true,
                        volume = 1f,
                        isMuted = false,
                        startOffsetMs = 0L,
                        trimStartMs = 0L,
                        trimEndMs = video.durationMs,
                        sourceDurationMs = video.durationMs
                    )
                )
            } else {
                emptyList()
            }

            _state.update {
                StickerProjectState(
                    baseMedia = video,
                    targetDurationLimitMs = 5000L,
                    baseTrimStartMs = 0L,
                    baseTrimEndMs = video.durationMs.coerceAtMost(15000L),
                    autoFitToDuration = video.durationMs > 5000L,
                    audioLayers = initialAudio,
                    selectedAudioId = initialAudio.firstOrNull()?.id,
                    activeTab = EditorTab.CROP
                )
            }
        }
    }

    fun loadBaseImage(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val image = MediaMetadataHelper.inspectImage(appContext, uri)
            _state.update {
                StickerProjectState(
                    baseMedia = image,
                    targetDurationLimitMs = 5000L,
                    baseTrimStartMs = 0L,
                    baseTrimEndMs = 5000L,
                    autoFitToDuration = false,
                    audioLayers = emptyList(),
                    activeTab = EditorTab.AUDIO // Prompt user smoothly to add audio if desired
                )
            }
        }
    }

    fun resetProject() {
        exportEngine.cancel()
        _state.value = StickerProjectState()
    }

    // --- Tabs & Playback ---
    fun selectTab(tab: EditorTab) {
        _state.update { it.copy(activeTab = tab) }
    }

    fun setPlaying(playing: Boolean) {
        _state.update { it.copy(isPlaying = playing) }
    }

    fun setPlayhead(ms: Long) {
        _state.update { st ->
            st.copy(currentPlayheadMs = ms.coerceIn(0L, st.finalDurationMs))
        }
    }

    // --- Crop & Aspect ---
    fun setAspectPreset(preset: AspectPreset) {
        _state.update { it.copy(aspectPreset = preset) }
    }

    fun setCustomHeightRatio(ratio: Float) {
        _state.update {
            it.copy(
                aspectPreset = AspectPreset.CUSTOM,
                customHeightRatio = ratio.coerceIn(0.5f, 1.6f)
            )
        }
    }

    fun updateCropTransform(transform: CropTransform) {
        _state.update {
            it.copy(
                cropTransform = transform.copy(
                    scale = transform.scale.coerceIn(1f, 4f),
                    offsetX = transform.offsetX.coerceIn(-0.8f, 0.8f),
                    offsetY = transform.offsetY.coerceIn(-0.8f, 0.8f)
                )
            )
        }
    }

    fun resetCrop() {
        _state.update { it.copy(cropTransform = CropTransform()) }
    }

    fun toggleStickerGuide() {
        _state.update { it.copy(showStickerGuide = !it.showStickerGuide) }
    }

    // --- Timing & Speed ---
    fun setTargetDurationLimit(durationMs: Long) {
        val clamped = durationMs.coerceIn(1000L, 15000L)
        _state.update { st ->
            val updated = st.copy(targetDurationLimitMs = clamped)
            val newFinal = updated.finalDurationMs
            updated.copy(
                currentPlayheadMs = updated.currentPlayheadMs.coerceAtMost(newFinal),
                textLayers = updated.textLayers.map { t ->
                    t.copy(
                        startMs = t.startMs.coerceAtMost(newFinal - 200L).coerceAtLeast(0L),
                        endMs = t.endMs.coerceAtMost(newFinal).coerceAtLeast((t.startMs + 200L).coerceAtMost(newFinal))
                    )
                },
                imageLayers = updated.imageLayers.map { img ->
                    img.copy(
                        startMs = img.startMs.coerceAtMost(newFinal - 200L).coerceAtLeast(0L),
                        endMs = img.endMs.coerceAtMost(newFinal).coerceAtLeast((img.startMs + 200L).coerceAtMost(newFinal))
                    )
                }
            )
        }
    }

    fun setBaseTrim(startMs: Long, endMs: Long) {
        _state.update { st ->
            val maxDur = (st.baseMedia as? BaseMediaSource.Video)?.durationMs ?: st.targetDurationLimitMs
            val safeStart = startMs.coerceIn(0L, (maxDur - 500L).coerceAtLeast(0L))
            val safeEnd = endMs.coerceIn(safeStart + 500L, maxDur)
            st.copy(baseTrimStartMs = safeStart, baseTrimEndMs = safeEnd, currentPlayheadMs = 0L)
        }
    }

    fun setAutoFitToDuration(enabled: Boolean) {
        _state.update { it.copy(autoFitToDuration = enabled) }
    }

    fun setManualSpeed(speed: Float) {
        _state.update { it.copy(manualSpeed = speed.coerceIn(0.5f, 4f), autoFitToDuration = false) }
    }

    // --- Text Layers ---
    fun addTextLayer() {
        _state.update { st ->
            val newLayer = TextLayer(
                text = "Texto ${st.textLayers.size + 1}",
                startMs = 0L,
                endMs = st.finalDurationMs
            )
            st.copy(
                textLayers = st.textLayers + newLayer,
                selectedTextId = newLayer.id,
                activeTab = EditorTab.TEXT
            )
        }
    }

    fun selectTextLayer(id: String?) {
        _state.update { it.copy(selectedTextId = id) }
    }

    fun updateTextLayer(id: String, transform: (TextLayer) -> TextLayer) {
        _state.update { st ->
            st.copy(textLayers = st.textLayers.map { if (it.id == id) transform(it) else it })
        }
    }

    fun removeTextLayer(id: String) {
        _state.update { st ->
            val remaining = st.textLayers.filterNot { it.id == id }
            st.copy(
                textLayers = remaining,
                selectedTextId = if (st.selectedTextId == id) remaining.lastOrNull()?.id else st.selectedTextId
            )
        }
    }

    // --- Image Overlay Layers ---
    fun addImageOverlay(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val name = MediaMetadataHelper.getDisplayName(appContext, uri, "Imagen")
            _state.update { st ->
                val newLayer = ImageOverlayLayer(
                    uri = uri,
                    name = name,
                    startMs = 0L,
                    endMs = st.finalDurationMs
                )
                st.copy(
                    imageLayers = st.imageLayers + newLayer,
                    selectedImageId = newLayer.id,
                    activeTab = EditorTab.OVERLAYS
                )
            }
        }
    }

    fun selectImageLayer(id: String?) {
        _state.update { it.copy(selectedImageId = id) }
    }

    fun updateImageLayer(id: String, transform: (ImageOverlayLayer) -> ImageOverlayLayer) {
        _state.update { st ->
            st.copy(imageLayers = st.imageLayers.map { if (it.id == id) transform(it) else it })
        }
    }

    fun removeImageLayer(id: String) {
        _state.update { st ->
            val remaining = st.imageLayers.filterNot { it.id == id }
            st.copy(
                imageLayers = remaining,
                selectedImageId = if (st.selectedImageId == id) remaining.lastOrNull()?.id else st.selectedImageId
            )
        }
    }

    // --- Audio Layers (Independent per-layer volume!) ---
    fun addAudioLayer(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val meta = MediaMetadataHelper.inspectAudio(appContext, uri)
            _state.update { st ->
                val newLayer = AudioLayer(
                    uri = uri,
                    name = meta.name,
                    isBaseVideoAudio = false,
                    volume = 1f,
                    isMuted = false,
                    startOffsetMs = 0L,
                    trimStartMs = 0L,
                    trimEndMs = meta.durationMs,
                    sourceDurationMs = meta.durationMs
                )
                st.copy(
                    audioLayers = st.audioLayers + newLayer,
                    selectedAudioId = newLayer.id,
                    activeTab = EditorTab.AUDIO
                )
            }
        }
    }

    fun selectAudioLayer(id: String?) {
        _state.update { it.copy(selectedAudioId = id) }
    }

    fun updateAudioLayer(id: String, transform: (AudioLayer) -> AudioLayer) {
        _state.update { st ->
            st.copy(audioLayers = st.audioLayers.map { if (it.id == id) transform(it) else it })
        }
    }

    fun removeAudioLayer(id: String) {
        _state.update { st ->
            val target = st.audioLayers.firstOrNull { it.id == id }
            if (target?.isBaseVideoAudio == true) return@update st
            val remaining = st.audioLayers.filterNot { it.id == id }
            st.copy(
                audioLayers = remaining,
                selectedAudioId = if (st.selectedAudioId == id) remaining.lastOrNull()?.id else st.selectedAudioId
            )
        }
    }

    // --- Export ---
    fun setExportQuality(quality: ExportQuality) {
        _state.update { it.copy(exportQuality = quality) }
    }

    fun startExport() {
        val currentState = _state.value
        _state.update {
            it.copy(
                isPlaying = false,
                exportState = ExportState.Exporting(0.02f, "Preparando exportación...")
            )
        }
        exportEngine.export(
            state = currentState,
            onProgress = { progress, msg ->
                _state.update { it.copy(exportState = ExportState.Exporting(progress, msg)) }
            },
            onSuccess = { data ->
                _state.update {
                    it.copy(
                        exportState = ExportState.Success(
                            contentUri = data.contentUri,
                            fileName = data.fileName,
                            durationMs = data.durationMs,
                            sizeBytes = data.sizeBytes
                        )
                    )
                }
            },
            onError = { err ->
                _state.update { it.copy(exportState = ExportState.Error(err)) }
            }
        )
    }

    fun dismissExportDialog() {
        exportEngine.cancel()
        _state.update { it.copy(exportState = ExportState.Idle) }
    }

    override fun onCleared() {
        super.onCleared()
        exportEngine.cancel()
    }
}
