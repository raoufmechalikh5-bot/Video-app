package com.example.ui.components.panels

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.AudioTrack
import com.example.data.model.Clip
import com.example.data.model.FilterPreset
import com.example.data.model.OverlayFontStyle
import com.example.data.model.TextOverlay
import com.example.ui.components.formatTimecode
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.ClipWaveAccent
import com.example.ui.theme.ClipWaveCyan
import java.io.File
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudioBottomSheet(
    title: String,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = null)
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
fun SpeedPanel(
    clip: Clip,
    strings: AppStrings,
    onSpeedChange: (Float) -> Unit,
    onDismiss: () -> Unit
) {
    val presets = listOf(0.25f, 0.5f, 1f, 1.5f, 2f, 4f)
    var speedValue by remember(clip.id, clip.speed) { mutableFloatStateOf(clip.speed) }

    StudioBottomSheet(title = strings.speedTitle, onDismiss = onDismiss) {
        Text(
            text = "${String.format("%.2f", speedValue)}x",
            style = MaterialTheme.typography.headlineMedium,
            color = ClipWaveAccent
        )
        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            presets.forEach { preset ->
                FilterChip(
                    selected = kotlin.math.abs(speedValue - preset) < 0.05f,
                    onClick = {
                        speedValue = preset
                        onSpeedChange(preset)
                    },
                    label = { Text("${preset}x") },
                    modifier = Modifier.testTag("speed_chip_$preset")
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        Slider(
            value = speedValue,
            onValueChange = { speedValue = (it * 20f).roundToInt() / 20f },
            onValueChangeFinished = { onSpeedChange(speedValue) },
            valueRange = 0.25f..4f,
            colors = SliderDefaults.colors(thumbColor = ClipWaveAccent, activeTrackColor = ClipWaveAccent),
            modifier = Modifier.testTag("speed_slider")
        )
    }
}

@Composable
fun VolumePanel(
    clip: Clip,
    strings: AppStrings,
    onVolumeChange: (Float) -> Unit,
    onToggleMute: () -> Unit,
    onDismiss: () -> Unit
) {
    var vol by remember(clip.id, clip.volume) { mutableFloatStateOf(clip.volume) }

    StudioBottomSheet(title = strings.volumeTitle, onDismiss = onDismiss) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = if (clip.isMuted) Icons.AutoMirrored.Filled.VolumeOff
                    else Icons.AutoMirrored.Filled.VolumeUp,
                    contentDescription = null,
                    tint = ClipWaveAccent
                )
                Text(
                    text = strings.muteClip,
                    style = MaterialTheme.typography.bodyLarge
                )
            }
            Switch(
                checked = clip.isMuted,
                onCheckedChange = { onToggleMute() },
                modifier = Modifier.testTag("clip_mute_switch")
            )
        }

        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = "${(vol * 100).roundToInt()}%",
            style = MaterialTheme.typography.titleMedium,
            color = ClipWaveAccent
        )
        Slider(
            value = if (clip.isMuted) 0f else vol,
            onValueChange = { vol = it },
            onValueChangeFinished = { onVolumeChange(vol) },
            valueRange = 0f..1.5f,
            colors = SliderDefaults.colors(thumbColor = ClipWaveAccent, activeTrackColor = ClipWaveAccent),
            modifier = Modifier.testTag("clip_volume_slider")
        )
    }
}

@Composable
fun TrimPanel(
    clip: Clip,
    strings: AppStrings,
    onTrimChange: (Long, Long) -> Unit,
    onDismiss: () -> Unit
) {
    val maxDur = clip.sourceDurationMs.coerceAtLeast(500L).toFloat()
    var range by remember(clip.id, clip.trimStartMs, clip.trimEndMs) {
        mutableStateOf(clip.trimStartMs.toFloat()..clip.trimEndMs.toFloat())
    }

    StudioBottomSheet(title = strings.trimTitle, onDismiss = onDismiss) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "${strings.startTime}: ${formatTimecode(range.start.toLong())}",
                style = MaterialTheme.typography.labelLarge,
                color = ClipWaveAccent
            )
            Text(
                text = "${strings.endTime}: ${formatTimecode(range.endInclusive.toLong())}",
                style = MaterialTheme.typography.labelLarge,
                color = ClipWaveCyan
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        RangeSlider(
            value = range,
            onValueChange = { next ->
                if (next.endInclusive - next.start >= 350f) {
                    range = next
                }
            },
            onValueChangeFinished = {
                onTrimChange(range.start.toLong(), range.endInclusive.toLong())
            },
            valueRange = 0f..maxDur,
            colors = SliderDefaults.colors(thumbColor = ClipWaveAccent, activeTrackColor = ClipWaveAccent),
            modifier = Modifier.testTag("trim_range_slider")
        )
    }
}

