package com.sanjiv.mediabridge.util

import android.content.Context
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import com.sanjiv.mediabridge.data.model.SelectedMediaItem

object MediaMetadataExtractor {

    suspend fun extract(
        context: Context,
        uri: Uri,
        isDuplicateChecker: suspend (String) -> Boolean
    ): SelectedMediaItem {
        val resolver = context.contentResolver
        val mimeType = resolver.getType(uri) ?: "application/octet-stream"
        val isVideo = mimeType.startsWith("video/")

        var displayName = if (isVideo) "video.mp4" else "photo.jpg"
        var sizeBytes = 0L

        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (nameIdx >= 0) cursor.getString(nameIdx)?.let { displayName = it }
                if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) sizeBytes = cursor.getLong(sizeIdx)
            }
        }

        var width = 0
        var height = 0
        var durationMs: Long? = null

        if (isVideo) {
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(context, uri)
                width = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
                height = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
                durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()
            } catch (_: Exception) {
                // Keep defaults if metadata cannot be read.
            } finally {
                runCatching { retriever.release() }
            }
        } else {
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, opts)
            }
            width = opts.outWidth.coerceAtLeast(0)
            height = opts.outHeight.coerceAtLeast(0)
        }

        val sha256 = HashUtils.sha256(resolver, uri)
        val isDuplicate = isDuplicateChecker(sha256)

        return SelectedMediaItem(
            uri = uri,
            displayName = displayName,
            mimeType = mimeType,
            isVideo = isVideo,
            sizeBytes = sizeBytes,
            width = width,
            height = height,
            durationMs = durationMs,
            sha256 = sha256,
            isDuplicate = isDuplicate
        )
    }
}
