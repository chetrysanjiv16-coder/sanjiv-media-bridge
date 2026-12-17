package com.sanjiv.mediabridge.data.remote

import android.app.Activity
import android.content.Context
import android.content.IntentSender
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.AuthorizationResult
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import kotlinx.coroutines.tasks.await

/**
 * Requests ONLY the narrowest Google Drive scope: drive.file.
 * This means the app can ONLY access files/folders that it creates itself —
 * it cannot browse or read any other files in your Google Drive.
 */
object GoogleAuthHelper {

    const val DRIVE_FILE_SCOPE = "https://www.googleapis.com/auth/drive.file"

    sealed class AuthOutcome {
        data class Authorized(val accessToken: String) : AuthOutcome()
        data class NeedsConsent(val intentSender: IntentSender) : AuthOutcome()
        data class Error(val message: String) : AuthOutcome()
    }

    suspend fun authorizeDrive(activity: Activity): AuthOutcome {
        return try {
            val request = AuthorizationRequest.builder()
                .setRequestedScopes(listOf(Scope(DRIVE_FILE_SCOPE)))
                .build()
            val result: AuthorizationResult = Identity.getAuthorizationClient(activity)
                .authorize(request)
                .await()
            if (result.hasResolution()) {
                val pendingIntent = result.pendingIntent
                    ?: return AuthOutcome.Error("Authorization requires user consent, but no prompt was returned.")
                AuthOutcome.NeedsConsent(pendingIntent.intentSender)
            } else {
                val token = result.accessToken
                if (token.isNullOrBlank()) {
                    AuthOutcome.Error("Google did not return an access token.")
                } else {
                    AuthOutcome.Authorized(token)
                }
            }
        } catch (e: Exception) {
            AuthOutcome.Error(e.localizedMessage ?: "Google Sign-In failed.")
        }
    }

    fun getTokenFromConsentIntent(context: Context, intent: android.content.Intent?): String? {
        if (intent == null) return null
        return runCatching {
            val result = Identity.getAuthorizationClient(context)
                .getAuthorizationResultFromIntent(intent)
            result.accessToken
        }.getOrNull()
    }
}
