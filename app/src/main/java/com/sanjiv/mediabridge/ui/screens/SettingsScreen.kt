package com.sanjiv.mediabridge.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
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

@Composable
fun SettingsScreen(
    viewModel: MediaBridgeViewModel,
    onSignInClick: () -> Unit
) {
    val settings by viewModel.settings.collectAsState()
    val isSignedIn by viewModel.isSignedIn.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Settings", style = MaterialTheme.typography.headlineSmall)

        Card(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Wi-Fi only uploads", style = MaterialTheme.typography.titleMedium)
                    Text("Default ON. Saves your mobile data.", style = MaterialTheme.typography.bodySmall)
                }
                Switch(
                    checked = settings.wifiOnly,
                    onCheckedChange = viewModel::setWifiOnly
                )
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Include location metadata", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Default OFF. When OFF, GPS EXIF is stripped from photos before upload.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Switch(
                    checked = settings.includeLocationMetadata,
                    onCheckedChange = viewModel::setIncludeLocation
                )
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Google Account", style = MaterialTheme.typography.titleMedium)
                Text(
                    if (isSignedIn) "Connected with drive.file permission." else "Not signed in.",
                    style = MaterialTheme.typography.bodySmall
                )
                if (isSignedIn) {
                    OutlinedButton(onClick = viewModel::signOut, modifier = Modifier.fillMaxWidth()) {
                        Text("Sign Out")
                    }
                } else {
                    Button(onClick = onSignInClick, modifier = Modifier.fillMaxWidth()) {
                        Text("Sign In with Google")
                    }
                }
            }
        }
    }
}
