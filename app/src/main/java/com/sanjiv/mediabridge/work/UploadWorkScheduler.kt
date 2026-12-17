package com.sanjiv.mediabridge.work

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf

object UploadWorkScheduler {

    const val KEY_BATCH_ID = "batch_id"
    const val KEY_DRIVE_FOLDER_NAME = "drive_folder_name"

    fun workNameForBatch(batchId: String) = "upload_batch_$batchId"

    fun enqueueBatch(context: Context, batchId: String, wifiOnly: Boolean, folderName: String) {
        val networkType = if (wifiOnly) NetworkType.UNMETERED else NetworkType.CONNECTED
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(networkType)
            .build()

        val request = OneTimeWorkRequestBuilder<UploadBatchWorker>()
            .setConstraints(constraints)
            .setInputData(
                workDataOf(
                    KEY_BATCH_ID to batchId,
                    KEY_DRIVE_FOLDER_NAME to folderName
                )
            )
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            workNameForBatch(batchId),
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    fun pauseBatch(context: Context, batchId: String) {
        WorkManager.getInstance(context).cancelUniqueWork(workNameForBatch(batchId))
    }
}
