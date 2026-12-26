package com.convertly.app.ui.screens.conversion

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.convertly.app.R
import com.convertly.app.model.FileInfo
import com.convertly.app.ui.components.*
import com.convertly.app.ui.theme.Spacing

/** onConvert is null until a converter is connected. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConvertScreen(files: List<FileInfo>, onChange: () -> Unit, onConvert: ((String, String) -> Unit)? = null) {
    val targets = commonTargets(files)
    val first = files.firstOrNull() ?: return
    val merging = files.size > 1 && files.all { it.format == "PDF" }
    var target by rememberSaveable { mutableStateOf(targets.firstOrNull().orEmpty()) }
    var name by rememberSaveable { mutableStateOf(first.name.substringBeforeLast('.').let { if (merging) "${it.take(90)}_merged" else it }) }
    var picking by remember { mutableStateOf(false) }
    val validName = name.isNotBlank() && name.length <= 100 && name.none { it in "/\\:*?\"<>|" }

    Scaffold(
        topBar = { TopAppBar({ Text(stringResource(R.string.convert_file)) }) },
        bottomBar = {
            Column(Modifier.navigationBarsPadding().imePadding().padding(Spacing.screen)) {
                if (onConvert == null) Text(stringResource(R.string.no_converter))
                PrimaryButton(stringResource(R.string.convert_now), { onConvert?.invoke(target, name) },
                    Modifier.fillMaxWidth(), onConvert != null && validName && target in targets)
            }
        }
    ) { padding ->
        Column(Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = Spacing.screen),
            verticalArrangement = Arrangement.spacedBy(Spacing.l)) {
            FileRow(first) { TextButton(onChange) { Text(stringResource(R.string.change_file)) } }
            SecondaryButton("${first.format}  →  $target", { picking = true }, Modifier.fillMaxWidth())
            OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), singleLine = true, isError = !validName,
                label = { Text(stringResource(R.string.output_name)) },
                suffix = { Text(".${target.lowercase()}") })
            if (merging) Text(stringResource(R.string.merge_note, files.size))
            if (target == "JPG") Text(stringResource(R.string.pdf_jpg_note))
        }
    }
    if (picking) ModalBottomSheet({ picking = false }) {
        targets.forEach { format ->
            ListItem({ Text(format) }, leadingContent = {
                RadioButton(format == target, { target = format; picking = false })
            })
        }
    }
}
