package com.convertly.app
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.result.contract.ActivityResultContracts
import android.graphics.Color
import android.os.Bundle
import android.os.SystemClock
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.*
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.convertly.app.data.*
import com.convertly.app.model.ToolRegistry
import com.convertly.app.navigation.AppNavigation
import com.convertly.app.ui.theme.ConvertlyTheme
import com.google.firebase.appdistribution.FirebaseAppDistribution
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private var lastUpdateCheck: Long? = null

    private val notificationPermissionLauncher =
    registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        checkForUpdates()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val repository = SettingsRepository(applicationContext)

        setContent {
            val settings by repository.settings
                .collectAsStateWithLifecycle(Settings())

            val scope = rememberCoroutineScope()

            val dark = when (settings.theme) {
                ThemeMode.System -> isSystemInDarkTheme()
                ThemeMode.Light -> false
                ThemeMode.Dark -> true
            }

            LaunchedEffect(dark) {
                val bars = SystemBarStyle.auto(
                    Color.TRANSPARENT,
                    Color.TRANSPARENT
                ) { dark }

                enableEdgeToEdge(bars, bars)
            }

            ConvertlyTheme(dark) {
                if (!BuildConfig.DEBUG) PublicUpdates()
                AppNavigation(
                    ToolRegistry.visible(
                        includeUnavailable = BuildConfig.DEBUG
                    ),
                    settings,
                    onTheme = {
                        scope.launch {
                            repository.setTheme(it)
                        }
                    },
                    onSaveHistory = {
                        scope.launch {
                            repository.setSaveHistory(it)
                        }
                    }
                )
            }
        }
    }

   override fun onResume() {
    super.onResume()

    if (!BuildConfig.DEBUG) return

    val prefs = getSharedPreferences(
        "update_preferences",
        MODE_PRIVATE
    )

    if (
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        checkSelfPermission(
            Manifest.permission.POST_NOTIFICATIONS
        ) != PackageManager.PERMISSION_GRANTED &&
        !prefs.getBoolean("notification_requested", false)
    ) {
        prefs.edit()
            .putBoolean("notification_requested", true)
            .apply()

        notificationPermissionLauncher.launch(
            Manifest.permission.POST_NOTIFICATIONS
        )
    } else {
        checkForUpdates()
    }
}

    private fun checkForUpdates() {
        val now = SystemClock.elapsedRealtime()

        // Avoid repeated update prompts within 15 minutes.
        val previousCheck = lastUpdateCheck

        if (previousCheck != null &&
            now - previousCheck < 15 * 60 * 1000L
        ) {
            return
        }

        lastUpdateCheck = now

        FirebaseAppDistribution.getInstance()
            .updateIfNewReleaseAvailable()
            .addOnFailureListener { error ->
                Log.w(
                    "ConvertlyUpdate",
                    "Update check failed",
                    error
                )
            }
    }
}