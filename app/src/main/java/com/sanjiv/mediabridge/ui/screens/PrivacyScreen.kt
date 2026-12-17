package com.sanjiv.mediabridge.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun PrivacyScreen() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Your Privacy", style = MaterialTheme.typography.headlineSmall)

        PrivacyCard(
            title = "Only the files you pick are uploaded",
            body = "Sanjiv Media Bridge uses Android's built-in Photo Picker. It never asks for permission to view your whole gallery."
        )
        PrivacyCard(
            title = "Nothing is scanned automatically",
            body = "The app never runs silent background scans. It only sees a photo or video after you tap it in the picker."
        )
        PrivacyCard(
            title = "GPS location is stripped by default",
            body = "Before uploading a photo, GPS location tags are removed while keeping orientation and capture date. You can change this in Settings anytime. Note: video container location tags are not modified by Android's EXIF tool."
        )
        PrivacyCard(
            title = "You stay in control of Google Drive",
            body = "The app only uses the narrowest drive.file permission, so it can only see the files it creates inside 'Sanjiv Instagram Media Inbox'. You can delete any file from Drive anytime to remove access."
        )
        PrivacyCard(
            title = "No ads, no analytics, no trackers",
            body = "Your Google sign-in token is encrypted inside Android Keystore on your phone. No secrets are hard-coded, and nothing is sent to third-party servers."
        )
    }
}

@Composable
private fun PrivacyCard(title: String, body: String) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(body, style = MaterialTheme.typography.bodyMedium)
        }
    }
}
