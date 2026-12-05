package com.dopaminebridge.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.dopaminebridge.app.navigation.AppNavigation
import com.dopaminebridge.app.ui.theme.DopamineBridgeTheme
import com.dopaminebridge.app.ui.theme.ThemeId
import com.dopaminebridge.app.viewmodel.DopamineViewModel

class MainActivity : ComponentActivity() {

    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        setContent {
            val viewModel: DopamineViewModel = viewModel()
            val uiState by viewModel.uiState.collectAsState()
            val activeTheme = ThemeId.values().find { it.name == uiState.progress.activeTheme } ?: ThemeId.DEFAULT_CYAN

            DopamineBridgeTheme(activeTheme = activeTheme) {
                AppNavigation(viewModel = viewModel)
            }
        }
    }
}
