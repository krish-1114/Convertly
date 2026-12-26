package com.convertly.app.converter

import android.content.Context
import android.graphics.Bitmap
import com.convertly.app.R
import com.convertly.app.model.FileInfo
import com.convertly.app.model.PdfLevel
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.cos.COSName
import com.tom_roush.pdfbox.cos.COSStream
import com.tom_roush.pdfbox.io.MemoryUsageSetting
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDResources
import com.tom_roush.pdfbox.pdmodel.encryption.InvalidPasswordException
import com.tom_roush.pdfbox.pdmodel.graphics.form.PDFormXObject
import com.tom_roush.pdfbox.pdmodel.graphics.image.PDImageXObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn

private class PdfSizeError(val text: Int) : Exception()

/** Rewrite eligible embedded photographs without rendering the PDF pages to bitmaps. */
class PdfCompressConverter(private val context: Context, private val level: PdfLevel) : FileConverter {
    override fun convert(inputs: List<FileInfo>, target: String, workDir: File): Flow<ConversionState> =
        flow<ConversionState> {
            val input = inputs.single()
            val original = File(workDir, "source.pdf")
            val output = File(workDir, "compressed.pdf")
            PDFBoxResourceLoader.init(context.applicationContext)
            val memory = MemoryUsageSetting.setupTempFileOnly().setTempDir(workDir)
            checkNotNull(context.contentResolver.openInputStream(input.uri)).use { stream ->
                original.outputStream().use { dest ->
                    val buffer = ByteArray(65536)
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val count = stream.read(buffer)
                        if (count < 0) break
                        dest.write(buffer, 0, count)
                    }
                }
            }
            PDDocument.load(original, memory).use { document ->
                if (document.isEncrypted) throw PdfSizeError(R.string.pdf_locked)
                if (document.signatureDictionaries.isNotEmpty()) throw PdfSizeError(R.string.pdf_signed)
                val total = document.numberOfPages
                if (total < 1) throw PdfSizeError(R.string.pdf_unreadable)
                val seen = HashSet<COSStream>()
                for ((i, page) in document.pages.withIndex()) {
                    currentCoroutineContext().ensureActive()
                    emit(ConversionState.Running(i, total, i.toFloat() / total))
                    optimize(page.resources, seen, 0)
                }
                currentCoroutineContext().ensureActive()
                document.save(output)
            }
            currentCoroutineContext().ensureActive()
            if (output.length() !in 1L until original.length()) throw PdfSizeError(R.string.pdf_no_savings)
            original.delete()
            emit(ConversionState.Success(output))
        }.catch { error ->
            workDir.deleteRecursively()
            val message = when (error) {
                is PdfSizeError -> error.text
                is InvalidPasswordException -> R.string.pdf_locked
                is IOException -> R.string.pdf_unreadable
                else -> R.string.failed
            }
            emit(ConversionState.Failed(message))
        }.flowOn(Dispatchers.IO)

    private suspend fun optimize(resources: PDResources?, seen: MutableSet<COSStream>, depth: Int) {
        if (resources == null || depth > 12) return
        for (name in resources.xObjectNames) {
            currentCoroutineContext().ensureActive()
            val obj = resources.getXObject(name) ?: continue
            val stream = obj.cosObject as? COSStream ?: continue
            if (!seen.add(stream)) continue
            when (obj) {
                is PDFormXObject -> optimize(obj.resources, seen, depth + 1)
                is PDImageXObject -> shrink(obj, stream)
            }
        }
    }

    private fun shrink(image: PDImageXObject, stream: COSStream) {
        // Leave transparency, masks, colour profiles and custom decode arrays alone.
        if (stream.getDictionaryObject(COSName.COLORSPACE) != COSName.DEVICERGB ||
            image.bitsPerComponent != 8 || image.isStencil ||
            stream.containsKey(COSName.SMASK) || stream.containsKey(COSName.MASK) ||
            stream.containsKey(COSName.DECODE) || stream.containsKey(COSName.F)) return
        val filter = stream.getDictionaryObject(COSName.FILTER)
        if (filter != COSName.DCT_DECODE && filter != COSName.FLATE_DECODE && filter != null) return
        val bytes = stream.getInt(COSName.LENGTH)
        if (bytes < 16384 || image.width < 1 || image.height < 1 ||
            image.width.toLong() * image.height > 12_000_000L) return
        val bitmap = try {
            image.image ?: return
        } catch (_: IOException) {
            return
        }
        val scale = minOf(1.0, level.longestEdge.toDouble() / maxOf(bitmap.width, bitmap.height))
        val w = (bitmap.width * scale).roundToInt().coerceAtLeast(1)
        val h = (bitmap.height * scale).roundToInt().coerceAtLeast(1)
        val jpeg = ByteArrayOutputStream()
        try {
            val reduced = Bitmap.createScaledBitmap(bitmap, w, h, true)
            try {
                if (!reduced.compress(Bitmap.CompressFormat.JPEG, level.quality, jpeg)) return
            } finally {
                if (reduced !== bitmap) reduced.recycle()
            }
        } finally {
            bitmap.recycle()
        }
        if (jpeg.size() >= bytes) return
        // Keep the original object reference, including uses on other pages.
        stream.createRawOutputStream().use { jpeg.writeTo(it) }
        stream.setItem(COSName.FILTER, COSName.DCT_DECODE)
        stream.removeItem(COSName.DECODE_PARMS)
        stream.setInt(COSName.WIDTH, w)
        stream.setInt(COSName.HEIGHT, h)
    }
}
