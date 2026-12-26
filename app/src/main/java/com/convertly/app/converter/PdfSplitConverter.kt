package com.convertly.app.converter

import android.content.Context
import com.convertly.app.R
import com.convertly.app.model.FileInfo
import com.convertly.app.model.parsePageRanges
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.io.MemoryUsageSetting
import com.tom_roush.pdfbox.multipdf.Splitter
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.encryption.InvalidPasswordException
import java.io.File
import java.io.IOException
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn

private const val MAX_PARTS = 200

private class SplitError(val messageRes: Int) : Exception()

/**
 * One PDF per page range, or per page when [pages] is blank.
 * One part gives a PDF; several give a ZIP. Text stays selectable.
 */
class PdfSplitConverter(private val context: Context, private val pages: String) : FileConverter {
    override fun convert(inputs: List<FileInfo>, target: String, workDir: File): Flow<ConversionState> = flow {
        val requested = parsePageRanges(pages) ?: throw SplitError(R.string.pages_invalid)
        PDFBoxResourceLoader.init(context.applicationContext)
        fun memory() = MemoryUsageSetting.setupTempFileOnly().setTempDir(workDir)

        val copy = File(workDir, "input.pdf")
        checkNotNull(context.contentResolver.openInputStream(inputs.single().uri)).use { input ->
            copy.outputStream().use { input.copyTo(it) }
        }
        val source = try {
            PDDocument.load(copy, memory())
        } catch (e: InvalidPasswordException) {
            throw SplitError(R.string.pdf_locked)
        } catch (e: IOException) {
            throw SplitError(R.string.pdf_unreadable)
        }
        source.use {
            // Splitting would silently drop the restrictions on a protected file.
            if (it.isEncrypted) throw SplitError(R.string.pdf_locked)
            val total = it.numberOfPages
            if (total == 0) throw SplitError(R.string.pdf_unreadable)
            if (requested.any { range -> range.last > total }) throw SplitError(R.string.pages_out_of_range)
            val count = if (requested.isEmpty()) total else requested.size
            if (count > MAX_PARTS) throw SplitError(R.string.split_too_many)
            val ranges = requested.ifEmpty { (1..total).map { page -> page..page } }

            val parts = ranges.mapIndexed { i, range ->
                currentCoroutineContext().ensureActive()
                emit(ConversionState.Running(i, ranges.size, i.toFloat() / ranges.size))
                writePart(it, range, workDir, memory())
            }
            val output = if (parts.size == 1) parts.single() else zip(parts, File(workDir, "out.zip"))
            copy.delete()
            emit(ConversionState.Success(output))
        }
    }.catch { e ->
        workDir.deleteRecursively()
        emit(ConversionState.Failed((e as? SplitError)?.messageRes ?: R.string.failed))
    }.flowOn(Dispatchers.IO)

    private fun writePart(source: PDDocument, range: IntRange, workDir: File, memory: MemoryUsageSetting): File {
        val splitter = Splitter()
        splitter.setStartPage(range.first)
        splitter.setEndPage(range.last)
        splitter.setSplitAtPage(range.last - range.first + 1)
        splitter.setMemoryUsageSetting(memory)
        val label = if (range.first == range.last) "page-${range.first}" else "pages-${range.first}-${range.last}"
        val out = File(workDir, "$label.pdf")
        val documents = splitter.split(source)
        try {
            documents.single().save(out)
        } finally {
            documents.forEach { it.close() }
        }
        return out
    }

    private suspend fun zip(parts: List<File>, out: File): File {
        ZipOutputStream(out.outputStream()).use { zip ->
            parts.forEach { part ->
                currentCoroutineContext().ensureActive()
                zip.putNextEntry(ZipEntry(part.name))
                part.inputStream().use { it.copyTo(zip) }
                zip.closeEntry()
                part.delete()
            }
        }
        return out
    }
}
