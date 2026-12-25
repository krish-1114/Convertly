package com.convertly.app

import android.graphics.Color
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.convertly.app.data.*
import kotlinx.coroutines.launch
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.convertly.app.model.ToolRegistry
import com.convertly.app.navigation.AppNavigation
import com.convertly.app.ui.theme.ConvertlyTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val repository = SettingsRepository(applicationContext)
        setContent {
            val settings by repository.settings.collectAsStateWithLifecycle(Settings())
            val scope = rememberCoroutineScope()
            val dark = when (settings.theme) {
                ThemeMode.System -> isSystemInDarkTheme()
                ThemeMode.Light -> false
                ThemeMode.Dark -> true
            }
            // Keep status and navigation bar icons readable with the chosen theme.
            LaunchedEffect(dark) {
                val bars = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark }
                enableEdgeToEdge(bars, bars)
            }
            ConvertlyTheme(dark) {
                AppNavigation(
                    ToolRegistry.visible(includeUnavailable = BuildConfig.DEBUG),
                    settings,
                    onTheme = { scope.launch { repository.setTheme(it) } },
                    onSaveHistory = { scope.launch { repository.setSaveHistory(it) } }
                )
            }
        }
    }
}
