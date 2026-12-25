package com.convertly.app.converter

import android.content.Context
import android.graphics.*
import android.graphics.pdf.PdfDocument
import android.media.ExifInterface
import com.convertly.app.R
import com.convertly.app.model.FileInfo
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.*

/** One A4 page per image; page orientation follows the image. */
class ImageToPdfConverter(private val context: Context) : FileConverter {
    override fun convert(inputs: List<FileInfo>, target: String, workDir: File): Flow<ConversionState> = flow {
        val pdf = PdfDocument()
        try {
            require(inputs.size <= 50)
            inputs.forEachIndexed { i, file ->
                currentCoroutineContext().ensureActive()
                emit(ConversionState.Running(i, inputs.size, i.toFloat() / inputs.size))
                val image = load(file)
                val wide = image.width > image.height
                val w = if (wide) 842 else 595
                val h = if (wide) 595 else 842
                val page = pdf.startPage(PdfDocument.PageInfo.Builder(w, h, i + 1).create())
                val scale = minOf((w - 48f) / image.width, (h - 48f) / image.height)
                val dw = image.width * scale
                val dh = image.height * scale
                val box = RectF((w - dw) / 2, (h - dh) / 2, (w + dw) / 2, (h + dh) / 2)
                page.canvas.drawBitmap(image, null, box, Paint(Paint.FILTER_BITMAP_FLAG))
                pdf.finishPage(page)
            }
            val out = File(workDir, "out.pdf")
            out.outputStream().use { pdf.writeTo(it) }
            emit(ConversionState.Success(out))
        } finally {
            pdf.close()
        }
    }.catch { e ->
        workDir.deleteRecursively()
        emit(ConversionState.Failed(if (e is IllegalArgumentException) R.string.too_many else R.string.failed))
    }.flowOn(Dispatchers.IO)

    private fun load(file: FileInfo): Bitmap {
        fun open() = checkNotNull(context.contentResolver.openInputStream(file.uri))
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        open().use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / sample > 2000) sample *= 2
        val bitmap = checkNotNull(open().use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
        })
        // Camera photos store rotation separately.
        val degrees = open().use {
            when (ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, 1)) {
                3 -> 180f; 6 -> 90f; 8 -> 270f; else -> 0f
            }
        }
        if (degrees == 0f) return bitmap
        val matrix = Matrix().apply { postRotate(degrees) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }
}
