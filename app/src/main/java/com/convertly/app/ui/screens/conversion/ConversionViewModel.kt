package com.convertly.app.ui.screens.conversion

import com.convertly.app.converter.PdfMergeConverter
import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.convertly.app.converter.ConversionState
import com.convertly.app.converter.ImageToPdfConverter
import com.convertly.app.converter.PdfToJpgConverter
import com.convertly.app.converter.PdfSplitConverter
import com.convertly.app.model.SPLIT
import com.convertly.app.data.*
import com.convertly.app.model.FileInfo
import java.io.File
import java.util.UUID
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

class ConversionViewModel(app: Application) : AndroidViewModel(app) {
    val state = MutableStateFlow<ConversionState?>(null)
    val saved = MutableStateFlow<Uri?>(null)
    var outputName = ""
        private set
    private var sources = ""
    private var job: Job? = null
    private var cleanup: Job? = null
    private val workDir = File(app.cacheDir, "out")
    private val history = HistoryRepository(app)

    init {
        cleanup = viewModelScope.launch(Dispatchers.IO) { workDir.deleteRecursively() }
    }

    fun start(files: List<FileInfo>, name: String, target: String, pages: String = "") {
        if (job?.isActive == true) return
        // A split may give a PDF or a ZIP, so the extension is added when it finishes.
        outputName = if (target == SPLIT) name else "$name.${target.lowercase()}"
        sources = files.map { it.format }.distinct().joinToString("/")
        saved.value = null
        state.value = ConversionState.Running(0, files.size, null)
        job = viewModelScope.launch {
            cleanup?.join()
            withContext(Dispatchers.IO) { workDir.deleteRecursively(); workDir.mkdirs() }
            val converter = if (target == SPLIT) PdfSplitConverter(getApplication(), pages)
                else if (target == "JPG") PdfToJpgConverter(getApplication())
                else if (files.all { it.format == "PDF" }) PdfMergeConverter(getApplication())
                else ImageToPdfConverter(getApplication())
            converter.convert(files, target, workDir).collect { result ->
                state.value = if (result is ConversionState.Success) {
                    outputName = "$name.${result.output.extension}" // several pages become a ZIP
                    val named = File(workDir, outputName)
                    if (result.output.renameTo(named)) ConversionState.Success(named) else result
                } else result
            }
        }
    }

    fun cancel() {
        job?.cancel()
        state.value = null
        val running = job
        cleanup = viewModelScope.launch(Dispatchers.IO) { running?.join(); workDir.deleteRecursively() }
    }

    fun save(target: Uri, keepHistory: Boolean, onFailure: () -> Unit) {
        val output = (state.value as? ConversionState.Success)?.output ?: return onFailure()
        viewModelScope.launch {
            val resolver = getApplication<Application>().contentResolver
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    checkNotNull(resolver.openOutputStream(target)).use { out -> output.inputStream().use { it.copyTo(out) } }
                }.isSuccess
            }
            if (!ok) return@launch onFailure()
            saved.value = target
            if (keepHistory) {
                runCatching { resolver.takePersistableUriPermission(target, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
                history.add(HistoryEntry(UUID.randomUUID().toString(), outputName, sources, output.extension.uppercase(),
                    output.length(), System.currentTimeMillis(), target.toString()))
            }
        }
    }
}
