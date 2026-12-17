package com.sanjiv.mediabridge.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.sanjiv.mediabridge.ui.state.MediaBridgeViewModel
import com.sanjiv.mediabridge.ui.theme.SuccessGreen

@Composable
fun HomeScreen(
    viewModel: MediaBridgeViewModel,
    onSignInClick: () -> Unit,
    onPickMediaClick: () -> Unit
) {
    val isSignedIn by viewModel.isSignedIn.collectAsState()
    val isAnalyzing by viewModel.isAnalyzingSelection.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Sanjiv Media Bridge",
            style = MaterialTheme.typography.headlineSmall
        )
        Text(
            text = "Pick only the photos and videos you want to share with your private Google Drive folder.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f)
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = if (isSignedIn) Icons.Default.CheckCircle else Icons.Default.CloudQueue,
                    contentDescription = null,
                    tint = if (isSignedIn) SuccessGreen else MaterialTheme.colorScheme.primary
                )
                Text(
                    text = if (isSignedIn) "Google Drive connected" else "Connect Google Drive",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = if (isSignedIn) {
                        "Files upload to 'Sanjiv Instagram Media Inbox' using the narrowest drive.file permission."
                    } else {
                        "This app only asks for drive.file access. It cannot read your other Drive files."
                    },
                    style = MaterialTheme.typography.bodyMedium
                )
                if (!isSignedIn) {
                    OutlinedButton(onClick = onSignInClick, modifier = Modifier.fillMaxWidth()) {
                        Text("Sign in with Google")
                    }
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f))
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Default.AddPhotoAlternate,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Select up to 20 photos or videos",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "Uses Android's built-in Photo Picker. No gallery permission is requested, and nothing is scanned automatically.",
                    style = MaterialTheme.typography.bodySmall
                )
                Spacer(modifier = Modifier.height(4.dp))
                if (isAnalyzing) {
                    CircularProgressIndicator()
                    Text("Checking selected files and SHA-256 hashes…", style = MaterialTheme.typography.bodySmall)
                } else {
                    Button(
                        onClick = onPickMediaClick,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Choose Photos & Videos")
                    }
                }
            }
        }
    }
}
