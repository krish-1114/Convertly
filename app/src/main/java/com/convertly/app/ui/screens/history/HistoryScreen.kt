package com.convertly.app.ui.screens.history

import android.text.format.DateUtils
import android.text.format.Formatter
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.convertly.app.R
import com.convertly.app.data.HistoryEntry
import com.convertly.app.ui.components.*
import com.convertly.app.ui.theme.FileCategory
import com.convertly.app.ui.theme.Spacing
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

private fun dayGroup(time: Long, today: LocalDate = LocalDate.now()): Int {
    val day = Instant.ofEpochMilli(time).atZone(ZoneId.systemDefault()).toLocalDate()
    return when {
        day >= today -> R.string.today
        day == today.minusDays(1) -> R.string.yesterday
        day > today.minusDays(7) -> R.string.this_week
        else -> R.string.older
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    entries: List<HistoryEntry>, onOpen: (HistoryEntry, Boolean) -> Unit,
    onRemove: (HistoryEntry) -> Unit, onClear: () -> Unit
) {
    var confirm by remember { mutableStateOf(false) }
    if (confirm) AlertDialog(
        onDismissRequest = { confirm = false },
        title = { Text(stringResource(R.string.clear_history)) },
        text = { Text(stringResource(R.string.clear_history_hint)) },
        confirmButton = { TextButton({ confirm = false; onClear() }) { Text(stringResource(R.string.clear_history)) } },
        dismissButton = { TextButton({ confirm = false }) { Text(stringResource(R.string.cancel)) } }
    )
    var query by rememberSaveable { mutableStateOf("") }
    var format by rememberSaveable { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    val shown = entries.filter { it.name.contains(query, ignoreCase = true) && (format == null || it.to == format) }
        .sortedByDescending { it.time }

    Scaffold(topBar = { TopAppBar({ Text(stringResource(R.string.nav_history)) }, actions = {
        if (entries.isNotEmpty()) TextButton({ confirm = true }) { Text(stringResource(R.string.clear_history)) }
    }) }) { padding ->
        if (entries.isEmpty()) {
            EmptyState(stringResource(R.string.recent_empty), stringResource(R.string.recent_empty_hint), Modifier.padding(padding))
        } else LazyColumn(Modifier.padding(padding), contentPadding = PaddingValues(horizontal = Spacing.screen)) {
            item {
                OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), singleLine = true,
                    label = { Text(stringResource(R.string.search_history)) })
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                    entries.map { it.to }.distinct().forEach {
                        FilterChip(format == it, { format = if (format == it) null else it }, { Text(it) })
                    }
                }
            }
            shown.groupBy { dayGroup(it.time) }.forEach { (title, list) ->
                item { SectionHeader(stringResource(title)) }
                items(list, key = { it.id }) { e ->
                    ListItem(
                        headlineContent = { Text(e.name) },
                        supportingContent = {
                            Text("${e.from} → ${e.to} · ${Formatter.formatShortFileSize(context, e.bytes)} · " +
                                DateUtils.formatDateTime(context, e.time, DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_SHOW_TIME))
                        },
                        leadingContent = { FileFormatIcon(e.to, FileCategory.Pdf) }
                    )
                    Row {
                        TextButton({ onOpen(e, false) }) { Text(stringResource(R.string.open)) }
                        TextButton({ onOpen(e, true) }) { Text(stringResource(R.string.share)) }
                        TextButton({ onRemove(e) }) { Text(stringResource(R.string.remove)) }
                    }
                }
            }
        }
    }
}
