package com.sanjiv.mediabridge.ui.navigation

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.sanjiv.mediabridge.data.remote.GoogleAuthHelper
import com.sanjiv.mediabridge.ui.screens.HistoryScreen
import com.sanjiv.mediabridge.ui.screens.HomeScreen
import com.sanjiv.mediabridge.ui.screens.PrivacyScreen
import com.sanjiv.mediabridge.ui.screens.ReviewScreen
import com.sanjiv.mediabridge.ui.screens.SettingsScreen
import com.sanjiv.mediabridge.ui.screens.UploadScreen
import com.sanjiv.mediabridge.ui.state.MediaBridgeViewModel
import kotlinx.coroutines.launch

sealed class Route(val path: String, val label: String) {
    data object Home : Route("home", "Select")
    data object Review : Route("review", "Review")
    data object Upload : Route("upload", "Uploads")
    data object History : Route("history", "History")
    data object Settings : Route("settings", "Settings")
    data object Privacy : Route("privacy", "Privacy")
}

@Composable
fun AppNav(viewModel: MediaBridgeViewModel) {
    val navController = rememberNavController()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val statusMsg by viewModel.statusMessage.collectAsState()
    LaunchedEffect(statusMsg) {
        statusMsg?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearStatusMessage()
        }
    }

    val consentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val token = GoogleAuthHelper.getTokenFromConsentIntent(context, result.data)
            if (!token.isNullOrBlank()) {
                viewModel.onAccessTokenReceived(token)
            } else {
                viewModel.showMessage("Google sign-in cancelled or no token returned.")
            }
        } else {
            viewModel.showMessage("Google Drive permission was not granted.")
        }
    }

    val pickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 20)
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.onMediaPicked(uris) {
                navController.navigate(Route.Review.path) { launchSingleTop = true }
            }
        }
    }

    val triggerSignIn: () -> Unit = {
        val activity = context as? Activity
        if (activity != null) {
            scope.launch {
                when (val outcome = GoogleAuthHelper.authorizeDrive(activity)) {
                    is GoogleAuthHelper.AuthOutcome.Authorized -> viewModel.onAccessTokenReceived(outcome.accessToken)
                    is GoogleAuthHelper.AuthOutcome.NeedsConsent -> {
                        consentLauncher.launch(IntentSenderRequest.Builder(outcome.intentSender).build())
                    }
                    is GoogleAuthHelper.AuthOutcome.Error -> viewModel.showMessage(outcome.message)
                }
            }
        }
    }

    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route

    val bottomTabs = listOf(
        Route.Home to Icons.Default.Home,
        Route.Upload to Icons.Default.CloudUpload,
        Route.History to Icons.Default.History,
        Route.Privacy to Icons.Default.Lock,
        Route.Settings to Icons.Default.Settings
    )

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (currentRoute != Route.Review.path) {
                NavigationBar {
                    bottomTabs.forEach { (route, icon) ->
                        NavigationBarItem(
                            selected = currentRoute == route.path,
                            onClick = {
                                navController.navigate(route.path) {
                                    popUpTo(Route.Home.path) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(icon, contentDescription = route.label) },
                            label = { Text(route.label) }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Route.Home.path,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Route.Home.path) {
                HomeScreen(
                    viewModel = viewModel,
                    onSignInClick = triggerSignIn,
                    onPickMediaClick = {
                        pickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                        )
                    }
                )
            }
            composable(Route.Review.path) {
                ReviewScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    onStartUpload = {
                        viewModel.startUploadBatch {
                            navController.navigate(Route.Upload.path) {
                                popUpTo(Route.Home.path) { inclusive = false }
                                launchSingleTop = true
                            }
                        }
                    }
                )
            }
            composable(Route.Upload.path) {
                UploadScreen(viewModel = viewModel)
            }
            composable(Route.History.path) {
                HistoryScreen(viewModel = viewModel)
            }
            composable(Route.Privacy.path) {
                PrivacyScreen()
            }
            composable(Route.Settings.path) {
                SettingsScreen(
                    viewModel = viewModel,
                    onSignInClick = triggerSignIn
                )
            }
        }
    }
}
