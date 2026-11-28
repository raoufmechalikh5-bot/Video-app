package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.IosShare
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.panels.FiltersPanel
import com.example.ui.components.panels.MusicPanel
import com.example.ui.components.panels.SpeedPanel
import com.example.ui.components.panels.TextPanel
import com.example.ui.components.panels.TrimPanel
import com.example.ui.components.panels.VolumePanel
import com.example.ui.i18n.AppStrings
import com.example.ui.state.ActiveToolPanel
import com.example.ui.state.EditorAction
import com.example.ui.state.EditorViewModel
import com.example.ui.state.ToastEvent
import com.example.ui.theme.ClipWaveAccent
import com.example.ui.theme.ClipWaveEmerald
import kotlinx.coroutines.flow.collectLatest

@Composable
fun EditorScreen(
    projectId: String?,
    viewModel: EditorViewModel,
    strings: AppStrings,
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val exportState by viewModel.exportState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var showRenameDialog by remember { mutableStateOf(false) }
    var showAiStudio by remember { mutableStateOf(false) }

    LaunchedEffect(projectId) {
        viewModel.loadOrCreateProject(projectId, strings.untitledProject)
    }

    LaunchedEffect(Unit) {
        viewModel.toastEvents.collectLatest { event ->
            val msg = when (event) {
                ToastEvent.UnsupportedFormat -> strings.unsupportedFormatToast
                ToastEvent.NothingToSplit -> strings.nothingToSplitToast
                ToastEvent.NothingToExport -> strings.nothingToExportToast
                ToastEvent.SavedToGallery -> strings.savedToGalleryToast
                is ToastEvent.ExportFailed -> "${strings.exportFailedToast} (${event.detail})"
            }
            snackbarHostState.showSnackbar(msg)
        }
    }

    BackHandler {
        if (showAiStudio) {
            showAiStudio = false
        } else if (uiState.activePanel != ActiveToolPanel.NONE) {
            viewModel.closeToolPanel()
        } else {
            viewModel.flushSaveNow()
            onNavigateBack()
        }
    }

    // Zero-permission Android Photo Picker for videos & images
    val mediaPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 10)
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.importMediaUris(uris)
        }
    }

    // Storage Access Framework launcher for audio tracks
    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importAudioUri(uri)
        }
    }

    val launchMediaPicker = {
        mediaPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
        )
    }

    if (showAiStudio) {
        AiStudioScreen(
            strings = strings,
            canAddToTimeline = true,
            onInsertImageToTimeline = { path, label ->
                viewModel.importLocalStudioImage(path, label)
            },
            onBack = { showAiStudio = false }
        )
        return
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            ToolBar(
                hasClips = uiState.project.clips.isNotEmpty(),
                hasSelectedClip = uiState.selectedClip != null,
                activePanel = uiState.activePanel,
                strings = strings,
                onAddClip = launchMediaPicker,
                onSplit = {
                    viewModel.dispatch(EditorAction.SplitClipAt(uiState.playheadMs))
                },
                onOpenPanel = { panel -> viewModel.openToolPanel(panel) },
                onOpenAiStudio = {
                    viewModel.setPlaying(false)
                    showAiStudio = true
                },
                onDeleteClip = {
                    uiState.selectedClip?.let { clip ->
                        viewModel.dispatch(EditorAction.DeleteClip(clip.id))
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .statusBarsPadding()
        ) {
            // Top Bar: Back, Editable Project Name, Undo/Redo, Export
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    IconButton(
                        onClick = {
                            viewModel.flushSaveNow()
                            onNavigateBack()
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("editor_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = strings.back
                        )
                    }

                    Column(
                        modifier = Modifier
                            .clickable { showRenameDialog = true }
                            .padding(horizontal = 4.dp)
                    ) {
                        Text(
                            text = uiState.project.name,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (uiState.lastSavedAt != null) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CloudDone,
                                    contentDescription = null,
                                    tint = ClipWaveEmerald,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = strings.autoSaved,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { viewModel.undo() },
                        enabled = uiState.canUndo,
                        modifier = Modifier
                            .size(44.dp)
                            .testTag("editor_undo_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Undo,
                            contentDescription = strings.undo
                        )
                    }
                    IconButton(
                        onClick = { viewModel.redo() },
                        enabled = uiState.canRedo,
                        modifier = Modifier
                            .size(44.dp)
                            .testTag("editor_redo_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Redo,
                            contentDescription = strings.redo
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Button(
                        onClick = { viewModel.openToolPanel(ActiveToolPanel.EXPORT) },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ClipWaveAccent),
                        modifier = Modifier
                            .height(40.dp)
                            .testTag("editor_export_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.IosShare,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = strings.export,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }

            // Video Preview Area (fills upper workspace cleanly)
            PreviewPlayer(
                project = uiState.project,
                playheadMs = uiState.playheadMs,
                isPlaying = uiState.isPlaying,
                selectedTextId = uiState.selectedTextId,
                strings = strings,
                onPlayPauseToggle = {
                    viewModel.setPlaying(!uiState.isPlaying)
                },
                onPlayheadChange = { pos -> viewModel.setPlayheadMs(pos) },
                onPlayingStateChange = { playing -> viewModel.setPlaying(playing) },
                onSelectTextOverlay = { id -> viewModel.selectTextOverlay(id) },
                onBeginDragText = { viewModel.beginContinuousEdit() },
                onMoveTextOverlay = { id, x, y ->
                    viewModel.dispatch(EditorAction.MoveTextOverlay(id, x, y), recordHistory = false)
                },
                onEndDragText = { viewModel.endContinuousEdit() },
                onAddFirstClip = launchMediaPicker,
                modifier = Modifier.weight(1f)
            )

            Spacer(modifier = Modifier.height(6.dp))

            // Horizontal Multi-Clip Timeline
            TimelineView(
                project = uiState.project,
                selectedClipId = uiState.selectedClip?.id,
                playheadMs = uiState.playheadMs,
                isPlaying = uiState.isPlaying,
                strings = strings,
                onSelectClip = { id -> viewModel.selectClip(id) },
                onSeekPlayhead = { pos ->
                    if (uiState.isPlaying) viewModel.setPlaying(false)
                    viewModel.setPlayheadMs(pos)
                },
                onBeginTrimDrag = { viewModel.beginContinuousEdit() },
                onTrimClip = { id, start, end ->
                    viewModel.dispatch(EditorAction.TrimClip(id, start, end), recordHistory = false)
                },
                onEndTrimDrag = { viewModel.endContinuousEdit() },
                onMoveClip = { id, delta ->
                    viewModel.dispatch(EditorAction.MoveClip(id, delta))
                },
                onOpenMusicPanel = { viewModel.openToolPanel(ActiveToolPanel.MUSIC) },
                onOpenTextPanel = { viewModel.openToolPanel(ActiveToolPanel.TEXT) }
            )
        }

        // Media import loading overlay
        if (uiState.isImporting) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.55f)),
                contentAlignment = Alignment.Center
            ) {
                Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface) {
                    Row(
                        modifier = Modifier.padding(horizontal = 22.dp, vertical = 18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = ClipWaveAccent,
                            strokeWidth = 2.5.dp
                        )
                        Text(strings.loadingPreview, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        }
    }

    // Active Bottom Sheet Tool Panel
    when (uiState.activePanel) {
        ActiveToolPanel.SPEED -> uiState.selectedClip?.let { clip ->
            SpeedPanel(
                clip = clip,
                strings = strings,
                onSpeedChange = { spd ->
                    viewModel.dispatch(EditorAction.SetClipSpeed(clip.id, spd))
                },
                onDismiss = { viewModel.closeToolPanel() }
            )
        }

        ActiveToolPanel.VOLUME -> uiState.selectedClip?.let { clip ->
            VolumePanel(
                clip = clip,
                strings = strings,
                onVolumeChange = { vol ->
                    viewModel.dispatch(EditorAction.SetClipVolume(clip.id, vol))
                },
                onToggleMute = {
                    viewModel.dispatch(EditorAction.ToggleClipMute(clip.id))
                },
                onDismiss = { viewModel.closeToolPanel() }
            )
        }

        ActiveToolPanel.TRIM -> uiState.selectedClip?.let { clip ->
            TrimPanel(
                clip = clip,
                strings = strings,
                onTrimChange = { start, end ->
                    viewModel.dispatch(EditorAction.TrimClip(clip.id, start, end))
                },
                onDismiss = { viewModel.closeToolPanel() }
            )
        }

        ActiveToolPanel.TEXT -> {
            TextPanel(
                selectedOverlay = uiState.selectedTextOverlay,
                overlays = uiState.project.textOverlays,
                strings = strings,
                onSelectOverlay = { id -> viewModel.selectTextOverlay(id) },
                onAddText = { txt, style, size, color ->
                    viewModel.addDefaultText(txt, style, size, color)
                },
                onUpdateText = { updated ->
                    viewModel.dispatch(EditorAction.UpdateTextOverlay(updated))
                },
                onRemoveText = { id ->
                    viewModel.dispatch(EditorAction.RemoveTextOverlay(id))
                },
                onDismiss = { viewModel.closeToolPanel() }
            )
        }

        ActiveToolPanel.FILTERS -> {
            FiltersPanel(
                activeFilter = uiState.project.activeFilter,
                previewThumbnailPath = uiState.project.coverThumbnailPath,
                strings = strings,
                onSelectFilter = { preset ->
                    viewModel.dispatch(EditorAction.SetFilter(preset))
                },
                onDismiss = { viewModel.closeToolPanel() }
            )
        }

        ActiveToolPanel.MUSIC -> {
            MusicPanel(
                audioTrack = uiState.project.audioTrack,
                strings = strings,
                onPickAudio = { audioPickerLauncher.launch(arrayOf("audio/*")) },
                onRemoveAudio = { viewModel.dispatch(EditorAction.SetAudioTrack(null)) },
                onVolumeChange = { vol -> viewModel.dispatch(EditorAction.SetMusicVolume(vol)) },
                onToggleMute = { viewModel.dispatch(EditorAction.ToggleMusicMute) },
                onDismiss = { viewModel.closeToolPanel() }
            )
        }

        ActiveToolPanel.EXPORT -> {
            ExportModal(
                exportState = exportState,
                strings = strings,
                onStartExport = { res, qual -> viewModel.startExport(res, qual) },
                onCancelExport = { viewModel.cancelExport() },
                onSaveToGallery = { path -> viewModel.saveExportToGallery(path) },
                onShareFile = { path -> viewModel.shareExportedFile(path) },
                onDismiss = { viewModel.closeToolPanel() }
            )
        }

        ActiveToolPanel.NONE -> Unit
    }

    if (showRenameDialog) {
        var draft by remember(uiState.project.name) { mutableStateOf(uiState.project.name) }
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            title = { Text(strings.rename) },
            text = {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    singleLine = true,
                    placeholder = { Text(strings.projectNameHint) },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.dispatch(EditorAction.RenameProject(draft))
                    showRenameDialog = false
                }) {
                    Text(strings.save)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) {
                    Text(strings.cancel)
                }
            }
        )
    }
}
