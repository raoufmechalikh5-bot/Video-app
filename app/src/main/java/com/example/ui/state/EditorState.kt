package com.example.ui.state

import com.example.data.model.AudioTrack
import com.example.data.model.Clip
import com.example.data.model.FilterPreset
import com.example.data.model.Project
import com.example.data.model.TextOverlay

enum class ActiveToolPanel {
    NONE,
    TRIM,
    SPEED,
    VOLUME,
    TEXT,
    FILTERS,
    MUSIC,
    EXPORT
}

data class EditorUiState(
    val project: Project = Project(name = "Untitled Edit"),
    val selectedClipId: String? = null,
    val selectedTextId: String? = null,
    val playheadMs: Long = 0L,
    val isPlaying: Boolean = false,
    val isPreviewLoading: Boolean = false,
    val isImporting: Boolean = false,
    val activePanel: ActiveToolPanel = ActiveToolPanel.NONE,
    val undoStack: List<Project> = emptyList(),
    val redoStack: List<Project> = emptyList(),
    val lastSavedAt: Long? = null
) {
    val canUndo: Boolean get() = undoStack.isNotEmpty()
    val canRedo: Boolean get() = redoStack.isNotEmpty()
    val selectedClip: Clip? get() = project.clips.firstOrNull { it.id == selectedClipId } ?: project.clips.firstOrNull()
    val selectedTextOverlay: TextOverlay? get() = project.textOverlays.firstOrNull { it.id == selectedTextId }
}

sealed interface EditorAction {
    data class AddClips(val clips: List<Clip>) : EditorAction
    data class SplitClipAt(val timelinePositionMs: Long) : EditorAction
    data class TrimClip(val clipId: String, val trimStartMs: Long, val trimEndMs: Long) : EditorAction
    data class MoveClip(val clipId: String, val deltaIndex: Int) : EditorAction
    data class ReorderClips(val fromIndex: Int, val toIndex: Int) : EditorAction
    data class SetClipSpeed(val clipId: String, val speed: Float) : EditorAction
    data class SetClipVolume(val clipId: String, val volume: Float) : EditorAction
    data class ToggleClipMute(val clipId: String) : EditorAction
    data class DeleteClip(val clipId: String) : EditorAction
    data class SetFilter(val filterPreset: FilterPreset) : EditorAction
    data class AddTextOverlay(val overlay: TextOverlay) : EditorAction
    data class UpdateTextOverlay(val overlay: TextOverlay) : EditorAction
    data class MoveTextOverlay(val id: String, val xFraction: Float, val yFraction: Float) : EditorAction
    data class RemoveTextOverlay(val id: String) : EditorAction
    data class SetAudioTrack(val audioTrack: AudioTrack?) : EditorAction
    data class SetMusicVolume(val volume: Float) : EditorAction
    data object ToggleMusicMute : EditorAction
    data class RenameProject(val name: String) : EditorAction
}

const val MAX_UNDO_HISTORY = 30

/**
 * Pure reducer applying an [EditorAction] to [Project] and returning the updated [Project],
 * or null if the action is a no-op (e.g. split outside any clip).
 */
