package com.example.data.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import kotlinx.coroutines.delay
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

enum class VideoAspectRatio(val label: String, val widthPx: Int, val heightPx: Int) {
    LANDSCAPE_16_9("16:9", 960, 540),
    PORTRAIT_9_16("9:16", 540, 960)
}

enum class MusicGenMode(val modelId: String, val maxSeconds: Int) {
    CLIP_30S("lyria-3-clip-preview", 30),
    PRO_FULL("lyria-3-pro-preview", 90)
}

data class GeneratedImageResult(
    val title: String,
    val modelLabel: String,
    val imagePath: String,
    val isSampleNotice: Boolean = true
)

data class GeneratedVideoResult(
    val title: String,
    val modelLabel: String,
    val aspectRatio: VideoAspectRatio,
    val previewSummary: String,
    val posterPath: String,
    val isSampleNotice: Boolean = true
)

data class GeneratedMusicResult(
    val title: String,
    val modelLabel: String,
    val durationSec: Int,
    val bpm: Int,
    val moodTags: List<String>,
    val isSampleNotice: Boolean = true
)

data class LiveVoiceMessage(
    val isUser: Boolean,
    val text: String,
    val timestampLabel: String
)

data class GroundedTrendResult(
    val summary: String,
    val sources: List<String>,
    val isSampleNotice: Boolean = true
)

/**
 * Single AI repository abstraction routing all generative & search-grounded features.
 * Currently backed by [PlaceholderAiStudioRepository] because Firebase setup was declined;
 * swap in a Firebase AI Logic implementation once Firebase is enabled.
 */
interface AiStudioRepository {
    suspend fun generateOrEditImage(
        context: Context,
        prompt: String,
        sourceImageUri: String?
    ): GeneratedImageResult

    suspend fun generateVideo(
        context: Context,
        prompt: String,
        sourceImageUri: String?,
        aspectRatio: VideoAspectRatio
    ): GeneratedVideoResult

    suspend fun generateMusic(
        prompt: String,
        mode: MusicGenMode
    ): GeneratedMusicResult

    suspend fun sendLiveVoiceTurn(userMessage: String): LiveVoiceMessage

    suspend fun searchGroundedTrends(query: String): GroundedTrendResult
}

class PlaceholderAiStudioRepository : AiStudioRepository {

    override suspend fun generateOrEditImage(
        context: Context,
        prompt: String,
        sourceImageUri: String?
    ): GeneratedImageResult {
        delay(650L)
        val cleanPrompt = prompt.trim().ifBlank { "Neon cyber studio backdrop" }
        val modeTag = if (sourceImageUri != null) "Image Edit (Sample)" else "Generated Image (Sample)"
        val path = renderLabeledSampleBitmap(
            context = context,
            badge = "[SAMPLE • Firebase Required]",
            title = modeTag,
            subtitle = cleanPrompt,
            width = 720,
            height = 720
        )
        return GeneratedImageResult(
            title = cleanPrompt,
            modelLabel = "gemini-nano-banana-2.1 (Sample)",
            imagePath = path
        )
    }

    override suspend fun generateVideo(
        context: Context,
        prompt: String,
        sourceImageUri: String?,
        aspectRatio: VideoAspectRatio
    ): GeneratedVideoResult {
        delay(750L)
        val cleanPrompt = prompt.trim().ifBlank { "Cinematic camera pan over neon skyline" }
        val kind = if (sourceImageUri != null) "Image-to-Video (Sample)" else "Text-to-Video (Sample)"
        val posterPath = renderLabeledSampleBitmap(
            context = context,
            badge = "[SAMPLE • ${aspectRatio.label} • Firebase Required]",
            title = kind,
            subtitle = cleanPrompt,
            width = aspectRatio.widthPx,
            height = aspectRatio.heightPx
        )
        return GeneratedVideoResult(
            title = cleanPrompt,
            modelLabel = "gemini-omni-1.2-flash (Sample)",
            aspectRatio = aspectRatio,
            previewSummary = "Sample ${aspectRatio.label} storyboard preview generated locally. Enable Firebase to render live cloud video.",
            posterPath = posterPath
        )
    }

    override suspend fun generateMusic(
        prompt: String,
        mode: MusicGenMode
    ): GeneratedMusicResult {
        delay(550L)
        val clean = prompt.trim().ifBlank { "Upbeat synthwave vlog beat" }
        return GeneratedMusicResult(
            title = "[Sample] $clean",
            modelLabel = "${mode.modelId} (Sample)",
            durationSec = mode.maxSeconds,
            bpm = 118,
            moodTags = listOf("Sample Track", "${mode.maxSeconds}s", "Synthwave")
        )
    }

    override suspend fun sendLiveVoiceTurn(userMessage: String): LiveVoiceMessage {
        delay(400L)
        val clean = userMessage.trim().ifBlank { "How should I pace my montage?" }
        return LiveVoiceMessage(
            isUser = false,
            text = "[Sample Live Response — Firebase Required] For \"$clean\", try cutting on every 4th beat at 1.25x speed and adding a Warm or Vivid filter.",
            timestampLabel = "gemini-3.8-live"
        )
    }

    override suspend fun searchGroundedTrends(query: String): GroundedTrendResult {
        delay(500L)
        val topic = query.trim().ifBlank { "short-form video pacing" }
        return GroundedTrendResult(
            summary = "[Sample Grounded Brief — Firebase Required] Sample insights for \"$topic\": Top-performing edits open with a 1.5s hook frame, bold high-contrast captions in the upper third, and crisp 60fps transitions.",
            sources = listOf(
                "Sample Source • Creator Trends Brief",
                "Sample Source • gemini-4-hydrogen (requires Firebase)"
            )
        )
    }

    private fun renderLabeledSampleBitmap(
        context: Context,
        badge: String,
        title: String,
        subtitle: String,
        width: Int,
        height: Int
    ): String {
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val bgPaint = Paint().apply {
            shader = LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                intArrayOf(Color.parseColor("#18152B"), Color.parseColor("#7C5CFF"), Color.parseColor("#132A38")),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = width * 0.042f
            isFakeBoldText = true
        }
        val badgePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#32D6FF")
            textSize = width * 0.032f
            isFakeBoldText = true
        }
        val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(220, 245, 245, 250)
            textSize = width * 0.034f
        }

        val maxW = (width * 0.82f).toInt().coerceAtLeast(120)
        canvas.drawText(badge, width * 0.09f, height * 0.16f, badgePaint)
        canvas.drawText(title, width * 0.09f, height * 0.25f, textPaint)

        val layout = StaticLayout.Builder.obtain(subtitle, 0, subtitle.length, subPaint, maxW)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .build()
        canvas.save()
        canvas.translate(width * 0.09f, height * 0.34f)
        layout.draw(canvas)
        canvas.restore()

        val dir = File(context.cacheDir, "ai_samples").apply { mkdirs() }
        val file = File(dir, "sample_${UUID.randomUUID()}.png")
        FileOutputStream(file).use { fos ->
            bmp.compress(Bitmap.CompressFormat.PNG, 92, fos)
        }
        bmp.recycle()
        return file.absolutePath
    }
}
