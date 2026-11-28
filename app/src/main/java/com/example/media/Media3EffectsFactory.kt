package com.example.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.annotation.OptIn
import androidx.core.content.res.ResourcesCompat
import androidx.media3.common.C
import androidx.media3.common.Effect
import androidx.media3.common.MediaItem
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.AudioProcessor.AudioFormat
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.audio.SonicAudioProcessor
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BitmapOverlay
import androidx.media3.effect.Brightness
import androidx.media3.effect.Contrast
import androidx.media3.effect.HslAdjustment
import androidx.media3.effect.OverlayEffect
import androidx.media3.effect.Presentation
import androidx.media3.effect.RgbAdjustment
import androidx.media3.effect.RgbFilter
import androidx.media3.effect.SpeedChangeEffect
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.Effects
import com.example.R
import com.example.data.model.AudioTrack
import com.example.data.model.Clip
import com.example.data.model.FilterPreset
import com.example.data.model.MediaType
import com.example.data.model.OverlayFontStyle
import com.example.data.model.Project
import com.example.data.model.TextOverlay
import java.nio.ByteBuffer
import kotlin.math.roundToInt

/**
 * Custom PCM 16-bit AudioProcessor that scales audio sample amplitude by [gain].
 * Used for both per-clip volume / mute and background music track mixing.
 */
@OptIn(UnstableApi::class)
class GainAudioProcessor(private val gain: Float) : BaseAudioProcessor() {

    override fun onConfigure(inputAudioFormat: AudioFormat): AudioFormat {
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT) {
            return AudioFormat.NOT_SET
        }
        return inputAudioFormat
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return

        val out = replaceOutputBuffer(remaining)
        val clampedGain = gain.coerceIn(0f, 1.5f)
        while (inputBuffer.hasRemaining()) {
            val sample = inputBuffer.getShort()
            val scaled = (sample * clampedGain)
                .roundToInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
            out.putShort(scaled)
        }
        out.flip()
    }
}

@OptIn(UnstableApi::class)
object Media3EffectsFactory {

    fun videoEffectsForFilter(preset: FilterPreset): List<Effect> {
        return when (preset) {
            FilterPreset.ORIGINAL -> emptyList()
            FilterPreset.WARM -> listOf(
                RgbAdjustment.Builder()
                    .setRedScale(1.16f)
                    .setGreenScale(1.03f)
                    .setBlueScale(0.84f)
                    .build()
            )
            FilterPreset.COOL -> listOf(
                RgbAdjustment.Builder()
                    .setRedScale(0.86f)
                    .setGreenScale(1.02f)
                    .setBlueScale(1.20f)
                    .build()
            )
            FilterPreset.BW -> listOf(
                RgbFilter.createGrayscaleFilter()
            )
            FilterPreset.VINTAGE -> listOf(
                RgbAdjustment.Builder()
                    .setRedScale(1.10f)
                    .setGreenScale(0.95f)
                    .setBlueScale(0.75f)
                    .build(),
                Contrast(-0.10f)
            )
            FilterPreset.VIVID -> listOf(
                HslAdjustment.Builder()
                    .adjustSaturation(38f)
                    .build(),
                Contrast(0.14f)
            )
            FilterPreset.DRAMATIC -> listOf(
                Contrast(0.32f),
                Brightness(-0.08f)
            )
            FilterPreset.FADE -> listOf(
                Contrast(-0.22f),
                Brightness(0.09f)
            )
        }
    }

    fun buildComposition(
        context: Context,
        project: Project,
        includeBakedText: Boolean,
        targetHeightPx: Int? = null
    ): Composition {
        val editedClips = project.clips.map { clip ->
            buildEditedClip(
                clip = clip,
                globalFilter = project.activeFilter
            )
        }

        val videoSequence = EditedMediaItemSequence.withAudioAndVideoFrom(editedClips)

        val sequences = mutableListOf(videoSequence)
        val musicTrack: AudioTrack? = project.audioTrack
        if (musicTrack != null && !musicTrack.isMuted && musicTrack.volume > 0.01f) {
            val audioMediaItem = MediaItem.fromUri(Uri.parse(musicTrack.uri))
            val audioProcessors = listOf<AudioProcessor>(GainAudioProcessor(musicTrack.volume))
            val editedAudio = EditedMediaItem.Builder(audioMediaItem)
                .setDurationUs((musicTrack.durationMs.coerceAtLeast(1000L)) * 1000L)
                .setEffects(Effects(audioProcessors, emptyList()))
                .build()
            val audioSequence = EditedMediaItemSequence.withAudioFrom(listOf(editedAudio))
                .buildUpon()
                .setIsLooping(true)
                .build()
            sequences.add(audioSequence)
        }

        val compositionVideoEffects = mutableListOf<Effect>()
        if (targetHeightPx != null) {
            compositionVideoEffects.add(Presentation.createForHeight(targetHeightPx))
        }
        if (includeBakedText && project.textOverlays.isNotEmpty()) {
            val overlayHeight = targetHeightPx ?: 1080
            val overlayWidth = ((overlayHeight * 9f) / 16f).roundToInt().coerceAtLeast(360)
            val overlayBitmap = renderTextOverlaysBitmap(
                context = context,
                overlays = project.textOverlays,
                widthPx = overlayWidth,
                heightPx = overlayHeight
            )
            val bitmapOverlay = BitmapOverlay.createStaticBitmapOverlay(overlayBitmap)
            compositionVideoEffects.add(OverlayEffect(listOf(bitmapOverlay)))
        }

        return Composition.Builder(sequences)
            .setEffects(Effects(emptyList(), compositionVideoEffects))
            .build()
    }