fun reduceProject(project: Project, action: EditorAction): Project? {
    return when (action) {
        is EditorAction.AddClips -> {
            if (action.clips.isEmpty()) return null
            project.copy(clips = project.clips + action.clips)
        }

        is EditorAction.SplitClipAt -> {
            var cursor = 0L
            val targetIdx = project.clips.indexOfFirst { clip ->
                val end = cursor + clip.effectiveDurationMs
                val inside = action.timelinePositionMs > cursor + 250L && action.timelinePositionMs < end - 250L
                cursor = end
                inside
            }
            if (targetIdx < 0) return null

            // Recompute clip start offset on timeline
            val clipStartOnTimeline = project.clips.take(targetIdx).sumOf { it.effectiveDurationMs }
            val clip = project.clips[targetIdx]
            val offsetInClipTimelineMs = action.timelinePositionMs - clipStartOnTimeline
            val splitSourceOffsetMs = (offsetInClipTimelineMs * clip.speed).toLong()
            val splitSourceMs = (clip.trimStartMs + splitSourceOffsetMs)
                .coerceIn(clip.trimStartMs + 250L, clip.trimEndMs - 250L)

            if (splitSourceMs <= clip.trimStartMs + 200L || splitSourceMs >= clip.trimEndMs - 200L) {
                return null
            }

            val firstHalf = clip.copy(trimEndMs = splitSourceMs)
            val secondHalf = clip.copy(
                id = java.util.UUID.randomUUID().toString(),
                trimStartMs = splitSourceMs
            )
            val newClips = project.clips.toMutableList().apply {
                removeAt(targetIdx)
                add(targetIdx, firstHalf)
                add(targetIdx + 1, secondHalf)
            }
            project.copy(clips = newClips)
        }

        is EditorAction.TrimClip -> {
            val idx = project.clips.indexOfFirst { it.id == action.clipId }
            if (idx < 0) return null
            val clip = project.clips[idx]
            val safeStart = action.trimStartMs.coerceIn(0L, (clip.sourceDurationMs - 300L).coerceAtLeast(0L))
            val safeEnd = action.trimEndMs.coerceIn(safeStart + 300L, clip.sourceDurationMs.coerceAtLeast(300L))
            if (safeStart == clip.trimStartMs && safeEnd == clip.trimEndMs) return null
            val updated = project.clips.toMutableList().apply {
                set(idx, clip.copy(trimStartMs = safeStart, trimEndMs = safeEnd))
            }
            project.copy(clips = updated)
        }

        is EditorAction.MoveClip -> {
            val fromIdx = project.clips.indexOfFirst { it.id == action.clipId }
            val toIdx = fromIdx + action.deltaIndex
            if (fromIdx < 0 || toIdx !in project.clips.indices) return null
            val updated = project.clips.toMutableList().apply {
                val item = removeAt(fromIdx)
                add(toIdx, item)
            }
            project.copy(clips = updated)
        }

        is EditorAction.ReorderClips -> {
            if (action.fromIndex !in project.clips.indices ||
                action.toIndex !in project.clips.indices ||
                action.fromIndex == action.toIndex
            ) return null
            val updated = project.clips.toMutableList().apply {
                val item = removeAt(action.fromIndex)
                add(action.toIndex, item)
            }
            project.copy(clips = updated)
        }

        is EditorAction.SetClipSpeed -> {
            val idx = project.clips.indexOfFirst { it.id == action.clipId }
            if (idx < 0) return null
            val clamped = action.speed.coerceIn(0.25f, 4f)
            val updated = project.clips.toMutableList().apply {
                set(idx, this[idx].copy(speed = clamped))
            }
            project.copy(clips = updated)
        }

        is EditorAction.SetClipVolume -> {
            val idx = project.clips.indexOfFirst { it.id == action.clipId }
            if (idx < 0) return null
            val clamped = action.volume.coerceIn(0f, 1.5f)
            val updated = project.clips.toMutableList().apply {
                set(idx, this[idx].copy(volume = clamped, isMuted = clamped <= 0.01f))
            }
            project.copy(clips = updated)
        }

        is EditorAction.ToggleClipMute -> {
            val idx = project.clips.indexOfFirst { it.id == action.clipId }
            if (idx < 0) return null
            val updated = project.clips.toMutableList().apply {
                val current = this[idx]
                set(idx, current.copy(isMuted = !current.isMuted))
            }
            project.copy(clips = updated)
        }

        is EditorAction.DeleteClip -> {
            val updated = project.clips.filterNot { it.id == action.clipId }
            if (updated.size == project.clips.size) return null
            project.copy(clips = updated)
        }

        is EditorAction.SetFilter -> {
            if (project.activeFilter == action.filterPreset) return null
            project.copy(activeFilter = action.filterPreset)
        }

        is EditorAction.AddTextOverlay -> {
            project.copy(textOverlays = project.textOverlays + action.overlay)
        }

        is EditorAction.UpdateTextOverlay -> {
            val idx = project.textOverlays.indexOfFirst { it.id == action.overlay.id }
            if (idx < 0) return null
            val updated = project.textOverlays.toMutableList().apply {
                set(idx, action.overlay)
            }
            project.copy(textOverlays = updated)
        }

        is EditorAction.MoveTextOverlay -> {
            val idx = project.textOverlays.indexOfFirst { it.id == action.id }
            if (idx < 0) return null
            val updated = project.textOverlays.toMutableList().apply {
                set(
                    idx,
                    this[idx].copy(
                        xFraction = action.xFraction.coerceIn(0.08f, 0.92f),
                        yFraction = action.yFraction.coerceIn(0.08f, 0.92f)
                    )
                )
            }
            project.copy(textOverlays = updated)
        }

        is EditorAction.RemoveTextOverlay -> {
            val updated = project.textOverlays.filterNot { it.id == action.id }
            if (updated.size == project.textOverlays.size) return null
            project.copy(textOverlays = updated)
        }

        is EditorAction.SetAudioTrack -> {
            project.copy(audioTrack = action.audioTrack)
        }

        is EditorAction.SetMusicVolume -> {
            val track = project.audioTrack ?: return null
            val clamped = action.volume.coerceIn(0f, 1.5f)
            project.copy(audioTrack = track.copy(volume = clamped, isMuted = clamped <= 0.01f))
        }

        is EditorAction.ToggleMusicMute -> {
            val track = project.audioTrack ?: return null
            project.copy(audioTrack = track.copy(isMuted = !track.isMuted))
        }

        is EditorAction.RenameProject -> {
            val trimmed = action.name.trim()
            if (trimmed.isEmpty() || trimmed == project.name) return null
            project.copy(name = trimmed)
        }
    }
}
