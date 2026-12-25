package com.convertly.app.ui.screens.conversion

import android.text.format.Formatter
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.convertly.app.R
import com.convertly.app.model.FileInfo
import com.convertly.app.ui.components.*
import com.convertly.app.ui.theme.FileCategory
import com.convertly.app.ui.theme.Spacing

fun commonTargets(files: List<FileInfo>): List<String> =
    files.map { it.targets }.reduceOrNull { a, b -> a.filter { it in b } }.orEmpty()

@Composable
fun FileRow(file: FileInfo, actions: @Composable RowScope.() -> Unit) {
    val size = if (file.bytes < 0) stringResource(R.string.unknown_size)
        else Formatter.formatShortFileSize(LocalContext.current, file.bytes)
    OutlinedCard(Modifier.fillMaxWidth()) {
        ListItem(
            headlineContent = { Text(file.name) },
            supportingContent = { Text("${file.format} · $size") },
            leadingContent = { FileFormatIcon(file.format, if (file.format == "PDF") FileCategory.Pdf else FileCategory.Image) }
        )
        Row(Modifier.padding(horizontal = Spacing.s), content = actions)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SelectionScreen(
    files: List<FileInfo>, onAdd: () -> Unit, onRemove: (Int) -> Unit,
    onMove: (Int, Int) -> Unit, onContinue: () -> Unit
) {
    val error = when {
        files.isEmpty() -> R.string.no_files
        files.any { it.bytes == 0L } -> R.string.empty_file
        files.any { it.targets.isEmpty() } -> R.string.unsupported
        commonTargets(files).isEmpty() -> R.string.incompatible
        files.size > 1 && files.any { it.format == "PDF" } -> R.string.one_pdf
        else -> null
    }
    Scaffold(
        topBar = { TopAppBar({ Text(stringResource(R.string.selected_count, files.size)) }) },
        bottomBar = {
            Column(Modifier.navigationBarsPadding().padding(Spacing.screen)) {
                error?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.error) }
                PrimaryButton(stringResource(R.string.continue_label), onContinue, Modifier.fillMaxWidth(), error == null)
            }
        }
    ) { padding ->
        LazyColumn(Modifier.padding(padding).padding(horizontal = Spacing.screen),
            verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
            itemsIndexed(files) { i, file ->
                FileRow(file) {
                    if (files.size > 1) {
                        TextButton({ onMove(i, i - 1) }, enabled = i > 0) { Text(stringResource(R.string.move_up)) }
                        TextButton({ onMove(i, i + 1) }, enabled = i < files.lastIndex) { Text(stringResource(R.string.move_down)) }
                    }
                    TextButton({ onRemove(i) }) { Text(stringResource(R.string.remove)) }
                }
            }
            item { SecondaryButton(stringResource(R.string.add_more), onAdd, Modifier.fillMaxWidth()) }
        }
    }
}
