package com.example.media

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import com.example.data.model.Clip
import com.example.data.model.MediaType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

object MediaMetadataHelper {

    /**
     * Imports a user-selected video or image URI, extracts its duration and filmstrip thumbnails,
     * and returns a ready-to-edit [Clip] or null if the media format is unreadable.
     */
    suspend fun createClipFromUri(context: Context, uri: Uri): Clip? = withContext(Dispatchers.IO) {
        // Attempt to persist read access across app restarts (supported by OpenDocument and modern Photo Picker)
        runCatching {
            context.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        }

        val mimeType = context.contentResolver.getType(uri).orEmpty()
        val displayName = queryDisplayName(context, uri) ?: "Clip"
        val isImage = mimeType.startsWith("image/") ||
            displayName.endsWith(".jpg", ignoreCase = true) ||
            displayName.endsWith(".jpeg", ignoreCase = true) ||
            displayName.endsWith(".png", ignoreCase = true) ||
            displayName.endsWith(".webp", ignoreCase = true)

        val clipId = UUID.randomUUID().toString()
        val thumbDir = File(context.filesDir, "thumbs/$clipId").apply { mkdirs() }

        if (isImage) {
            val thumbPath = createImageThumbnail(context, uri, thumbDir) ?: return@withContext null
            val defaultImageDurationMs = 4000L
            return@withContext Clip(
                id = clipId,
                uri = uri.toString(),
                displayName = displayName,
                mediaType = MediaType.IMAGE,
                sourceDurationMs = defaultImageDurationMs,
                trimStartMs = 0L,
                trimEndMs = defaultImageDurationMs,
                thumbnailPaths = listOf(thumbPath)
            )
        }

        // Video import via MediaMetadataRetriever
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            val durationStr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
            val durationMs = durationStr?.toLongOrNull()?.coerceAtLeast(500L) ?: return@withContext null

            val frameCount = (durationMs / 2500L).toInt().coerceIn(3, 10)
            val thumbs = mutableListOf<String>()
            for (i in 0 until frameCount) {
                val timeUs = ((i.toDouble() / frameCount) * durationMs * 1000.0).toLong()
                val bitmap = retriever.getFrameAtTime(
                    timeUs,
                    MediaMetadataRetriever.OPTION_CLOSEST_SYNC
                )
                if (bitmap != null) {
                    val scaled = scaleBitmapForThumb(bitmap, 160)
                    val outFile = File(thumbDir, "frame_$i.jpg")
                    FileOutputStream(outFile).use { fos ->
                        scaled.compress(Bitmap.CompressFormat.JPEG, 78, fos)
                    }
                    if (scaled != bitmap) bitmap.recycle()
                    scaled.recycle()
                    thumbs.add(outFile.absolutePath)
                }
            }

            if (thumbs.isEmpty()) {
                // Try at least frame 0
                retriever.getFrameAtTime(0L)?.let { bmp ->
                    val scaled = scaleBitmapForThumb(bmp, 160)
                    val outFile = File(thumbDir, "frame_0.jpg")
                    FileOutputStream(outFile).use { fos ->
                        scaled.compress(Bitmap.CompressFormat.JPEG, 80, fos)
                    }
                    if (scaled != bmp) bmp.recycle()
                    scaled.recycle()
                    thumbs.add(outFile.absolutePath)
                }
            }

            Clip(
                id = clipId,
                uri = uri.toString(),
                displayName = displayName,
                mediaType = MediaType.VIDEO,
                sourceDurationMs = durationMs,
                trimStartMs = 0L,
                trimEndMs = durationMs,
                thumbnailPaths = thumbs
            )
        } catch (_: Throwable) {
            null
        } finally {
            runCatching { retriever.release() }
        }
    }

    suspend fun getAudioInfo(context: Context, uri: Uri): Pair<String, Long>? = withContext(Dispatchers.IO) {
        runCatching {
            context.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        }
        val name = queryDisplayName(context, uri) ?: "Audio Track"
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull()
                ?.coerceAtLeast(1000L) ?: 30_000L
            name to durationMs
        } catch (_: Throwable) {
            null
        } finally {
            runCatching { retriever.release() }
        }
    }

    suspend fun createClipFromLocalImage(
        context: Context,
        imageFile: File,
        label: String
    ): Clip? = withContext(Dispatchers.IO) {
        if (!imageFile.exists()) return@withContext null
        val clipId = UUID.randomUUID().toString()
        val thumbDir = File(context.filesDir, "thumbs/$clipId").apply { mkdirs() }
        val persistentCopy = File(thumbDir, "studio_asset.png")
        imageFile.copyTo(persistentCopy, overwrite = true)
        val defaultDuration = 4000L
        Clip(
            id = clipId,
            uri = Uri.fromFile(persistentCopy).toString(),
            displayName = label,
            mediaType = MediaType.IMAGE,
            sourceDurationMs = defaultDuration,
            trimStartMs = 0L,
            trimEndMs = defaultDuration,
            thumbnailPaths = listOf(persistentCopy.absolutePath)
        )
    }

    private fun createImageThumbnail(context: Context, uri: Uri, thumbDir: File): String? {
        return try {
            val raw = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream)
            } ?: return null
            val scaled = scaleBitmapForThumb(raw, 200)
            val outFile = File(thumbDir, "img_thumb.jpg")
            FileOutputStream(outFile).use { fos ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 82, fos)
            }
            if (scaled != raw) raw.recycle()
            scaled.recycle()
            outFile.absolutePath
        } catch (_: Throwable) {
            null
        }
    }

    private fun scaleBitmapForThumb(bitmap: Bitmap, targetHeight: Int): Bitmap {
        if (bitmap.height <= targetHeight) return bitmap
        val ratio = targetHeight.toFloat() / bitmap.height.toFloat()
        val targetWidth = (bitmap.width * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, targetWidth, targetHeight, true)
    }

    private fun queryDisplayName(context: Context, uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) cursor.getString(idx) else null
                    } else null
                }
        }.getOrNull()
    }
}
