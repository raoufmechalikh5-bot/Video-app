package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.Clip
import com.example.data.model.Project
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.ClipWaveAccent
import com.example.ui.theme.ClipWaveCyan
import com.example.ui.theme.ClipWavePink
import java.io.File
import kotlin.math.abs
import kotlin.math.roundToInt

private const val DP_PER_SECOND = 68f

@Composable
fun TimelineView(
    project: Project,
    selectedClipId: String?,
    playheadMs: Long,
    isPlaying: Boolean,
    strings: AppStrings,
    onSelectClip: (String) -> Unit,
    onSeekPlayhead: (Long) -> Unit,
    onBeginTrimDrag: () -> Unit,
    onTrimClip: (String, Long, Long) -> Unit,
    onEndTrimDrag: () -> Unit,
    onMoveClip: (String, Int) -> Unit,
    onOpenMusicPanel: () -> Unit,
    onOpenTextPanel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    val density = LocalDensity.current
    val pxPerSecond = with(density) { DP_PER_SECOND.dp.toPx() }
    val pxPerMs = pxPerSecond / 1000f

    var programmaticScrolling by remember { mutableStateOf(false) }

    // Keep timeline centered under the fixed center playhead when playing or scrubbing slider
    LaunchedEffect(playheadMs, isPlaying, pxPerMs) {
        if (!scrollState.isScrollInProgress) {
            val targetScroll = (playheadMs * pxPerMs).roundToInt().coerceAtLeast(0)
            if (abs(scrollState.value - targetScroll) > 3) {
                programmaticScrolling = true
                scrollState.scrollTo(targetScroll)
                programmaticScrolling = false
            }
        }
    }

    // Update playhead when user horizontally scrolls the timeline
    LaunchedEffect(scrollState.value, scrollState.isScrollInProgress) {
        if (scrollState.isScrollInProgress && !programmaticScrolling) {
            val targetMs = (scrollState.value / pxPerMs).toLong()
                .coerceIn(0L, project.totalDurationMs.coerceAtLeast(0L))
            onSeekPlayhead(targetMs)
        }
    }

    val selectedClip = project.clips.firstOrNull { it.id == selectedClipId }
    val selectedIndex = project.clips.indexOfFirst { it.id == selectedClipId }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .padding(top = 6.dp, bottom = 6.dp)
            .testTag("timeline_container")
    ) {
        // Reorder bar when a clip is selected & multiple clips exist
        if (selectedClip != null && project.clips.size > 1) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = strings.reorderHint,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = { onMoveClip(selectedClip.id, -1) },
                        enabled = selectedIndex > 0,
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("clip_move_earlier_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = strings.moveLeft
                        )
                    }
                    IconButton(
                        onClick = { onMoveClip(selectedClip.id, 1) },
                        enabled = selectedIndex < project.clips.lastIndex,
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("clip_move_later_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = strings.moveRight
                        )
                    }
                }
            }
        }

        // Main scrollable timeline + centered fixed playhead
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(126.dp)
        ) {
            val halfWidthDp = maxWidth / 2f

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .horizontalScroll(scrollState)
            ) {
                // Time Ruler ticks
                Row(
                    modifier = Modifier
                        .padding(horizontal = halfWidthDp)
                        .height(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val totalSeconds = ((project.totalDurationMs / 1000L) + 2).toInt().coerceAtLeast(4)
                    for (sec in 0..totalSeconds) {
                        Box(
                            modifier = Modifier.width(DP_PER_SECOND.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Text(
                                text = "${sec}s",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                            )
                        }
                    }
                }

                // Video / Image Clip Track
                Row(
                    modifier = Modifier
                        .padding(horizontal = halfWidthDp)
                        .height(62.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    project.clips.forEach { clip ->
                        val isSelected = clip.id == selectedClipId
                        TimelineClipItem(
                            clip = clip,
                            isSelected = isSelected,
                            pxPerMs = pxPerMs,
                            onSelect = { onSelectClip(clip.id) },
                            onBeginTrimDrag = onBeginTrimDrag,
                            onTrim = { newStart, newEnd ->
                                onTrimClip(clip.id, newStart, newEnd)
                            },
                            onEndTrimDrag = onEndTrimDrag
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Secondary Tracks: Music & Text Overlays
                Row(
                    modifier = Modifier
                        .padding(horizontal = halfWidthDp)
                        .height(28.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (project.audioTrack != null) {
                        val trackWidthDp = (project.totalDurationMs.coerceAtLeast(2500L) / 1000f * DP_PER_SECOND).dp
                            .coerceAtLeast(110.dp)
                        Surface(
                            onClick = onOpenMusicPanel,
                            shape = RoundedCornerShape(8.dp),
                            color = ClipWaveCyan.copy(alpha = 0.18f),
                            modifier = Modifier
                                .width(trackWidthDp)
                                .fillMaxHeight()
                                .border(1.dp, ClipWaveCyan.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.MusicNote,
                                    contentDescription = null,
                                    tint = ClipWaveCyan,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = project.audioTrack.displayName,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    if (project.textOverlays.isNotEmpty()) {
                        Surface(
                            onClick = onOpenTextPanel,
                            shape = RoundedCornerShape(8.dp),
                            color = ClipWavePink.copy(alpha = 0.18f),
                            modifier = Modifier
                                .fillMaxHeight()
                                .border(1.dp, ClipWavePink.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.TextFields,
                                    contentDescription = null,
                                    tint = ClipWavePink,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "${project.textOverlays.size} ${strings.text}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            // Centered Fixed Playhead Needle
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .fillMaxHeight(),
                contentAlignment = Alignment.TopCenter
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                        .border(2.dp, ClipWaveAccent, CircleShape)
                )
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .fillMaxHeight()
                        .background(Color.White)
                )
            }
        }
    }
}

@Composable
private fun TimelineClipItem(
    clip: Clip,
    isSelected: Boolean,
    pxPerMs: Float,
    onSelect: () -> Unit,
    onBeginTrimDrag: () -> Unit,
    onTrim: (Long, Long) -> Unit,
    onEndTrimDrag: () -> Unit
) {
    val widthDp = ((clip.effectiveDurationMs / 1000f) * DP_PER_SECOND).dp.coerceAtLeast(52.dp)
    val handleWidth = 14.dp

    val latestClip by androidx.compose.runtime.rememberUpdatedState(clip)
    val latestOnTrim by androidx.compose.runtime.rememberUpdatedState(onTrim)

    Box(
        modifier = Modifier
            .width(widthDp)
            .fillMaxHeight()
            .padding(horizontal = 1.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .then(
                if (isSelected) {
                    Modifier.border(2.dp, ClipWaveAccent, RoundedCornerShape(10.dp))
                } else {
                    Modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(10.dp))
                }
            )
            .clickable { onSelect() }
            .testTag("timeline_clip_${clip.id}")
    ) {
        // Filmstrip thumbnails
        Row(modifier = Modifier.fillMaxSize()) {
            val thumbs = clip.thumbnailPaths
            if (thumbs.isNotEmpty()) {
                val repeatedCount = ((widthDp.value / 42f).roundToInt()).coerceIn(1, 10)
                for (i in 0 until repeatedCount) {
                    val path = thumbs[i % thumbs.size]
                    AsyncImage(
                        model = File(path),
                        contentDescription = clip.displayName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                }
            }
        }

        // Speed badge if != 1x
        if (clip.speed != 1f) {
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = ClipWaveAccent.copy(alpha = 0.9f),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 4.dp)
            ) {
                Text(
                    text = "${clip.speed}x",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                )
            }
        }

        // Left & Right Trim Drag Handles when selected
        if (isSelected) {
            // Left handle (trim start)
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .width(handleWidth)
                    .fillMaxHeight()
                    .background(ClipWaveAccent)
                    .pointerInput(clip.id) {
                        detectHorizontalDragGestures(
                            onDragStart = { onBeginTrimDrag() },
                            onDragEnd = { onEndTrimDrag() },
                            onDragCancel = { onEndTrimDrag() },
                            onHorizontalDrag = { change, dragAmount ->
                                change.consume()
                                val current = latestClip
                                val deltaMs = (dragAmount / pxPerMs * current.speed).toLong()
                                val nextStart = (current.trimStartMs + deltaMs)
                                    .coerceIn(0L, (current.trimEndMs - 350L).coerceAtLeast(0L))
                                latestOnTrim(nextStart, current.trimEndMs)
                            }
                        )
                    }
                    .testTag("trim_handle_start_${clip.id}"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.DragHandle,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(12.dp)
                )
            }

            // Right handle (trim end)
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .width(handleWidth)
                    .fillMaxHeight()
                    .background(ClipWaveAccent)
                    .pointerInput(clip.id) {
                        detectHorizontalDragGestures(
                            onDragStart = { onBeginTrimDrag() },
                            onDragEnd = { onEndTrimDrag() },
                            onDragCancel = { onEndTrimDrag() },
                            onHorizontalDrag = { change, dragAmount ->
                                change.consume()
                                val current = latestClip
                                val deltaMs = (dragAmount / pxPerMs * current.speed).toLong()
                                val nextEnd = (current.trimEndMs + deltaMs)
                                    .coerceIn(current.trimStartMs + 350L, current.sourceDurationMs)
                                latestOnTrim(current.trimStartMs, nextEnd)
                            }
                        )
                    }
                    .testTag("trim_handle_end_${clip.id}"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.DragHandle,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(12.dp)
                )
            }
        }
    }
}
