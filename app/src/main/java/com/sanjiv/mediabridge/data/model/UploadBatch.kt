package com.sanjiv.mediabridge.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "upload_batches")
data class UploadBatch(
    @PrimaryKey val batchId: String,
    val note: String,
    val createdAtDubai: String,
    val includeLocation: Boolean,
    val wifiOnly: Boolean,
    val status: String, // QUEUED, UPLOADING, PAUSED, COMPLETED, FAILED
    val driveBatchFolderId: String? = null,
    val totalFiles: Int,
    val uploadedFiles: Int = 0
)
