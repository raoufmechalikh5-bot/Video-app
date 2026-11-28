package com.example.ui.components

import android.view.LayoutInflater
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.transformer.CompositionPlayer
import androidx.media3.ui.PlayerView
import com.example.R
import com.example.data.model.OverlayFontStyle
import com.example.data.model.Project
import com.example.data.model.TextOverlay
import com.example.media.Media3EffectsFactory
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.CairoArabicFamily
import com.example.ui.theme.ClipWaveAccent
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.PlusJakartaFamily
import com.example.ui.theme.SpaceGroteskFamily
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(UnstableApi::class)
@Composable
fun PreviewPlayer(
    project: Project,
    playheadMs: Long,
    isPlaying: Boolean,
    selectedTextId: String?,
    strings: AppStrings,
    onPlayPauseToggle: () -> Unit,
    onPlayheadChange: (Long) -> Unit,
    onPlayingStateChange: (Boolean) -> Unit,
    onSelectTextOverlay: (String) -> Unit,
    onBeginDragText: () -> Unit,
    onMoveTextOverlay: (String, Float, Float) -> Unit,
    onEndDragText: () -> Unit,
    onAddFirstClip: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val totalDurationMs = project.totalDurationMs

    var isBuffering by remember { mutableStateOf(false) }

    val compositionPlayer = remember(context) {
        CompositionPlayer.Builder(context).build()
    }

    // Release CompositionPlayer cleanly on dispose
    DisposableEffect(compositionPlayer) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                isBuffering = playbackState == Player.STATE_BUFFERING
                if (playbackState == Player.STATE_ENDED) {
                    onPlayingStateChange(false)
                    onPlayheadChange(0L)
                    compositionPlayer.seekTo(0L)
                }
            }

            override fun onIsPlayingChanged(playing: Boolean) {
                if (playing != isPlaying) {
                    onPlayingStateChange(playing)
                }
            }
        }
        compositionPlayer.addListener(listener)
        onDispose {
            compositionPlayer.removeListener(listener)
            compositionPlayer.release()
        }
    }

    // Rebuild Composition whenever clips, trims, speed, volume, filter, or music change
    val compositionSignature = remember(
        project.clips,
        project.activeFilter,
        project.audioTrack
    ) {
        project.clips.joinToString("|") {
            "${it.id}:${it.trimStartMs}:${it.trimEndMs}:${it.speed}:${it.volume}:${it.isMuted}:${it.filterPreset}"
        } + "::${project.activeFilter}::${project.audioTrack}"
    }

    LaunchedEffect(compositionSignature) {
        if (project.clips.isEmpty()) {
            compositionPlayer.stop()
            compositionPlayer.clearMediaItems()
            isBuffering = false
            return@LaunchedEffect
        }
        isBuffering = true
        runCatching {
            val composition = Media3EffectsFactory.buildComposition(
                context = context,
                project = project,
                includeBakedText = false,
                targetHeightPx = null
            )
            compositionPlayer.setComposition(composition)
            compositionPlayer.prepare()
            compositionPlayer.seekTo(playheadMs.coerceIn(0L, totalDurationMs.coerceAtLeast(0L)))
        }.onFailure {
            isBuffering = false
        }
    }

    // Sync Play/Pause command into CompositionPlayer
    LaunchedEffect(isPlaying, project.clips.isEmpty()) {
        if (project.clips.isEmpty()) return@LaunchedEffect
        if (isPlaying) {
            if (compositionPlayer.playbackState == Player.STATE_ENDED) {
                compositionPlayer.seekTo(0L)
            }
            compositionPlayer.play()
        } else {
            compositionPlayer.pause()
        }
    }

    // Poll player position while playing, or seek when user scrubs externally
    LaunchedEffect(isPlaying) {
        while (isPlaying) {
            val pos = compositionPlayer.currentPosition.coerceIn(0L, totalDurationMs.coerceAtLeast(0L))
            onPlayheadChange(pos)
            delay(50L)
        }
    }

    LaunchedEffect(playheadMs, isPlaying) {
        if (!isPlaying && project.clips.isNotEmpty()) {
            val diff = abs(compositionPlayer.currentPosition - playheadMs)
            if (diff > 120L) {
                compositionPlayer.seekTo(playheadMs.coerceIn(0L, totalDurationMs.coerceAtLeast(0L)))
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Video Canvas Viewport
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0xFF09090B))
                .border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant,
                    shape = RoundedCornerShape(20.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            val boxWidthPx = with(LocalDensity.current) { maxWidth.toPx() }
            val boxHeightPx = with(LocalDensity.current) { maxHeight.toPx() }

            if (project.clips.isEmpty()) {
                // Empty Timeline Prompt inside Preview
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable { onAddFirstClip() }
                        .padding(24.dp)
                        .testTag("preview_empty_add_clip")
                ) {
                    Box(
                        modifier = Modifier
                            .size(58.dp)
                            .clip(CircleShape)
                            .background(ClipWaveAccent.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AddPhotoAlternate,
                            contentDescription = strings.addClip,
                            tint = ClipWaveAccent,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = strings.emptyTimelineTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = strings.emptyTimelineSubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.65f),
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                AndroidView(
                    factory = { ctx ->
                        (LayoutInflater.from(ctx).inflate(
                            R.layout.clipwave_player_view,
                            null,
                            false
                        ) as PlayerView).apply {
                            player = compositionPlayer
                        }
                    },
                    update = { playerView ->
                        if (playerView.player !== compositionPlayer) {
                            playerView.player = compositionPlayer
                        }
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("video_preview_surface")
                )

                // Draggable Text Overlays rendered live above the TextureView
                project.textOverlays.forEach { overlay ->
                    DraggablePreviewText(
                        overlay = overlay,
                        isSelected = overlay.id == selectedTextId,
                        containerWidthPx = boxWidthPx,
                        containerHeightPx = boxHeightPx,
                        onSelect = { onSelectTextOverlay(overlay.id) },
                        onBeginDrag = onBeginDragText,
                        onDragTo = { nx, ny -> onMoveTextOverlay(overlay.id, nx, ny) },
                        onEndDrag = onEndDragText
                    )
                }

                // Loading state while Media3 Composition prepares
                if (isBuffering) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color.Black.copy(alpha = 0.72f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = ClipWaveAccent
                            )
                            Text(
                                text = strings.loadingPreview,
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Transport Controls + Scrub Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(
                onClick = onPlayPauseToggle,
                enabled = project.clips.isNotEmpty(),
                modifier = Modifier
                    .size(48.dp)
                    .testTag("preview_play_pause_button")
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = if (isPlaying) strings.pause else strings.play,
                    tint = if (project.clips.isNotEmpty()) MaterialTheme.colorScheme.onBackground
                    else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                    modifier = Modifier.size(26.dp)
                )
            }

            Text(
                text = formatTimecode(playheadMs),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onBackground
            )

            Slider(
                value = if (totalDurationMs > 0L) playheadMs.toFloat() / totalDurationMs.toFloat() else 0f,
                onValueChange = { fraction ->
                    if (isPlaying) onPlayingStateChange(false)
                    val target = (fraction * totalDurationMs).toLong()
                    onPlayheadChange(target)
                    compositionPlayer.seekTo(target)
                },
                enabled = totalDurationMs > 0L,
                colors = SliderDefaults.colors(
                    thumbColor = ClipWaveAccent,
                    activeTrackColor = ClipWaveAccent,
                    inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("preview_scrub_slider")
            )

            Text(
                text = formatTimecode(totalDurationMs),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun DraggablePreviewText(
    overlay: TextOverlay,
    isSelected: Boolean,
    containerWidthPx: Float,
    containerHeightPx: Float,
    onSelect: () -> Unit,
    onBeginDrag: () -> Unit,
    onDragTo: (Float, Float) -> Unit,
    onEndDrag: () -> Unit
) {
    var localX by remember(overlay.id, overlay.xFraction) { mutableFloatStateOf(overlay.xFraction) }
    var localY by remember(overlay.id, overlay.yFraction) { mutableFloatStateOf(overlay.yFraction) }

    val fontFamily = when (overlay.fontStyle) {
        OverlayFontStyle.BOLD_SANS -> PlusJakartaFamily
        OverlayFontStyle.DISPLAY -> SpaceGroteskFamily
        OverlayFontStyle.MONO -> JetBrainsMonoFamily
        OverlayFontStyle.ARABIC_CLEAN -> CairoArabicFamily
    }

    val centerX = (localX * containerWidthPx).roundToInt()
    val centerY = (localY * containerHeightPx).roundToInt()

    Box(
        modifier = Modifier
            .offset { IntOffset(centerX - (containerWidthPx / 2f).roundToInt(), centerY - (containerHeightPx / 2f).roundToInt()) }
            .pointerInput(overlay.id, containerWidthPx, containerHeightPx) {
                detectDragGestures(
                    onDragStart = {
                        onSelect()
                        onBeginDrag()
                    },
                    onDragEnd = { onEndDrag() },
                    onDragCancel = { onEndDrag() },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        if (containerWidthPx > 0f && containerHeightPx > 0f) {
                            localX = (localX + dragAmount.x / containerWidthPx).coerceIn(0.08f, 0.92f)
                            localY = (localY + dragAmount.y / containerHeightPx).coerceIn(0.08f, 0.92f)
                            onDragTo(localX, localY)
                        }
                    }
                )
            }
            .clickable { onSelect() }
            .then(
                if (isSelected) {
                    Modifier
                        .border(1.5.dp, ClipWaveAccent, RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                } else {
                    Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                }
            )
            .testTag("preview_text_overlay_${overlay.id}")
    ) {
        Text(
            text = overlay.text,
            color = Color(overlay.colorHex),
            fontFamily = fontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = overlay.fontSizeSp.sp,
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.titleLarge.copy(
                shadow = Shadow(
                    color = Color.Black.copy(alpha = 0.78f),
                    offset = Offset(0f, 3f),
                    blurRadius = 8f
                )
            )
        )
    }
}
