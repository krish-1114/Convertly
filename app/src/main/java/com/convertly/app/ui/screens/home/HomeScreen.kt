package com.convertly.app.ui.screens.home

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.convertly.app.R
import com.convertly.app.model.*
import com.convertly.app.ui.components.*
import com.convertly.app.ui.theme.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    tools: List<Tool>,
    onViewTools: () -> Unit = {},
    onViewHistory: () -> Unit = {},
    onSettings: () -> Unit = {},
    onSelectFile: (toolId: String?) -> Unit = {},
    recent: List<com.convertly.app.data.HistoryEntry> = emptyList(),
    onOpenRecent: (com.convertly.app.data.HistoryEntry) -> Unit = {}
) {
    var query by rememberSaveable { mutableStateOf("") }
    val context = LocalContext.current
    val resources = androidx.compose.ui.platform.LocalResources.current
    val results = searchTools(query, tools) { resources.getString(it.name) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val notReady = stringResource(R.string.not_ready)
    // File picking and tool screens are connected in later phases.
    val onUnavailable: () -> Unit = {
        scope.launch { snackbar.currentSnackbarData?.dismiss(); snackbar.showSnackbar(notReady) }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(actions = {
                IconButton(onSettings) {
                    Icon(painterResource(R.drawable.ic_settings), stringResource(R.string.nav_settings))
                }
            }, title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(shape = MaterialTheme.shapes.small, color = Purple) {
                        Icon(painterResource(R.drawable.ic_logo), null, Modifier.size(32.dp), Color.Unspecified)
                    }
                    Spacer(Modifier.width(Spacing.s))
                    Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleLarge)
                }
            })
        }
    ) { padding ->
        BoxWithConstraints(Modifier.padding(padding).fillMaxSize()) {
            val fontScale = LocalDensity.current.fontScale
            val columns = ((maxWidth - Spacing.screen * 2) / (100.dp * fontScale)).toInt().coerceIn(1, 6)
            LazyColumn(
                contentPadding = PaddingValues(horizontal = Spacing.screen, vertical = Spacing.s),
                verticalArrangement = Arrangement.spacedBy(Spacing.m)
            ) {
                item { SearchBar(query, { query = it }) }
                if (query.isNotBlank()) {
                    if (results.isEmpty()) item {
                        EmptyState(stringResource(R.string.no_results), stringResource(R.string.no_results_hint))
                    }
                    items(results, key = { it.id }) { tool ->
                        Card({ if (tool.available) onSelectFile(tool.id) else onUnavailable() }, Modifier.fillMaxWidth()) {
                            Row(Modifier.padding(Spacing.m), verticalAlignment = Alignment.CenterVertically) {
                                FileFormatIcon(tool.format, tool.category)
                                Spacer(Modifier.width(Spacing.m))
                                Text(stringResource(tool.name), style = MaterialTheme.typography.titleMedium)
                            }
                        }
                    }
                } else {
                    item { HeroCard { onSelectFile(null) } }
                    item { SectionHeader(stringResource(R.string.quick_tools), stringResource(R.string.view_all), onViewTools) }
                    if (tools.isEmpty()) item { Text(stringResource(R.string.no_tools)) }
                    items(tools.take(6).chunked(columns)) { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
                            row.forEach { ToolCard(stringResource(it.name), it.format, it.category, { if (it.available) onSelectFile(it.id) else onUnavailable() }, Modifier.weight(1f)) }
                            repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                    val groups = tools.groupBy { it.group }
                    if (groups.isNotEmpty()) item { SectionHeader(stringResource(R.string.categories)) }
                    items(groups.entries.toList(), key = { it.key.name }) { (group, list) ->
                        OutlinedCard(onUnavailable, Modifier.fillMaxWidth()) {
                            ListItem(
                                headlineContent = { Text(stringResource(group.title)) },
                                supportingContent = { Text(pluralStringResource(R.plurals.tool_count, list.size, list.size)) },
                                leadingContent = { FileFormatIcon(group.label, group.category) }
                            )
                        }
                    }
                    item { SectionHeader(stringResource(R.string.recent), stringResource(R.string.view_all), onViewHistory) }
                    if (recent.isEmpty()) item { EmptyState(stringResource(R.string.recent_empty), stringResource(R.string.recent_empty_hint)) }
                    items(recent.take(3), key = { it.id }) { e ->
                        OutlinedCard({ onOpenRecent(e) }, Modifier.fillMaxWidth()) {
                            ListItem({ Text(e.name) }, supportingContent = { Text("${e.from} → ${e.to}") })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroCard(onSelect: () -> Unit) {
    Surface(Modifier.fillMaxWidth(), MaterialTheme.shapes.large, MaterialTheme.colorScheme.primaryContainer) {
        Column(Modifier.padding(Spacing.screen), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
            Text(stringResource(R.string.hero_title), style = MaterialTheme.typography.headlineSmall)
            Text(stringResource(R.string.hero_text))
            PrimaryButton(stringResource(R.string.select_file), onSelect, Modifier.fillMaxWidth())
            // True for every available tool: the app has no internet permission.
            Text(stringResource(R.string.on_device), style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Preview
@Composable
private fun LightPreview() = ConvertlyTheme(dark = false) { HomeScreen(ToolRegistry.all) }

@Preview(widthDp = 320, fontScale = 1.5f)
@Composable
private fun DarkLargeFontPreview() = ConvertlyTheme(dark = true) { HomeScreen(ToolRegistry.all) }
