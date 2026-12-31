package com.convertly.app.navigation

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.convertly.app.R
import com.convertly.app.converter.ConversionState
import com.convertly.app.data.HistoryRepository
import com.convertly.app.openOrShare
import com.convertly.app.toast
import com.convertly.app.ui.screens.conversion.*
import kotlinx.coroutines.launch
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext
import com.convertly.app.model.FileInfo
import com.convertly.app.model.readFileInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.material3.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.convertly.app.model.Tool
import com.convertly.app.data.Settings
import com.convertly.app.data.ThemeMode
import com.convertly.app.ui.screens.history.HistoryScreen
import com.convertly.app.ui.screens.settings.SettingsScreen
import com.convertly.app.ui.screens.tools.ToolsScreen
import com.convertly.app.ui.screens.home.HomeScreen

@Composable
fun AppNavigation(
    tools: List<Tool>,
    settings: Settings,
    onTheme: (ThemeMode) -> Unit,
    onSaveHistory: (Boolean) -> Unit
) {
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val current = entry?.destination?.route
    val vm: ConversionViewModel = viewModel()
    val conversion by vm.state.collectAsStateWithLifecycle()
    val savedUri by vm.saved.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val historyRepo = remember { HistoryRepository(context.applicationContext) }
    val history by historyRepo.entries.collectAsStateWithLifecycle(emptyList())
    val scope = rememberCoroutineScope()
    var uris by rememberSaveable { mutableStateOf(listOf<String>()) }
    var toolId by rememberSaveable { mutableStateOf<String?>(null) } // tool the user tapped, if any
    var files by remember { mutableStateOf(listOf<FileInfo>()) }
    LaunchedEffect(uris) {
        files = withContext(Dispatchers.IO) { uris.mapNotNull { readFileInfo(context, Uri.parse(it)) } }
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { picked ->
        if (picked.isNotEmpty()) { // empty means the user cancelled
            uris = (uris + picked.map { it.toString() }).distinct()
            if (nav.currentDestination?.route != "select") nav.navigate("select")
        }
    }
    val singlePdf = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            uris = listOf(uri.toString())
            if (nav.currentDestination?.route != "select") nav.navigate("select")
        }
    }
    fun pick() {
        val images = arrayOf("image/jpeg", "image/png", "image/webp")
        when (toolId) {
            "compress_pdf" -> singlePdf.launch(arrayOf("application/pdf"))
            "jpg_png" -> picker.launch(arrayOf("image/jpeg"))
            "compress_image", "resize_image" -> picker.launch(images)
            else -> picker.launch(images + "application/pdf")
        }
    }

    fun startPicking(tool: String?) {
        if (tool == "remove_bg") {
            nav.navigate("cutout") { launchSingleTop = true }
            return
        }
        toolId = tool
        uris = emptyList()
        pick()
    }

    // One copy of each tab; back from any tab returns to Home.
    fun open(target: TopRoute) = nav.navigate(target.route) {
        popUpTo(nav.graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }

    fun save(target: Uri?) {
        if (target != null) vm.save(target, settings.saveHistory) { toast(context, R.string.save_failed) }
    }
    val pdfSaver = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf"), ::save)
    val jpgSaver = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("image/jpeg"), ::save)
    val pngSaver = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("image/png"), ::save)
    val webpSaver = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("image/webp"), ::save)
    val zipSaver = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip"), ::save)
    fun leave() { vm.cancel(); nav.popBackStack(TopRoute.Home.route, false) }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        bottomBar = {
            if (TopRoute.entries.any { it.route == current }) {
                NavigationBar {
                    TopRoute.entries.forEach { item ->
                        val selected = item.route == current
                        NavigationBarItem(
                            selected = selected,
                            onClick = { open(item) },
                            icon = { Icon(painterResource(if (selected) item.selectedIcon else item.icon), null) },
                            label = { Text(stringResource(item.label)) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer
                            )
                        )
                    }
                }
            }
        }
    ) { padding ->
        NavHost(nav, TopRoute.Home.route, Modifier.padding(padding).consumeWindowInsets(padding)) {
            composable(TopRoute.Home.route) {
                HomeScreen(
                    tools,
                    onViewTools = { open(TopRoute.Tools) },
                    onViewHistory = { open(TopRoute.History) },
                    onSettings = { open(TopRoute.Settings) },
                    onSelectFile = ::startPicking,
                    recent = history,
                    onOpenRecent = { openOrShare(context, Uri.parse(it.uri), false) }
                )
            }
            composable("cutout") {
                CutoutScreen(settings.saveHistory) { nav.popBackStack() }
            }
            composable("select") {
                SelectionScreen(
                    files,
                    onAdd = { pick() }, singleFile = toolId == "compress_pdf",
                    onRemove = { i -> uris = files.filterIndexed { j, _ -> j != i }.map { it.uri.toString() } },
                    onMove = { a, b ->
                        uris = files.map { it.uri.toString() }.toMutableList().also { java.util.Collections.swap(it, a, b) }
                    },
                    onContinue = { nav.navigate("convert") }
                )
            }
            composable("convert") {
                ConvertScreen(files, onChange = { nav.popBackStack() }, toolId = toolId) { target, name, pages, image, level ->
                    vm.start(files, name, target, pages, image, level)
                    nav.navigate("progress") { launchSingleTop = true }
                }
            }
            composable("progress") {
                BackHandler { leave() }
                when (val s = conversion) {
                    is ConversionState.Running -> ProgressScreen(s, vm.outputName) { vm.cancel(); nav.popBackStack() }
                    is ConversionState.Success -> {
                        fun send(share: Boolean) = openOrShare(context,
                            savedUri ?: FileProvider.getUriForFile(context, "${context.packageName}.files", s.output), share)
                        SuccessScreen(vm.outputName, savedUri != null, {
                            when (s.output.extension) {
                                "jpg" -> jpgSaver
                                "png" -> pngSaver
                                "webp" -> webpSaver
                                "zip" -> zipSaver
                                else -> pdfSaver
                            }.launch(vm.outputName)
                        },
                            { send(false) }, { send(true) }, { leave() }, detail = vm.sizeSummary)
                    }
                    is ConversionState.Failed -> Column(Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp)) {
                        Text(stringResource(s.messageRes))
                        Button({ vm.cancel(); nav.popBackStack() }) { Text(stringResource(R.string.try_again)) }
                    }
                    null -> Button({ leave() }, Modifier.safeDrawingPadding()) { Text(stringResource(R.string.go_home)) }
                }
            }
            composable(TopRoute.Tools.route) { ToolsScreen(tools, ::startPicking) }
            composable(TopRoute.History.route) { HistoryScreen(history,
                    onOpen = { e, share -> openOrShare(context, Uri.parse(e.uri), share) },
                    onRemove = { e -> scope.launch { historyRepo.remove(e.id) } },
                    onClear = { scope.launch { historyRepo.clear() } })
            }
            composable(TopRoute.Settings.route) { SettingsScreen(settings, onTheme, onSaveHistory) }
        }
    }
}
