package com.sanjiv.mediabridge.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.sanjiv.mediabridge.MediaBridgeApp
import com.sanjiv.mediabridge.data.model.BatchFileMetadata
import com.sanjiv.mediabridge.data.model.BatchMetadataJson
import com.sanjiv.mediabridge.data.remote.DriveApiClient
import com.sanjiv.mediabridge.util.FormatUtils
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

class UploadBatchWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    private val app = appContext as MediaBridgeApp
    private val dao = app.database.uploadDao()
    private val json = Json { prettyPrint = true }

    override suspend fun doWork(): Result {
        val batchId = inputData.getString(UploadWorkScheduler.KEY_BATCH_ID)
            ?: return Result.failure()
        val rootFolderName = inputData.getString(UploadWorkScheduler.KEY_DRIVE_FOLDER_NAME)
            ?: "Sanjiv Instagram Media Inbox"

        val token = app.tokenStorage.getAccessToken()
            ?: run {
                dao.updateBatchStatus(batchId, "FAILED", 0)
                return Result.failure()
            }

        val batch = dao.getBatch(batchId) ?: return Result.failure()
        val items = dao.getItemsForBatch(batchId)
        val driveClient = DriveApiClient(token)

        return try {
            val inboxFolderId = driveClient.findOrCreateFolder(rootFolderName)
            val batchFolderId = batch.driveBatchFolderId
                ?: driveClient.findOrCreateFolder("batch_${batchId.take(8)}", inboxFolderId)

            dao.updateBatchStatus(
                batchId = batchId,
                status = "UPLOADING",
                uploadedCount = items.count { it.status == "COMPLETED" },
                folderId = batchFolderId
            )

            for (item in items) {
                if (isStopped) {
                    dao.updatePendingItemsStatus(batchId, "PAUSED")
                    dao.updateBatchStatus(
                        batchId = batchId,
                        status = "PAUSED",
                        uploadedCount = dao.getItemsForBatch(batchId).count { it.status == "COMPLETED" },
                        folderId = batchFolderId
                    )
                    return Result.success()
                }

                if (item.status == "COMPLETED" || item.status == "SKIPPED_DUPLICATE") {
                    continue
                }

                val stagedFile = File(item.stagedFilePath)
                if (!stagedFile.exists()) {
                    dao.updateProgress(item.id, 0L, "FAILED", "Staged file is missing.")
                    continue
                }

                dao.updateProgress(item.id, item.bytesUploaded, "UPLOADING")

                val sessionUri = item.resumableSessionUri ?: driveClient.startResumableSession(
                    fileName = item.originalFilename,
                    mimeType = item.mimeType,
                    parentFolderId = batchFolderId,
                    totalBytes = stagedFile.length()
                ).also { newUri ->
                    dao.updateSessionUri(item.id, newUri)
                }

                try {
                    val driveId = driveClient.uploadFileResumable(
                        sessionUri = sessionUri,
                        file = stagedFile,
                        mimeType = item.mimeType,
                        startOffset = item.bytesUploaded,
                        onProgress = { uploaded ->
                            dao.updateProgress(item.id, uploaded, "UPLOADING")
                        },
                        shouldStop = { isStopped }
                    )

                    if (isStopped && driveId == null) {
                        dao.updateProgress(item.id, dao.getItem(item.id)?.bytesUploaded ?: 0L, "PAUSED")
                        dao.updateBatchStatus(
                            batchId = batchId,
                            status = "PAUSED",
                            uploadedCount = dao.getItemsForBatch(batchId).count { it.status == "COMPLETED" },
                            folderId = batchFolderId
                        )
                        return Result.success()
                    }

                    if (!driveId.isNullOrBlank()) {
                        val updated = (dao.getItem(item.id) ?: item).copy(
                            status = "COMPLETED",
                            driveFileId = driveId,
                            bytesUploaded = stagedFile.length(),
                            errorMessage = null,
                            completedAtDubai = FormatUtils.nowDubaiIso()
                        )
                        dao.updateItem(updated)
                        // Clean up staged copy after successful upload.
                        runCatching { stagedFile.delete() }
                    }
                } catch (e: DriveApiClient.DriveException) {
                    if (e.httpCode == 401) {
                        dao.updateProgress(item.id, item.bytesUploaded, "FAILED", "Google sign-in expired. Please sign in again.")
                        dao.updateBatchStatus(
                            batchId = batchId,
                            status = "FAILED",
                            uploadedCount = dao.getItemsForBatch(batchId).count { it.status == "COMPLETED" },
                            folderId = batchFolderId
                        )
                        return Result.failure()
                    } else {
                        dao.updateProgress(item.id, item.bytesUploaded, "FAILED", e.localizedMessage)
                    }
                }
            }

            // Refresh items and write batch.json
            val finalItems = dao.getItemsForBatch(batchId)
            val completedCount = finalItems.count { it.status == "COMPLETED" }
            val hasFailures = finalItems.any { it.status == "FAILED" }

            val metadata = BatchMetadataJson(
                batchId = batchId,
                uploadedAtDubai = FormatUtils.nowDubaiIso(),
                timezone = "Asia/Dubai",
                note = batch.note,
                gpsMetadataIncluded = batch.includeLocation,
                files = finalItems.map { item ->
                    BatchFileMetadata(
                        originalFilename = item.originalFilename,
                        mimeType = item.mimeType,
                        mediaType = item.mediaType,
                        sizeBytes = item.sizeBytes,
                        width = item.width,
                        height = item.height,
                        durationMs = item.durationMs,
                        sha256 = item.sha256,
                        driveFileId = item.driveFileId,
                        status = item.status
                    )
                }
            )
            driveClient.uploadJsonFile(
                fileName = "batch.json",
                parentFolderId = batchFolderId,
                jsonContent = json.encodeToString(metadata)
            )

            dao.updateBatchStatus(
                batchId = batchId,
                status = if (hasFailures) "FAILED" else "COMPLETED",
                uploadedCount = completedCount,
                folderId = batchFolderId
            )

            if (hasFailures) Result.retry() else Result.success()
        } catch (e: DriveApiClient.DriveException) {
            dao.updateBatchStatus(
                batchId = batchId,
                status = "FAILED",
                uploadedCount = dao.getItemsForBatch(batchId).count { it.status == "COMPLETED" }
            )
            if (e.httpCode in listOf(401, 403)) Result.failure() else Result.retry()
        } catch (_: Exception) {
            dao.updateBatchStatus(
                batchId = batchId,
                status = "FAILED",
                uploadedCount = dao.getItemsForBatch(batchId).count { it.status == "COMPLETED" }
            )
            Result.retry()
        }
    }
}
