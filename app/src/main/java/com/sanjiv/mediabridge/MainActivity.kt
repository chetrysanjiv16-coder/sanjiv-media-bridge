package com.sanjiv.mediabridge

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sanjiv.mediabridge.ui.navigation.AppNav
import com.sanjiv.mediabridge.ui.state.MediaBridgeViewModel
import com.sanjiv.mediabridge.ui.theme.SanjivMediaBridgeTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SanjivMediaBridgeTheme {
                val vm: MediaBridgeViewModel = viewModel()
                AppNav(viewModel = vm)
            }
        }
    }
}
