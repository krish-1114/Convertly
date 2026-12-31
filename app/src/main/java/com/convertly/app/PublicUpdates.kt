package com.convertly.app

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.*
import org.json.JSONObject

internal data class PublicVersion(val name: String, val code: Int) {
    val link get() = "https://github.com/krish-1114/Convertly/releases/download/v$name-$code/Convertly.apk"
}

internal fun parseRelease(tag: String): PublicVersion? {
    val match = Regex("""v([0-9]+[.][0-9]+[.][0-9]+)-([1-9][0-9]*)""").matchEntire(tag)
        ?: return null
    return PublicVersion(match.groupValues[1], match.groupValues[2].toIntOrNull() ?: return null)
}

private fun latestPublicVersion(): PublicVersion {
    val url = URL("https://api.github.com/repos/krish-1114/Convertly/releases/latest")
    val conn = url.openConnection() as HttpURLConnection
    try {
        conn.connectTimeout = 8000
        conn.readTimeout = 8000
        conn.instanceFollowRedirects = false
        conn.useCaches = false
        conn.setRequestProperty("User-Agent", "Convertly-Android")
        check(conn.responseCode == 200)
        val json = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
        check(!json.getBoolean("draft") && !json.getBoolean("prerelease"))
        val version = checkNotNull(parseRelease(json.getString("tag_name")))
        val assets = json.getJSONArray("assets")
        check((0 until assets.length()).any {
            val asset = assets.getJSONObject(it)
            asset.optString("browser_download_url") == version.link &&
                asset.optString("state") == "uploaded" && asset.optLong("size") > 0
        })
        return version
    } finally {
        conn.disconnect()
    }
}

@Composable
internal fun PublicUpdates(manual: Boolean = false) {
    val context = LocalContext.current
    var requested by remember { mutableStateOf(!manual) }
    var update by remember { mutableStateOf<PublicVersion?>(null) }
    fun message(id: Int) = Toast.makeText(context, id, Toast.LENGTH_LONG).show()
    LaunchedEffect(requested) {
        if (!requested) return@LaunchedEffect
        try {
            val version = withContext(Dispatchers.IO) { latestPublicVersion() }
            if (version.code > BuildConfig.VERSION_CODE) update = version
            else if (manual) message(R.string.public_latest)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            if (manual) message(R.string.public_error)
        } finally {
            requested = false
        }
    }
    if (manual) {
        ListItem(
            headlineContent = { Text(stringResource(R.string.public_check)) },
            supportingContent = { Text(stringResource(R.string.public_current, BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE)) },
            modifier = Modifier.clickable(enabled = !requested) { requested = true },
            trailingContent = { if (requested) CircularProgressIndicator() }
        )
    }
    update?.let { version ->
        AlertDialog(
            onDismissRequest = { update = null },
            title = { Text(stringResource(R.string.public_update_title, version.name)) },
            text = { Text(stringResource(R.string.public_update_body, BuildConfig.VERSION_NAME)) },
            dismissButton = {
                TextButton(onClick = { update = null }) { Text(stringResource(R.string.public_later)) }
            },
            confirmButton = {
                TextButton(onClick = {
                    update = null
                    try {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(version.link)))
                    } catch (_: Exception) {
                        message(R.string.public_browser_error)
                    }
                }) { Text(stringResource(R.string.public_update_action)) }
            }
        )
    }
}
