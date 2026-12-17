package com.sanjiv.mediabridge.ui.state

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.sanjiv.mediabridge.MediaBridgeApp
import com.sanjiv.mediabridge.R
import com.sanjiv.mediabridge.data.model.AppSettings
import com.sanjiv.mediabridge.data.model.SelectedMediaItem
import com.sanjiv.mediabridge.data.model.UploadBatch
import com.sanjiv.mediabridge.data.model.UploadItemEntity
import com.sanjiv.mediabridge.util.ExifSanitizer
import com.sanjiv.mediabridge.util.FormatUtils
import com.sanjiv.mediabridge.util.MediaMetadataExtractor
import com.sanjiv.mediabridge.work.UploadWorkScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

class MediaBridgeViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as MediaBridgeApp
    private val dao = app.database.uploadDao()

    val settings: StateFlow<AppSettings> = app.settingsStore.settings.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        AppSettings()
    )

    val batches: StateFlow<List<UploadBatch>> = dao.observeAllBatches().stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    val allUploadItems: StateFlow<List<UploadItemEntity>> = dao.observeAllItems().stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    private val _selectedMedia = MutableStateFlow<List<SelectedMediaItem>>(emptyList())
    val selectedMedia: StateFlow<List<SelectedMediaItem>> = _selectedMedia.asStateFlow()

    private val _batchNote = MutableStateFlow("")
    val batchNote: StateFlow<String> = _batchNote.asStateFlow()

    private val _isAnalyzingSelection = MutableStateFlow(false)
    val isAnalyzingSelection: StateFlow<Boolean> = _isAnalyzingSelection.asStateFlow()

    private val _isSignedIn = MutableStateFlow(!app.tokenStorage.getAccessToken().isNullOrBlank())
    val isSignedIn: StateFlow<Boolean> = _isSignedIn.asStateFlow()

    private val _activeBatchId = MutableStateFlow<String?>(null)
    val activeBatchId: StateFlow<String?> = _activeBatchId.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun showMessage(message: String) {
        _statusMessage.value = message
    }

    fun onAccessTokenReceived(token: String) {
        app.tokenStorage.saveAccessToken(token)
        _isSignedIn.value = true
        _statusMessage.value = "Connected to Google Drive (drive.file scope only)."
    }

    fun signOut() {
        app.tokenStorage.clearAll()
        _isSignedIn.value = false
        _statusMessage.value = "Signed out. Stored token removed from Android Keystore."
    }

    fun updateNote(text: String) {
        _batchNote.value = text
    }

    fun setWifiOnly(enabled: Boolean) {
        viewModelScope.launch { app.settingsStore.setWifiOnly(enabled) }
    }

    fun setIncludeLocation(enabled: Boolean) {
        viewModelScope.launch { app.settingsStore.setIncludeLocationMetadata(enabled) }
    }

    fun onMediaPicked(uris: List<Uri>, onReady: () -> Unit) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            _isAnalyzingSelection.value = true
            val extracted = withContext(Dispatchers.IO) {
                uris.take(20).map { uri ->
                    MediaMetadataExtractor.extract(app, uri) { sha ->
                        dao.isHashAlreadyUploaded(sha)
                    }
                }
            }
            _selectedMedia.value = extracted
            _isAnalyzingSelection.value = false
            onReady()
        }
    }

    fun removeSelectedItem(uri: Uri) {
        _selectedMedia.value = _selectedMedia.value.filterNot { it.uri == uri }
    }

    fun startUploadBatch(onStarted: () -> Unit) {
        val items = _selectedMedia.value
        if (items.isEmpty()) {
            _statusMessage.value = "Select at least one photo or video first."
            return
        }
        if (!_isSignedIn.value) {
            _statusMessage.value = "Please connect Google Drive first."
            return
        }

        val currentSettings = settings.value
        val note = _batchNote.value.trim()
        val batchId = UUID.randomUUID().toString()
        val folderName = app.getString(R.string.drive_folder_name)

        viewModelScope.launch {
            val entities = withContext(Dispatchers.IO) {
                val stagedDir = File(app.filesDir, "staged/$batchId").apply { mkdirs() }
                items.map { item ->
                    val alreadyUploaded = dao.isHashAlreadyUploaded(item.sha256)
                    val targetFile = File(stagedDir, "${UUID.randomUUID().toString().take(6)}_${item.displayName}")

                    if (!alreadyUploaded) {
                        app.contentResolver.openInputStream(item.uri)?.use { input ->
                            targetFile.outputStream().use { output -> input.copyTo(output) }
                        }
                        if (!currentSettings.includeLocationMetadata) {
                            ExifSanitizer.stripGpsIfImage(targetFile, item.mimeType)
                        }
                    }

                    UploadItemEntity(
                        id = UUID.randomUUID().toString(),
                        batchId = batchId,
                        originalFilename = item.displayName,
                        mimeType = item.mimeType,
                        mediaType = if (item.isVideo) "video" else "photo",
                        sizeBytes = if (!alreadyUploaded && targetFile.exists()) targetFile.length() else item.sizeBytes,
                        width = item.width,
                        height = item.height,
                        durationMs = item.durationMs,
                        sha256 = item.sha256,
                        stagedFilePath = targetFile.absolutePath,
                        status = if (alreadyUploaded) "SKIPPED_DUPLICATE" else "PENDING"
                    )
                }
            }

            val batch = UploadBatch(
                batchId = batchId,
                note = note,
                createdAtDubai = FormatUtils.nowDubaiIso(),
                includeLocation = currentSettings.includeLocationMetadata,
                wifiOnly = currentSettings.wifiOnly,
                status = "QUEUED",
                totalFiles = entities.size,
                uploadedFiles = 0
            )
            dao.insertBatch(batch)
            dao.insertItems(entities)

            _activeBatchId.value = batchId
            _selectedMedia.value = emptyList()
            _batchNote.value = ""

            UploadWorkScheduler.enqueueBatch(
                context = app,
                batchId = batchId,
                wifiOnly = currentSettings.wifiOnly,
                folderName = folderName
            )
            onStarted()
        }
    }

    fun pauseBatch(batchId: String) {
        UploadWorkScheduler.pauseBatch(app, batchId)
        viewModelScope.launch {
            dao.updatePendingItemsStatus(batchId, "PAUSED")
            dao.updateBatchStatus(
                batchId = batchId,
                status = "PAUSED",
                uploadedCount = dao.getItemsForBatch(batchId).count { it.status == "COMPLETED" }
            )
        }
    }

    fun resumeOrRetryBatch(batchId: String) {
        viewModelScope.launch {
            val currentSettings = settings.value
            val items = dao.getItemsForBatch(batchId)
            items.filter { it.status == "PAUSED" || it.status == "FAILED" }.forEach { item ->
                dao.updateProgress(item.id, item.bytesUploaded, "PENDING", null)
            }
            UploadWorkScheduler.enqueueBatch(
                context = app,
                batchId = batchId,
                wifiOnly = currentSettings.wifiOnly,
                folderName = app.getString(R.string.drive_folder_name)
            )
        }
    }

    fun deleteUploadHistory() {
        viewModelScope.launch(Dispatchers.IO) {
            dao.deleteAllHistory()
            val stagedRoot = File(app.filesDir, "staged")
            if (stagedRoot.exists()) stagedRoot.deleteRecursively()
            _activeBatchId.value = null
            _statusMessage.value = "Local upload history deleted. Files already in Google Drive remain untouched."
        }
    }
}
