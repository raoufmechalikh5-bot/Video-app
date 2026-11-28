package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AddBox
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.i18n.AppStrings
import com.example.ui.state.ActiveToolPanel
import com.example.ui.theme.ClipWaveAccent
import com.example.ui.theme.ClipWaveCyan
import com.example.ui.theme.ClipWaveRed

@Composable
fun ToolBar(
    hasClips: Boolean,
    hasSelectedClip: Boolean,
    activePanel: ActiveToolPanel,
    strings: AppStrings,
    onAddClip: () -> Unit,
    onSplit: () -> Unit,
    onOpenPanel: (ActiveToolPanel) -> Unit,
    onOpenAiStudio: () -> Unit,
    onDeleteClip: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 4.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("editor_bottom_toolbar")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ToolBarButton(
                icon = Icons.Filled.AddBox,
                label = strings.addClip,
                selected = false,
                enabled = true,
                tint = ClipWaveAccent,
                testTag = "tool_add_clip",
                onClick = onAddClip
            )
            ToolBarButton(
                icon = Icons.Filled.AutoAwesome,
                label = strings.aiStudio,
                selected = false,
                enabled = true,
                tint = ClipWaveCyan,
                testTag = "tool_ai_studio",
                onClick = onOpenAiStudio
            )
            ToolBarButton(
                icon = Icons.Filled.ContentCut,
                label = strings.split,
                selected = false,
                enabled = hasClips,
                testTag = "tool_split",
                onClick = onSplit
            )
            ToolBarButton(
                icon = Icons.Filled.Tune,
                label = strings.trim,
                selected = activePanel == ActiveToolPanel.TRIM,
                enabled = hasSelectedClip,
                testTag = "tool_trim",
                onClick = { onOpenPanel(ActiveToolPanel.TRIM) }
            )
            ToolBarButton(
                icon = Icons.Filled.Speed,
                label = strings.speed,
                selected = activePanel == ActiveToolPanel.SPEED,
                enabled = hasSelectedClip,
                testTag = "tool_speed",
                onClick = { onOpenPanel(ActiveToolPanel.SPEED) }
            )
            ToolBarButton(
                icon = Icons.AutoMirrored.Filled.VolumeUp,
                label = strings.volume,
                selected = activePanel == ActiveToolPanel.VOLUME,
                enabled = hasSelectedClip,
                testTag = "tool_volume",
                onClick = { onOpenPanel(ActiveToolPanel.VOLUME) }
            )
            ToolBarButton(
                icon = Icons.Filled.TextFields,
                label = strings.text,
                selected = activePanel == ActiveToolPanel.TEXT,
                enabled = hasClips,
                testTag = "tool_text",
                onClick = { onOpenPanel(ActiveToolPanel.TEXT) }
            )
            ToolBarButton(
                icon = Icons.Filled.AutoFixHigh,
                label = strings.filters,
                selected = activePanel == ActiveToolPanel.FILTERS,
                enabled = hasClips,
                testTag = "tool_filters",
                onClick = { onOpenPanel(ActiveToolPanel.FILTERS) }
            )
            ToolBarButton(
                icon = Icons.Filled.MusicNote,
                label = strings.music,
                selected = activePanel == ActiveToolPanel.MUSIC,
                enabled = hasClips,
                testTag = "tool_music",
                onClick = { onOpenPanel(ActiveToolPanel.MUSIC) }
            )
            ToolBarButton(
                icon = Icons.Filled.DeleteOutline,
                label = strings.delete,
                selected = false,
                enabled = hasSelectedClip,
                tint = ClipWaveRed,
                testTag = "tool_delete",
                onClick = onDeleteClip
            )
        }
    }
}

@Composable
private fun ToolBarButton(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    enabled: Boolean,
    tint: Color? = null,
    testTag: String,
    onClick: () -> Unit
) {
    val activeColor = when {
        !enabled -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
        selected -> ClipWaveAccent
        tint != null -> tint
        else -> MaterialTheme.colorScheme.onSurface
    }

    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) ClipWaveAccent.copy(alpha = 0.16f) else Color.Transparent,
        modifier = Modifier
            .widthIn(min = 62.dp)
            .height(56.dp)
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = activeColor,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = activeColor,
                maxLines = 1
            )
        }
    }
}
