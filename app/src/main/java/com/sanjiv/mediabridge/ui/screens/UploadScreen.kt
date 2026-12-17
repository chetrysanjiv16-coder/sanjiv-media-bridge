package com.sanjiv.mediabridge.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.sanjiv.mediabridge.ui.state.MediaBridgeViewModel
import com.sanjiv.mediabridge.util.FormatUtils

@Composable
fun UploadScreen(viewModel: MediaBridgeViewModel) {
    val settings by viewModel.settings.collectAsState()
    val batches by viewModel.batches.collectAsState()
    val allItems by viewModel.allUploadItems.collectAsState()

    val currentBatch = batches.firstOrNull()
    val items = currentBatch?.let { b -> allItems.filter { it.batchId == b.batchId } }.orEmpty()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Uploads", style = MaterialTheme.typography.headlineSmall)

        Card(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Wi-Fi only", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Uploads wait for Wi-Fi when turned on.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Switch(
                    checked = settings.wifiOnly,
                    onCheckedChange = viewModel::setWifiOnly
                )
            }
        }

        if (currentBatch == null) {
            Text(
                text = "No active upload batch yet. Pick photos or videos on the Select tab to get started.",
                style = MaterialTheme.typography.bodyMedium
            )
        } else {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Batch ${currentBatch.batchId.take(8)} • ${currentBatch.status}", style = MaterialTheme.typography.titleMedium)
                    if (currentBatch.note.isNotBlank()) {
                        Text("Note: ${currentBatch.note}", style = MaterialTheme.typography.bodySmall)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (currentBatch.status == "UPLOADING" || currentBatch.status == "QUEUED") {
                            OutlinedButton(onClick = { viewModel.pauseBatch(currentBatch.batchId) }) {
                                Text("Pause")
                            }
                        }
                        if (currentBatch.status == "PAUSED" || currentBatch.status == "FAILED") {
                            Button(onClick = { viewModel.resumeOrRetryBatch(currentBatch.batchId) }) {
                                Text(if (currentBatch.status == "FAILED") "Retry Failed" else "Resume")
                            }
                        }
                    }
                }
            }

            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(items, key = { it.id }) { item ->
                    val progress = if (item.sizeBytes > 0) {
                        (item.bytesUploaded.toFloat() / item.sizeBytes.toFloat()).coerceIn(0f, 1f)
                    } else 0f

                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(item.originalFilename, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${item.status} • ${FormatUtils.formatBytes(item.bytesUploaded)} / ${FormatUtils.formatBytes(item.sizeBytes)}",
                                style = MaterialTheme.typography.bodySmall
                            )
                            if (item.status == "UPLOADING" || item.status == "PENDING" || item.status == "PAUSED") {
                                LinearProgressIndicator(
                                    progress = { progress },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            item.errorMessage?.let { err ->
                                Text(err, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }
}