@Composable
fun TextPanel(
    selectedOverlay: TextOverlay?,
    overlays: List<TextOverlay>,
    strings: AppStrings,
    onSelectOverlay: (String) -> Unit,
    onAddText: (String, OverlayFontStyle, Float, Long) -> Unit,
    onUpdateText: (TextOverlay) -> Unit,
    onRemoveText: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var textValue by remember(selectedOverlay?.id) {
        mutableStateOf(selectedOverlay?.text ?: "")
    }
    var fontStyle by remember(selectedOverlay?.id) {
        mutableStateOf(selectedOverlay?.fontStyle ?: OverlayFontStyle.BOLD_SANS)
    }
    var fontSizeSp by remember(selectedOverlay?.id) {
        mutableFloatStateOf(selectedOverlay?.fontSizeSp ?: 26f)
    }
    var colorHex by remember(selectedOverlay?.id) {
        mutableLongStateOf(selectedOverlay?.colorHex ?: 0xFFFFFFFF)
    }

    val palette = listOf(
        0xFFFFFFFFL,
        0xFF0E0E10L,
        0xFF7C5CFFL,
        0xFF32D6FFL,
        0xFFFF5C9DL,
        0xFFFFB020L,
        0xFF28D17CL
    )

    StudioBottomSheet(title = strings.textTitle, onDismiss = onDismiss) {
        if (overlays.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                overlays.forEach { item ->
                    FilterChip(
                        selected = item.id == selectedOverlay?.id,
                        onClick = { onSelectOverlay(item.id) },
                        label = {
                            Text(
                                text = item.text.take(14),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
        }

        OutlinedTextField(
            value = textValue,
            onValueChange = { textValue = it },
            placeholder = { Text(strings.enterTextHint) },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("text_overlay_input")
        )

        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = strings.dragTextHint,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(12.dp))
        Text(text = strings.fontLabel, style = MaterialTheme.typography.labelLarge)
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OverlayFontStyle.entries.forEach { style ->
                FilterChip(
                    selected = fontStyle == style,
                    onClick = { fontStyle = style },
                    label = { Text(strings.fontStyleName(style)) }
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "${strings.sizeLabel}: ${fontSizeSp.roundToInt()}sp",
            style = MaterialTheme.typography.labelLarge
        )
        Slider(
            value = fontSizeSp,
            onValueChange = { fontSizeSp = it },
            valueRange = 16f..46f,
            colors = SliderDefaults.colors(thumbColor = ClipWaveAccent, activeTrackColor = ClipWaveAccent)
        )

        Spacer(modifier = Modifier.height(6.dp))
        Text(text = strings.colorLabel, style = MaterialTheme.typography.labelLarge)
        Spacer(modifier = Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            palette.forEach { hex ->
                val selected = colorHex == hex
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color(hex))
                        .border(
                            width = if (selected) 3.dp else 1.dp,
                            color = if (selected) ClipWaveAccent else MaterialTheme.colorScheme.outline,
                            shape = CircleShape
                        )
                        .clickable { colorHex = hex },
                    contentAlignment = Alignment.Center
                ) {
                    if (selected) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = null,
                            tint = if (hex == 0xFFFFFFFFL) Color.Black else Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (selectedOverlay != null) {
                OutlinedButton(
                    onClick = { onRemoveText(selectedOverlay.id) },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.deleteTextBtn)
                }
                Button(
                    onClick = {
                        onUpdateText(
                            selectedOverlay.copy(
                                text = textValue.trim().ifEmpty { selectedOverlay.text },
                                fontStyle = fontStyle,
                                fontSizeSp = fontSizeSp,
                                colorHex = colorHex
                            )
                        )
                        onDismiss()
                    },
                    modifier = Modifier
                        .weight(1.4f)
                        .testTag("update_text_button")
                ) {
                    Text(strings.updateTextBtn)
                }
            } else {
                Button(
                    onClick = {
                        onAddText(textValue, fontStyle, fontSizeSp, colorHex)
                        onDismiss()
                    },
                    enabled = textValue.isNotBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_text_confirm_button")
                ) {
                    Text(strings.addTextBtn)
                }
            }
        }
    }
}

@Composable
fun FiltersPanel(
    activeFilter: FilterPreset,
    previewThumbnailPath: String?,
    strings: AppStrings,
    onSelectFilter: (FilterPreset) -> Unit,
    onDismiss: () -> Unit
) {
    StudioBottomSheet(title = strings.filtersTitle, onDismiss = onDismiss) {
        Text(
            text = strings.applyToAllClips,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            FilterPreset.entries.forEach { preset ->
                val selected = preset == activeFilter
                val colorMatrix = ColorMatrix(preset.previewColorMatrix.toFloatArray())

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .width(74.dp)
                        .clickable { onSelectFilter(preset) }
                        .testTag("filter_preset_${preset.id}")
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .border(
                                width = if (selected) 2.5.dp else 1.dp,
                                color = if (selected) ClipWaveAccent else MaterialTheme.colorScheme.outlineVariant,
                                shape = RoundedCornerShape(14.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (previewThumbnailPath != null && File(previewThumbnailPath).exists()) {
                            AsyncImage(
                                model = File(previewThumbnailPath),
                                contentDescription = strings.filterName(preset),
                                contentScale = ContentScale.Crop,
                                colorFilter = ColorFilter.colorMatrix(colorMatrix),
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(ClipWaveAccent.copy(alpha = 0.25f))
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = strings.filterName(preset),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (selected) ClipWaveAccent else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun MusicPanel(
    audioTrack: AudioTrack?,
    strings: AppStrings,
    onPickAudio: () -> Unit,
    onRemoveAudio: () -> Unit,
    onVolumeChange: (Float) -> Unit,
    onToggleMute: () -> Unit,
    onDismiss: () -> Unit
) {
    StudioBottomSheet(title = strings.musicTitle, onDismiss = onDismiss) {
        if (audioTrack == null) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Filled.LibraryMusic,
                        contentDescription = null,
                        tint = ClipWaveCyan,
                        modifier = Modifier.size(34.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = strings.noMusicSelected,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = onPickAudio,
                        modifier = Modifier.testTag("pick_audio_button")
                    ) {
                        Text(strings.pickAudioFromDevice)
                    }
                }
            }
        } else {
            var vol by remember(audioTrack.uri, audioTrack.volume) {
                mutableFloatStateOf(audioTrack.volume)
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AudioFile,
                            contentDescription = null,
                            tint = ClipWaveCyan
                        )
                        Column {
                            Text(
                                text = audioTrack.displayName,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = formatTimecode(audioTrack.durationMs),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    IconButton(onClick = onRemoveAudio) {
                        Icon(
                            imageVector = Icons.Filled.Delete,
                            contentDescription = strings.removeAudio,
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(text = strings.muteMusic, style = MaterialTheme.typography.bodyLarge)
                Switch(
                    checked = audioTrack.isMuted,
                    onCheckedChange = { onToggleMute() }
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "${(vol * 100).roundToInt()}%",
                style = MaterialTheme.typography.titleMedium,
                color = ClipWaveCyan
            )
            Slider(
                value = if (audioTrack.isMuted) 0f else vol,
                onValueChange = { vol = it },
                onValueChangeFinished = { onVolumeChange(vol) },
                valueRange = 0f..1.5f,
                colors = SliderDefaults.colors(thumbColor = ClipWaveCyan, activeTrackColor = ClipWaveCyan)
            )

            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(
                onClick = onPickAudio,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(strings.pickAudioFromDevice)
            }
        }
    }
}
