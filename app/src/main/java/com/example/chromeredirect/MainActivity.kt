package com.example.chromeredirect

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.chromeredirect.ui.RedirectScreen
import com.example.chromeredirect.ui.RedirectViewModel
import com.example.chromeredirect.ui.theme.ChromeRedirectTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            ChromeRedirectTheme {
                val viewModel: RedirectViewModel = viewModel()
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()

                LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
                    viewModel.refreshAccessibilityStatus()
                }

                RedirectScreen(
                    state = uiState,
                    onToggleRedirectEnabled = viewModel::onToggleRedirectEnabled,
                    onOpenAccessibilitySettings = {
                        startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                    },
                    onSourceInputChange = viewModel::onSourceInputChange,
                    onDestinationInputChange = viewModel::onDestinationInputChange,
                    onAddRule = viewModel::onAddRule,
                    onRequestDeleteRule = viewModel::onRequestDeleteRule,
                    onConfirmDeleteRule = viewModel::onConfirmDeleteRule,
                    onDismissDeleteRule = viewModel::onDismissDeleteRule
                )
            }
        }
    }
}
