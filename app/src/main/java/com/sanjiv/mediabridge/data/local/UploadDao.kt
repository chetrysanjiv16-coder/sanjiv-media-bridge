package com.sanjiv.mediabridge.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.sanjiv.mediabridge.data.model.UploadBatch
import com.sanjiv.mediabridge.data.model.UploadItemEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface UploadDao {

    @Query("SELECT * FROM upload_batches ORDER BY createdAtDubai DESC")
    fun observeAllBatches(): Flow<List<UploadBatch>>

    @Query("SELECT * FROM upload_items ORDER BY batchId DESC, originalFilename ASC")
    fun observeAllItems(): Flow<List<UploadItemEntity>>

    @Query("SELECT * FROM upload_items WHERE batchId = :batchId ORDER BY originalFilename ASC")
    fun observeItemsForBatch(batchId: String): Flow<List<UploadItemEntity>>

    @Query("SELECT * FROM upload_batches WHERE batchId = :batchId LIMIT 1")
    suspend fun getBatch(batchId: String): UploadBatch?

    @Query("SELECT * FROM upload_items WHERE batchId = :batchId ORDER BY originalFilename ASC")
    suspend fun getItemsForBatch(batchId: String): List<UploadItemEntity>

    @Query("SELECT * FROM upload_items WHERE id = :itemId LIMIT 1")
    suspend fun getItem(itemId: String): UploadItemEntity?

    @Query("SELECT EXISTS(SELECT 1 FROM upload_items WHERE sha256 = :sha256 AND status = 'COMPLETED')")
    suspend fun isHashAlreadyUploaded(sha256: String): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBatch(batch: UploadBatch)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItems(items: List<UploadItemEntity>)

    @Update
    suspend fun updateBatch(batch: UploadBatch)

    @Update
    suspend fun updateItem(item: UploadItemEntity)

    @Query("UPDATE upload_items SET bytesUploaded = :bytes, status = :status, errorMessage = :error WHERE id = :itemId")
    suspend fun updateProgress(itemId: String, bytes: Long, status: String, error: String? = null)

    @Query("UPDATE upload_items SET resumableSessionUri = :uri WHERE id = :itemId")
    suspend fun updateSessionUri(itemId: String, uri: String?)

    @Query("UPDATE upload_items SET status = :status WHERE batchId = :batchId AND status IN ('PENDING', 'UPLOADING', 'FAILED')")
    suspend fun updatePendingItemsStatus(batchId: String, status: String)

    @Query("UPDATE upload_batches SET status = :status, uploadedFiles = :uploadedCount, driveBatchFolderId = COALESCE(:folderId, driveBatchFolderId) WHERE batchId = :batchId")
    suspend fun updateBatchStatus(batchId: String, status: String, uploadedCount: Int, folderId: String? = null)

    @Query("DELETE FROM upload_batches")
    suspend fun deleteAllHistory()
}
