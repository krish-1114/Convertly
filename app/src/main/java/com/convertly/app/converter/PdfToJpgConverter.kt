package com.convertly.app.converter

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import com.convertly.app.R
import com.convertly.app.model.FileInfo
import java.io.File
import java.io.IOException
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.*

private const val MAX_PAGES = 200
private const val MAX_SIDE = 2500

/** PDF points to pixels: 2x for readable text, capped to protect memory. */
fun renderSize(width: Int, height: Int): Pair<Int, Int> {
    val scale = minOf(2f, MAX_SIDE.toFloat() / maxOf(width, height))
    return (width * scale).roundToInt().coerceAtLeast(1) to (height * scale).roundToInt().coerceAtLeast(1)
}

private class ConversionError(val messageRes: Int) : Exception()

private fun openRenderer(file: ParcelFileDescriptor): PdfRenderer = try {
    PdfRenderer(file)
} catch (e: SecurityException) {
    throw ConversionError(R.string.pdf_locked)
} catch (e: IOException) {
    throw ConversionError(R.string.pdf_unreadable)
}

/** One page gives a JPG; several pages give a ZIP of JPGs. */
class PdfToJpgConverter(private val context: Context) : FileConverter {
    override fun convert(inputs: List<FileInfo>, target: String, workDir: File): Flow<ConversionState> = flow {
        // PdfRenderer needs a seekable file, which not every provider gives.
        val source = File(workDir, "input.pdf")
        checkNotNull(context.contentResolver.openInputStream(inputs.single().uri)).use { input ->
            source.outputStream().use { input.copyTo(it) }
        }
        val descriptor = ParcelFileDescriptor.open(source, ParcelFileDescriptor.MODE_READ_ONLY)
        descriptor.use {
            val renderer = openRenderer(it)
            try {
                val total = renderer.pageCount
                if (total > MAX_PAGES) throw ConversionError(R.string.pdf_too_long)
                check(total > 0)
                val pages = (0 until total).map { i ->
                    currentCoroutineContext().ensureActive()
                    emit(ConversionState.Running(i, total, i.toFloat() / total))
                    renderPage(renderer, i, File(workDir, "page-${i + 1}.jpg"))
                }
                emit(ConversionState.Success(if (pages.size == 1) pages[0] else zip(pages, File(workDir, "out.zip"))))
            } finally {
                renderer.close()
                source.delete()
            }
        }
    }.catch { e ->
        workDir.deleteRecursively()
        emit(ConversionState.Failed((e as? ConversionError)?.messageRes ?: R.string.failed))
    }.flowOn(Dispatchers.IO)

    private fun renderPage(renderer: PdfRenderer, index: Int, out: File): File {
        val page = renderer.openPage(index)
        try {
            val (w, h) = renderSize(page.width, page.height)
            val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            try {
                bitmap.eraseColor(Color.WHITE) // JPG has no transparency
                page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                out.outputStream().use { check(bitmap.compress(Bitmap.CompressFormat.JPEG, 90, it)) }
            } finally {
                bitmap.recycle()
            }
        } finally {
            page.close()
        }
        return out
    }

    private suspend fun zip(pages: List<File>, out: File): File {
        ZipOutputStream(out.outputStream()).use { zip ->
            pages.forEach { page ->
                currentCoroutineContext().ensureActive()
                zip.putNextEntry(ZipEntry(page.name))
                page.inputStream().use { it.copyTo(zip) }
                zip.closeEntry()
                page.delete()
            }
        }
        return out
    }
}
