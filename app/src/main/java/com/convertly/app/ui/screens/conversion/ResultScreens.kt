package com.convertly.app.ui.screens.conversion

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.semantics.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.convertly.app.R
import com.convertly.app.converter.ConversionState
import com.convertly.app.ui.components.*
import com.convertly.app.ui.theme.LocalStatusColors
import com.convertly.app.ui.theme.Spacing

@Composable
private fun Centered(content: @Composable ColumnScope.() -> Unit) = Column(
    Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(Spacing.screen),
    Arrangement.spacedBy(Spacing.l, Alignment.CenterVertically), Alignment.CenterHorizontally, content
)

@Composable
fun ProgressScreen(state: ConversionState.Running, fileName: String, onCancel: () -> Unit) = Centered {
    val fraction = state.fraction
    if (fraction == null) CircularProgressIndicator()
    else {
        CircularProgressIndicator({ fraction })
        Text("${(fraction * 100).toInt()}%", style = MaterialTheme.typography.displaySmall)
    }
    Text(stringResource(R.string.converting), style = MaterialTheme.typography.titleLarge)
    Text(fileName)
    if (state.total > 1) Text(stringResource(R.string.file_of, state.done + 1, state.total))
    SecondaryButton(stringResource(R.string.cancel), onCancel)
}

/** saved must be true only after the system save picker write succeeded. */
@Composable
fun SuccessScreen(fileName: String, saved: Boolean, onSave: () -> Unit, onOpen: () -> Unit,
                  onShare: () -> Unit, onAnother: () -> Unit, detail: String = "") = Centered {
    Text("✓", Modifier.clearAndSetSemantics {}, style = MaterialTheme.typography.displaySmall, color = LocalStatusColors.current.success)
    Text(stringResource(R.string.success), Modifier.semantics { liveRegion = LiveRegionMode.Polite }, style = MaterialTheme.typography.headlineSmall)
    Text(fileName)
    if (detail.isNotEmpty()) Text(detail)
    Text(stringResource(if (saved) R.string.saved else R.string.not_saved))
    if (!saved) PrimaryButton(stringResource(R.string.save_file), onSave, Modifier.fillMaxWidth())
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
        SecondaryButton(stringResource(R.string.open), onOpen)
        SecondaryButton(stringResource(R.string.share), onShare)
    }
    TextButton(onAnother) { Text(stringResource(R.string.another)) }
}
