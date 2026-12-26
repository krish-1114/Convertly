package com.convertly.app.ui.screens.tools

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.convertly.app.R
import com.convertly.app.model.*
import com.convertly.app.ui.components.*
import com.convertly.app.ui.theme.Spacing
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ToolsScreen(tools: List<Tool>, onSelectFile: (toolId: String?) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    var group by rememberSaveable { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    val resources = androidx.compose.ui.platform.LocalResources.current
    val found = if (query.isBlank()) tools else searchTools(query, tools) { resources.getString(it.name) }
    val shown = found.filter { group == null || it.group.name == group }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val notReady = stringResource(R.string.not_ready)

    Scaffold(
        topBar = { TopAppBar({ Text(stringResource(R.string.all_tools)) }) },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { padding ->
        Column(Modifier.padding(padding).padding(horizontal = Spacing.screen)) {
            SearchBar(query, { query = it })
            LazyRow(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                item { FilterChip(group == null, { group = null }, { Text(stringResource(R.string.all)) }) }
                val groups = tools.map { it.group }.distinct()
                items(groups.size) { i ->
                    val g = groups[i]
                    FilterChip(group == g.name, { group = g.name }, { Text(stringResource(g.title)) })
                }
            }
            if (shown.isEmpty()) {
                EmptyState(stringResource(R.string.no_results), stringResource(R.string.no_results_hint))
            } else {
                LazyVerticalGrid(
                    GridCells.Adaptive(100.dp * LocalDensity.current.fontScale),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.m),
                    verticalArrangement = Arrangement.spacedBy(Spacing.m),
                    contentPadding = PaddingValues(vertical = Spacing.s)
                ) {
                    items(shown, key = { it.id }) { tool ->
                        ToolCard(stringResource(tool.name), tool.format, tool.category, {
                            if (tool.available) onSelectFile(tool.id) else scope.launch { snackbar.showSnackbar(notReady) }
                        })
                    }
                }
            }
        }
    }
}
