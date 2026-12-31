package com.convertly.app.ui.screens.settings
import android.widget.Toast
import com.google.firebase.appdistribution.FirebaseAppDistribution
import android.text.format.Formatter
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import com.convertly.app.BuildConfig
import com.convertly.app.R
import com.convertly.app.data.*
import com.convertly.app.ui.components.SectionHeader
import com.convertly.app.ui.theme.Spacing
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(settings: Settings, onTheme: (ThemeMode) -> Unit, onSaveHistory: (Boolean) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isCheckingUpdate by remember { mutableStateOf(false) }
    var cacheBytes by remember { mutableLongStateOf(0L) }
    var info by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    fun measure() = context.cacheDir.walkBottomUp().filter { it.isFile }.sumOf { it.length() }
    LaunchedEffect(Unit) { cacheBytes = withContext(Dispatchers.IO) { measure() } }

    @Composable
    fun link(title: Int, body: Int) = ListItem({ Text(stringResource(title)) }, Modifier.clickable { info = title to body })

    Scaffold(topBar = { TopAppBar({ Text(stringResource(R.string.nav_settings)) }) }) { padding ->
        Column(Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = Spacing.screen)) {
            SectionHeader(stringResource(R.string.appearance))
            listOf(R.string.theme_system, R.string.theme_light, R.string.theme_dark).forEachIndexed { i, label ->
                val mode = ThemeMode.entries[i]
                ListItem(
                    { Text(stringResource(label)) },
                    Modifier.selectable(settings.theme == mode, role = Role.RadioButton) { onTheme(mode) },
                    leadingContent = { RadioButton(settings.theme == mode, null) }
                )
            }
            SectionHeader(stringResource(R.string.privacy))
            ListItem(
                { Text(stringResource(R.string.save_history)) },
                Modifier.toggleable(settings.saveHistory, role = Role.Switch, onValueChange = onSaveHistory),
                trailingContent = { Switch(settings.saveHistory, null) }
            )
            ListItem(
                { Text(stringResource(R.string.clear_temp)) },
                Modifier.clickable {
                    scope.launch {
                        cacheBytes = withContext(Dispatchers.IO) {
                            context.cacheDir.listFiles()?.forEach { it.deleteRecursively() }
                            measure()
                        }
                    }
                },
                supportingContent = { Text(Formatter.formatShortFileSize(context, cacheBytes)) }
            )
            link(R.string.privacy_policy, R.string.privacy_body)
            SectionHeader(stringResource(R.string.about))
            if (!BuildConfig.DEBUG) com.convertly.app.PublicUpdates(manual = true)
            if (BuildConfig.DEBUG) {
    ListItem(
        headlineContent = {
            Text(
                if (isCheckingUpdate)
                    "Checking for updates..."
                else
                    "Check for updates"
            )
        },
        supportingContent = {
            Text("Current version: ${BuildConfig.VERSION_NAME}")
        },
        modifier = Modifier.clickable(
            enabled = !isCheckingUpdate
        ) {
            isCheckingUpdate = true

            FirebaseAppDistribution.getInstance()
                .updateIfNewReleaseAvailable()
                .addOnCompleteListener { task ->
                    isCheckingUpdate = false

                    if (task.isCanceled) {
                        Toast.makeText(
                            context,
                            "Update cancelled",
                            Toast.LENGTH_SHORT
                        ).show()
                    } else if (!task.isSuccessful) {
                        Toast.makeText(
                            context,
                            "Unable to check for updates",
                            Toast.LENGTH_LONG
                        ).show()
                    } else if (task.result == null) {
                        Toast.makeText(
                            context,
                            "You're already on the latest version",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
        },
        trailingContent = {
            if (isCheckingUpdate) {
                CircularProgressIndicator()
            }
        }
    )
}
            link(R.string.licenses, R.string.licenses_body)
            ListItem({ Text(stringResource(R.string.app_name)) }, supportingContent = { Text(BuildConfig.VERSION_NAME) })
        }
    }
    info?.let { (title, body) ->
        AlertDialog(
            onDismissRequest = { info = null },
            confirmButton = { TextButton({ info = null }) { Text(stringResource(android.R.string.ok)) } },
            title = { Text(stringResource(title)) },
            text = { Text(stringResource(body)) }
        )
    }
}
