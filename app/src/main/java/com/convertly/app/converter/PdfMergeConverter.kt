package com.convertly.app.converter

import android.content.Context
import com.convertly.app.R
import com.convertly.app.model.FileInfo
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.io.MemoryUsageSetting
import com.tom_roush.pdfbox.multipdf.PDFMergerUtility
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.encryption.InvalidPasswordException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import java.io.File
import java.io.IOException

private const val MAX_FILES = 20

private class MergeError(val messageRes: Int) : Exception()

/** Joins PDFs in the order given. Pages are copied, not rasterised, so text stays selectable. */
class PdfMergeConverter(private val context: Context) : FileConverter {
    override fun convert(inputs: List<FileInfo>, target: String, workDir: File): Flow<ConversionState> = flow {
        if (inputs.size > MAX_FILES) throw MergeError(R.string.too_many_pdfs)
        PDFBoxResourceLoader.init(context.applicationContext)
        fun memory() = MemoryUsageSetting.setupTempFileOnly().setTempDir(workDir)
        // Sources must stay open until the merged document is saved.
        val sources = mutableListOf<PDDocument>()
        try {
            PDDocument(memory()).use { merged ->
                val merger = PDFMergerUtility()
                inputs.forEachIndexed { i, info ->
                    currentCoroutineContext().ensureActive()
                    emit(ConversionState.Running(i, inputs.size, i.toFloat() / inputs.size))
                    val copy = File(workDir, "input-$i.pdf")
                    checkNotNull(context.contentResolver.openInputStream(info.uri)).use { input ->
                        copy.outputStream().use { input.copyTo(it) }
                    }
                    val source = try {
                        PDDocument.load(copy, memory())
                    } catch (e: InvalidPasswordException) {
                        throw MergeError(R.string.pdf_locked)
                    } catch (e: IOException) {
                        throw MergeError(R.string.pdf_unreadable)
                    }
                    sources += source
                    // Merging would silently drop the restrictions on a protected file.
                    if (source.isEncrypted) throw MergeError(R.string.pdf_locked)
                    merger.appendDocument(merged, source)
                }
                currentCoroutineContext().ensureActive()
                val out = File(workDir, "out.pdf")
                merged.save(out)
                emit(ConversionState.Success(out))
            }
        } finally {
            sources.forEach { it.close() }
            inputs.indices.forEach { File(workDir, "input-$it.pdf").delete() }
        }
    }.catch { e ->
        workDir.deleteRecursively()
        emit(ConversionState.Failed((e as? MergeError)?.messageRes ?: R.string.failed))
    }.flowOn(Dispatchers.IO)
}
