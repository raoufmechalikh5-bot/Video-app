package com.example.data.model

import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
enum class MediaType {
    VIDEO,
    IMAGE
}

@Serializable
enum class FilterPreset(
    val id: String,
    val previewColorMatrix: List<Float>
) {
    ORIGINAL(
        id = "original",
        previewColorMatrix = listOf(
            1f, 0f, 0f, 0f, 0f,
            0f, 1f, 0f, 0f, 0f,
            0f, 0f, 1f, 0f, 0f,
            0f, 0f, 0f, 1f, 0f
        )
    ),
    WARM(
        id = "warm",
        previewColorMatrix = listOf(
            1.15f, 0.05f, 0f, 0f, 12f,
            0f, 1.02f, 0f, 0f, 4f,
            0f, 0f, 0.85f, 0f, -8f,
            0f, 0f, 0f, 1f, 0f
        )
    ),
    COOL(
        id = "cool",
        previewColorMatrix = listOf(
            0.88f, 0f, 0f, 0f, -6f,
            0f, 1.02f, 0.04f, 0f, 4f,
            0f, 0.06f, 1.18f, 0f, 14f,
            0f, 0f, 0f, 1f, 0f
        )
    ),
    BW(
        id = "bw",
        previewColorMatrix = listOf(
            0.33f, 0.59f, 0.11f, 0f, 0f,
            0.33f, 0.59f, 0.11f, 0f, 0f,
            0.33f, 0.59f, 0.11f, 0f, 0f,
            0f, 0f, 0f, 1f, 0f
        )
    ),
    VINTAGE(
        id = "vintage",
        previewColorMatrix = listOf(
            0.95f, 0.25f, 0.08f, 0f, 14f,
            0.05f, 0.88f, 0.05f, 0f, 8f,
            0.0f, 0.12f, 0.72f, 0f, -6f,
            0f, 0f, 0f, 1f, 0f
        )
    ),
    VIVID(
        id = "vivid",
        previewColorMatrix = listOf(
            1.28f, -0.10f, -0.10f, 0f, 0f,
            -0.10f, 1.28f, -0.10f, 0f, 0f,
            -0.10f, -0.10f, 1.28f, 0f, 0f,
            0f, 0f, 0f, 1f, 0f
        )
    ),
    DRAMATIC(
        id = "dramatic",
        previewColorMatrix = listOf(
            1.25f, 0f, 0f, 0f, -24f,
            0f, 1.22f, 0f, 0f, -24f,
            0f, 0f, 1.28f, 0f, -18f,
            0f, 0f, 0f, 1f, 0f
        )
    ),
    FADE(
        id = "fade",
        previewColorMatrix = listOf(
            0.85f, 0.06f, 0.06f, 0f, 24f,
            0.05f, 0.85f, 0.06f, 0f, 24f,
            0.06f, 0.06f, 0.88f, 0f, 26f,
            0f, 0f, 0f, 1f, 0f
        )
    )
}

@Serializable
enum class OverlayFontStyle {
    BOLD_SANS,
    DISPLAY,
    MONO,
    ARABIC_CLEAN
}

@Serializable
data class Clip(
    val id: String = UUID.randomUUID().toString(),
    val uri: String,
    val displayName: String,
    val mediaType: MediaType,
    val sourceDurationMs: Long,
    val trimStartMs: Long = 0L,
    val trimEndMs: Long = sourceDurationMs,
    val speed: Float = 1f,
    val volume: Float = 1f,
    val isMuted: Boolean = false,
    val filterPreset: FilterPreset = FilterPreset.ORIGINAL,
    val thumbnailPaths: List<String> = emptyList()
) {
    /** Effective playback duration on the timeline after trimming and speed scaling. */
    val effectiveDurationMs: Long
        get() {
            val trimmed = (trimEndMs - trimStartMs).coerceAtLeast(250L)
            return (trimmed / speed.coerceIn(0.25f, 4f)).toLong().coerceAtLeast(200L)
        }
}

@Serializable
data class TextOverlay(
    val id: String = UUID.randomUUID().toString(),
    val text: String,
    val fontStyle: OverlayFontStyle = OverlayFontStyle.BOLD_SANS,
    val fontSizeSp: Float = 26f,
    val colorHex: Long = 0xFFFFFFFF,
    val xFraction: Float = 0.5f,
    val yFraction: Float = 0.5f,
    val startTimeMs: Long = 0L,
    val endTimeMs: Long = Long.MAX_VALUE
)

@Serializable
data class AudioTrack(
    val uri: String,
    val displayName: String,
    val volume: Float = 0.8f,
    val isMuted: Boolean = false,
    val durationMs: Long = 0L
)

@Serializable
data class Project(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val clips: List<Clip> = emptyList(),
    val textOverlays: List<TextOverlay> = emptyList(),
    val audioTrack: AudioTrack? = null,
    val activeFilter: FilterPreset = FilterPreset.ORIGINAL,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    val totalDurationMs: Long
        get() = clips.sumOf { it.effectiveDurationMs }

    val coverThumbnailPath: String?
        get() = clips.firstOrNull()?.thumbnailPaths?.firstOrNull()
}

enum class ExportResolution(val heightPx: Int, val label: String) {
    RES_480P(480, "480p"),
    RES_720P(720, "720p"),
    RES_1080P(1080, "1080p")
}

enum class ExportQuality(val bitrateBps: Int) {
    STANDARD(4_000_000),
    HIGH(8_000_000),
    ULTRA(14_000_000)
}
