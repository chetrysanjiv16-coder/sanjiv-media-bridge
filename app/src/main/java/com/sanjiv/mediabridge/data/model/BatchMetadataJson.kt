package com.sanjiv.mediabridge.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class BatchMetadataJson(
    @SerialName("batch_id") val batchId: String,
    @SerialName("uploaded_at_dubai") val uploadedAtDubai: String,
    val timezone: String = "Asia/Dubai",
    val note: String,
    @SerialName("gps_metadata_included") val gpsMetadataIncluded: Boolean,
    val files: List<BatchFileMetadata>
)

@Serializable
data class BatchFileMetadata(
    @SerialName("original_filename") val originalFilename: String,
    @SerialName("mime_type") val mimeType: String,
    @SerialName("media_type") val mediaType: String,
    @SerialName("size_bytes") val sizeBytes: Long,
    val width: Int,
    val height: Int,
    @SerialName("duration_ms") val durationMs: Long? = null,
    val sha256: String,
    @SerialName("drive_file_id") val driveFileId: String? = null,
    val status: String
)
