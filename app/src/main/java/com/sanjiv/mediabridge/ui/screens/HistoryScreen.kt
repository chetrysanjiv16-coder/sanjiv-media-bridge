package com.sanjiv.mediabridge.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.sanjiv.mediabridge.ui.state.MediaBridgeViewModel

@Composable
fun HistoryScreen(viewModel: MediaBridgeViewModel) {
    val batches by viewModel.batches.collectAsState()
    var showConfirmDelete by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("History", style = MaterialTheme.typography.headlineSmall)
            if (batches.isNotEmpty()) {
                OutlinedButton(onClick = { showConfirmDelete = true }) {
                    Text("Delete History")
                }
            }
        }

        if (batches.isEmpty()) {
            Text(
                "No upload history yet. Once you upload a batch, it will appear here.",
                style = MaterialTheme.typography.bodyMedium
            )
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(batches, key = { it.batchId }) { batch ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text("Batch ${batch.batchId.take(8)} • ${batch.status}", style = MaterialTheme.typography.titleMedium)
                            Text("Dubai time: ${batch.createdAtDubai}", style = MaterialTheme.typography.bodySmall)
                            Text("Files uploaded: ${batch.uploadedFiles} of ${batch.totalFiles}", style = MaterialTheme.typography.bodySmall)
                            if (batch.note.isNotBlank()) {
                                Text("Note: ${batch.note}", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showConfirmDelete) {
        AlertDialog(
            onDismissRequest = { showConfirmDelete = false },
            title = { Text("Delete upload history?") },
            text = {
                Text("This clears the list on your phone only. Files already saved in your Google Drive stay safe until you delete them from Drive.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteUploadHistory()
                        showConfirmDelete = false
                    }
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmDelete = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