    private fun buildEditedClip(
        clip: Clip,
        globalFilter: FilterPreset
    ): EditedMediaItem {
        val mediaItemBuilder = MediaItem.Builder()
            .setUri(Uri.parse(clip.uri))

        if (clip.mediaType == MediaType.IMAGE) {
            val trimmedDuration = (clip.trimEndMs - clip.trimStartMs).coerceAtLeast(500L)
            mediaItemBuilder.setImageDurationMs(trimmedDuration)
        } else {
            mediaItemBuilder.setClippingConfiguration(
                MediaItem.ClippingConfiguration.Builder()
                    .setStartPositionMs(clip.trimStartMs.coerceAtLeast(0L))
                    .setEndPositionMs(clip.trimEndMs.coerceAtLeast(clip.trimStartMs + 250L))
                    .build()
            )
        }

        val audioProcessors = mutableListOf<AudioProcessor>()
        val videoEffects = mutableListOf<Effect>()

        val effectiveSpeed = clip.speed.coerceIn(0.25f, 4f)
        if (effectiveSpeed != 1f) {
            videoEffects.add(SpeedChangeEffect(effectiveSpeed))
            if (clip.mediaType == MediaType.VIDEO && !clip.isMuted) {
                val sonic = SonicAudioProcessor().apply {
                    setSpeed(effectiveSpeed)
                }
                audioProcessors.add(sonic)
            }
        }

        if (clip.mediaType == MediaType.VIDEO && !clip.isMuted && clip.volume != 1f) {
            audioProcessors.add(GainAudioProcessor(clip.volume))
        }

        val activePreset = if (globalFilter != FilterPreset.ORIGINAL) globalFilter else clip.filterPreset
        videoEffects.addAll(videoEffectsForFilter(activePreset))

        val builder = EditedMediaItem.Builder(mediaItemBuilder.build())
            .setEffects(Effects(audioProcessors, videoEffects))

        if (clip.mediaType == MediaType.IMAGE) {
            builder.setFrameRate(30)
            val trimmedDuration = (clip.trimEndMs - clip.trimStartMs).coerceAtLeast(500L)
            builder.setDurationUs(trimmedDuration * 1000L)
        } else {
            builder.setDurationUs(clip.sourceDurationMs.coerceAtLeast(500L) * 1000L)
            if (clip.isMuted) {
                builder.setRemoveAudio(true)
            }
        }

        return builder.build()
    }

    private fun renderTextOverlaysBitmap(
        context: Context,
        overlays: List<TextOverlay>,
        widthPx: Int,
        heightPx: Int
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.TRANSPARENT)

        for (overlay in overlays) {
            if (overlay.text.isBlank()) continue
            val typeface = resolveTypeface(context, overlay.fontStyle)
            val scaledTextSize = (overlay.fontSizeSp / 26f) * (heightPx * 0.042f)
            val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = overlay.colorHex.toInt()
                textSize = scaledTextSize
                this.typeface = typeface
                setShadowLayer(8f, 0f, 3f, Color.argb(185, 0, 0, 0))
            }

            val maxTextWidth = (widthPx * 0.84f).roundToInt().coerceAtLeast(100)
            val staticLayout = StaticLayout.Builder.obtain(
                overlay.text,
                0,
                overlay.text.length,
                textPaint,
                maxTextWidth
            )
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .setIncludePad(false)
                .build()

            val cx = overlay.xFraction.coerceIn(0.08f, 0.92f) * widthPx
            val cy = overlay.yFraction.coerceIn(0.08f, 0.92f) * heightPx

            canvas.save()
            canvas.translate(cx - maxTextWidth / 2f, cy - staticLayout.height / 2f)
            staticLayout.draw(canvas)
            canvas.restore()
        }

        return bitmap
    }

    private fun resolveTypeface(context: Context, fontStyle: OverlayFontStyle): Typeface {
        val fontRes = when (fontStyle) {
            OverlayFontStyle.BOLD_SANS -> R.font.plus_jakarta_sans
            OverlayFontStyle.DISPLAY -> R.font.space_grotesk
            OverlayFontStyle.MONO -> R.font.jetbrains_mono
            OverlayFontStyle.ARABIC_CLEAN -> R.font.cairo
        }
        return runCatching { ResourcesCompat.getFont(context, fontRes) }.getOrNull()
            ?: Typeface.DEFAULT_BOLD
    }
}
