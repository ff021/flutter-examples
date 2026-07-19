package com.langcoach.call

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.langcoach.call.data.SettingsRepository
import com.langcoach.call.ui.LlmTestScreen
import com.langcoach.call.ui.LlmTestViewModel
import com.langcoach.call.ui.theme.CallCoachTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val settingsRepo = SettingsRepository(applicationContext)

        setContent {
            CallCoachTheme {
                val vm: LlmTestViewModel = viewModel(
                    factory = LlmTestViewModel.Factory(settingsRepo)
                )
                LlmTestScreen(viewModel = vm)
            }
        }
    }
}
