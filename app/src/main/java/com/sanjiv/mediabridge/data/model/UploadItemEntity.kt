package com.sanjiv.mediabridge.data.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "upload_items",
    foreignKeys = [
        ForeignKey(
            entity = UploadBatch::class,
            parentColumns = ["batchId"],
            childColumns = ["batchId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index("batchId"),
        Index("sha256")
    ]
)
data class UploadItemEntity(
    @PrimaryKey val id: String,
    val batchId: String,
    val originalFilename: String,
    val mimeType: String,
    val mediaType: String, // "photo" or "video"
    val sizeBytes: Long,
    val width: Int,
    val height: Int,
    val durationMs: Long?,
    val sha256: String,
    val stagedFilePath: String,
    val resumableSessionUri: String? = null,
    val bytesUploaded: Long = 0L,
    val status: String, // PENDING, UPLOADING, PAUSED, COMPLETED, SKIPPED_DUPLICATE, FAILED
    val driveFileId: String? = null,
    val errorMessage: String? = null,
    val completedAtDubai: String? = null
)
