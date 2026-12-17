package com.sanjiv.mediabridge.data.model

import android.net.Uri

data class SelectedMediaItem(
    val uri: Uri,
    val displayName: String,
    val mimeType: String,
    val isVideo: Boolean,
    val sizeBytes: Long,
    val width: Int,
    val height: Int,
    val durationMs: Long?,
    val sha256: String,
    val isDuplicate: Boolean = false
)
