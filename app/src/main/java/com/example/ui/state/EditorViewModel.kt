package com.example.ui.state

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ClipWaveApp
import com.example.data.local.ProjectRepository
import com.example.data.model.AudioTrack
import com.example.data.model.ExportQuality
import com.example.data.model.ExportResolution
import com.example.data.model.FilterPreset
import com.example.data.model.OverlayFontStyle
import com.example.data.model.Project
import com.example.data.model.TextOverlay
import com.example.media.ExportState
import com.example.media.MediaMetadataHelper
import com.example.media.VideoExportManager
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface ToastEvent {
    data object UnsupportedFormat : ToastEvent
    data object NothingToSplit : ToastEvent
    data object NothingToExport : ToastEvent
    data object SavedToGallery : ToastEvent
    data class ExportFailed(val detail: String) : ToastEvent
}

class EditorViewModel(
    application: Application,
    private val repository: ProjectRepository
) : AndroidViewModel(application) {

    private val exportManager = VideoExportManager(application)

    private val _uiState = MutableStateFlow(EditorUiState())
    val uiState: StateFlow<EditorUiState> = _uiState.asStateFlow()

    private val _exportState = MutableStateFlow<ExportState>(ExportState.Idle)
    val exportState: StateFlow<ExportState> = _exportState.asStateFlow()

    private val _toastEvents = MutableSharedFlow<ToastEvent>(extraBufferCapacity = 8)
    val toastEvents: SharedFlow<ToastEvent> = _toastEvents.asSharedFlow()

    private var autoSaveJob: Job? = null
    private var dragSnapshotProject: Project? = null

    fun loadOrCreateProject(projectId: String?, defaultTitle: String) {
        viewModelScope.launch {
            val loaded = if (projectId != null) repository.getProject(projectId) else null
            val project = loaded ?: Project(name = defaultTitle).also {
                repository.saveProject(it)
            }
            _uiState.value = EditorUiState(
                project = project,
                selectedClipId = project.clips.firstOrNull()?.id,
                playheadMs = 0L,
                isPlaying = false,
                activePanel = ActiveToolPanel.NONE,
                undoStack = emptyList(),
                redoStack = emptyList(),
                lastSavedAt = project.updatedAt
            )
        }
    }

    fun dispatch(action: EditorAction, recordHistory: Boolean = true) {
        val current = _uiState.value
        val nextProject = reduceProject(current.project, action)
        if (nextProject == null) {
            if (action is EditorAction.SplitClipAt) {
                _toastEvents.tryEmit(ToastEvent.NothingToSplit)
            }
            return
        }

        val updatedUndo = if (recordHistory) {
            (current.undoStack + current.project).takeLast(MAX_UNDO_HISTORY)
        } else {
            current.undoStack
        }
        val updatedRedo = if (recordHistory) emptyList() else current.redoStack

        val nextSelectedClipId = when (action) {
            is EditorAction.AddClips -> action.clips.lastOrNull()?.id ?: current.selectedClipId
            is EditorAction.DeleteClip -> nextProject.clips.firstOrNull()?.id
            else -> {
                if (nextProject.clips.any { it.id == current.selectedClipId }) current.selectedClipId
                else nextProject.clips.firstOrNull()?.id
            }
        }

        val nextSelectedTextId = when (action) {
            is EditorAction.AddTextOverlay -> action.overlay.id
            is EditorAction.RemoveTextOverlay -> null
            else -> current.selectedTextId
        }

        val totalDur = nextProject.totalDurationMs
        val clampedPlayhead = current.playheadMs.coerceIn(0L, totalDur.coerceAtLeast(0L))

        _uiState.value = current.copy(
            project = nextProject,
            selectedClipId = nextSelectedClipId,
            selectedTextId = nextSelectedTextId,
            playheadMs = clampedPlayhead,
            undoStack = updatedUndo,
            redoStack = updatedRedo
        )

        scheduleAutoSave(nextProject)
    }

    /** Captures a pre-drag snapshot so continuous drags (trim/text move) create one clean undo step. */
    fun beginContinuousEdit() {
        if (dragSnapshotProject == null) {
            dragSnapshotProject = _uiState.value.project
        }
    }

    fun endContinuousEdit() {
        val snapshot = dragSnapshotProject ?: return
        dragSnapshotProject = null
        val current = _uiState.value
        if (snapshot != current.project) {
            _uiState.value = current.copy(
                undoStack = (current.undoStack + snapshot).takeLast(MAX_UNDO_HISTORY),
                redoStack = emptyList()
            )
            scheduleAutoSave(current.project)
        }
    }

    fun undo() {
        val current = _uiState.value
        val previous = current.undoStack.lastOrNull() ?: return
        val newUndo = current.undoStack.dropLast(1)
        val newRedo = (current.redoStack + current.project).takeLast(MAX_UNDO_HISTORY)
        val clampedPlayhead = current.playheadMs.coerceIn(0L, previous.totalDurationMs.coerceAtLeast(0L))
        _uiState.value = current.copy(
            project = previous,
            selectedClipId = previous.clips.firstOrNull()?.id,
            playheadMs = clampedPlayhead,
            undoStack = newUndo,
            redoStack = newRedo
        )
        scheduleAutoSave(previous)
    }

    fun redo() {
        val current = _uiState.value
        val restored = current.redoStack.lastOrNull() ?: return
        val newRedo = current.redoStack.dropLast(1)
        val newUndo = (current.undoStack + current.project).takeLast(MAX_UNDO_HISTORY)
        val clampedPlayhead = current.playheadMs.coerceIn(0L, restored.totalDurationMs.coerceAtLeast(0L))
        _uiState.value = current.copy(
            project = restored,
            selectedClipId = restored.clips.firstOrNull()?.id,
            playheadMs = clampedPlayhead,
            undoStack = newUndo,
            redoStack = newRedo
        )
        scheduleAutoSave(restored)
    }

    fun importMediaUris(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isImporting = true) }
            val imported = mutableListOf<com.example.data.model.Clip>()
            for (uri in uris) {
                val clip = MediaMetadataHelper.createClipFromUri(getApplication(), uri)
                if (clip != null) {
                    imported.add(clip)
                }
            }
            _uiState.update { it.copy(isImporting = false) }
            if (imported.isEmpty()) {
                _toastEvents.tryEmit(ToastEvent.UnsupportedFormat)
            } else {
                dispatch(EditorAction.AddClips(imported))
            }
        }
    }

    fun importAudioUri(uri: Uri) {
        viewModelScope.launch {
            val info = MediaMetadataHelper.getAudioInfo(getApplication(), uri)
            if (info == null) {
                _toastEvents.tryEmit(ToastEvent.UnsupportedFormat)
                return@launch
            }
            val (name, duration) = info
            dispatch(
                EditorAction.SetAudioTrack(
                    AudioTrack(
                        uri = uri.toString(),
                        displayName = name,
                        volume = 0.8f,
                        isMuted = false,
                        durationMs = duration
                    )
                )
            )
        }
    }

    fun importLocalStudioImage(filePath: String, label: String) {
        viewModelScope.launch {
            val clip = MediaMetadataHelper.createClipFromLocalImage(
                context = getApplication(),
                imageFile = java.io.File(filePath),
                label = label
            )
            if (clip != null) {
                dispatch(EditorAction.AddClips(listOf(clip)))
            } else {
                _toastEvents.tryEmit(ToastEvent.UnsupportedFormat)
            }
        }
    }

    fun selectClip(clipId: String) {
        _uiState.update { it.copy(selectedClipId = clipId) }
    }

    fun selectTextOverlay(overlayId: String?) {
        _uiState.update { it.copy(selectedTextId = overlayId) }
    }

    fun setPlayheadMs(positionMs: Long) {
        _uiState.update { state ->
            val maxDur = state.project.totalDurationMs.coerceAtLeast(0L)
            state.copy(playheadMs = positionMs.coerceIn(0L, maxDur))
        }
    }

    fun setPlaying(playing: Boolean) {
        _uiState.update { it.copy(isPlaying = playing) }
    }

    fun setPreviewLoading(loading: Boolean) {
        _uiState.update { it.copy(isPreviewLoading = loading) }
    }

    fun openToolPanel(panel: ActiveToolPanel) {
        if (panel == ActiveToolPanel.EXPORT && _uiState.value.project.clips.isEmpty()) {
            _toastEvents.tryEmit(ToastEvent.NothingToExport)
            return
        }
        _uiState.update { it.copy(activePanel = panel, isPlaying = false) }
    }

    fun closeToolPanel() {
        if (_exportState.value is ExportState.Exporting) {
            exportManager.cancelExport()
        }
        _exportState.value = ExportState.Idle
        _uiState.update { it.copy(activePanel = ActiveToolPanel.NONE) }
    }

    fun addDefaultText(text: String, style: OverlayFontStyle, sizeSp: Float, colorHex: Long) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        dispatch(
            EditorAction.AddTextOverlay(
                TextOverlay(
                    text = clean,
                    fontStyle = style,
                    fontSizeSp = sizeSp,
                    colorHex = colorHex,
                    xFraction = 0.5f,
                    yFraction = 0.45f
                )
            )
        )
    }

    fun startExport(resolution: ExportResolution, quality: ExportQuality) {
        val project = _uiState.value.project
        if (project.clips.isEmpty()) {
            _toastEvents.tryEmit(ToastEvent.NothingToExport)
            return
        }
        exportManager.startExport(project, resolution, quality) { newState ->
            _exportState.value = newState
            if (newState is ExportState.Error) {
                _toastEvents.tryEmit(ToastEvent.ExportFailed(newState.message))
            }
        }
    }

    fun cancelExport() {
        exportManager.cancelExport()
        _exportState.value = ExportState.Idle
    }

    fun saveExportToGallery(filePath: String) {
        viewModelScope.launch {
            val savedUri = exportManager.saveToMoviesGallery(filePath)
            if (savedUri != null) {
                _toastEvents.tryEmit(ToastEvent.SavedToGallery)
            } else {
                _toastEvents.tryEmit(ToastEvent.ExportFailed("Could not save to Movies"))
            }
        }
    }

    fun shareExportedFile(filePath: String) {
        exportManager.shareExportedFile(filePath)
    }

    private fun scheduleAutoSave(project: Project) {
        autoSaveJob?.cancel()
        autoSaveJob = viewModelScope.launch {
            delay(1000L)
            repository.saveProject(project)
            _uiState.update { it.copy(lastSavedAt = System.currentTimeMillis()) }
        }
    }

    fun flushSaveNow() {
        val project = _uiState.value.project
        viewModelScope.launch {
            repository.saveProject(project)
        }
    }

    override fun onCleared() {
        super.onCleared()
        exportManager.cancelExport()
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as ClipWaveApp
                EditorViewModel(app, app.projectRepository)
            }
        }
    }
}
