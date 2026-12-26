package com.convertly.app.converter

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.media.ExifInterface
import com.convertly.app.R
import com.convertly.app.model.FileInfo
import com.convertly.app.model.PNG
import com.convertly.app.model.RESIZE
import com.convertly.app.model.ImageOptions
import com.convertly.app.model.MAX_IMAGE_PIXELS
import com.convertly.app.model.bestWithin
import com.convertly.app.model.outputSize
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn

private const val MAX_IMAGES = 50

private class ImageError(val messageRes: Int) : Exception()

/**
 * Resizes and re-encodes images. One image gives one file; several give a ZIP.
 * Re-encoding drops metadata such as GPS location.
 */
class ImageCompressConverter(private val context: Context, private val options: ImageOptions) : FileConverter {
    override fun convert(inputs: List<FileInfo>, target: String, workDir: File): Flow<ConversionState> = flow {
        if (inputs.size > MAX_IMAGES) throw ImageError(R.string.too_many)
        val extension = options.format.lowercase()
        val suffix = when (target) {
            RESIZE -> "_resized"
            PNG -> ""
            else -> "_compressed"
        }
        val outputs = inputs.mapIndexed { i, file ->
            currentCoroutineContext().ensureActive()
            emit(ConversionState.Running(i, inputs.size, i.toFloat() / inputs.size))
            val base = file.name.substringBeforeLast('.').replace(Regex("""[/\\]"""), "_").take(80)
            // The number keeps names unique when two inputs share one.
            val name = if (inputs.size == 1) "out" else "${i + 1}_${base}$suffix"
            File(workDir, "$name.$extension").also { dest ->
                if (target == RESIZE || target == PNG) {
                    val bitmap = load(file, target)
                    try {
                        dest.outputStream().buffered().use { stream ->
                            check(bitmap.compress(encoding(), options.quality, stream))
                        }
                    } finally {
                        bitmap.recycle()
                    }
                } else dest.writeBytes(process(file))
            }
        }
        emit(ConversionState.Success(if (outputs.size == 1) outputs.single() else zip(outputs, File(workDir, "out.zip"))))
    }.catch { e ->
        workDir.deleteRecursively()
        emit(ConversionState.Failed((e as? ImageError)?.messageRes ?: R.string.failed))
    }.flowOn(Dispatchers.IO)

    private suspend fun process(file: FileInfo): ByteArray {
        val original = load(file)
        val limit = options.maxKb?.let { it * 1024 }
        if (limit == null) return encode(original, options.quality)

        // Dimensions the user asked for are never changed to reach the size.
        val fixed = options.width != null || options.height != null
        var scale = 1f
        var bitmap = original
        while (true) {
            currentCoroutineContext().ensureActive()
            val bytes = if (options.format == "PNG") encode(bitmap, 100).takeIf { it.size <= limit }
                // WebP at 100 switches to lossless on newer Android, so stop at 99.
                else bestWithin(limit, if (fixed) 5 else 40, if (options.format == "WEBP") 99 else 100) { encode(bitmap, it) }
            if (bytes != null) return bytes
            if (fixed || minOf(bitmap.width, bitmap.height) <= 16) throw ImageError(R.string.target_too_small)
            scale *= 0.85f
            if (bitmap !== original) bitmap.recycle()
            // Always scale from the first bitmap so blur does not build up.
            bitmap = Bitmap.createScaledBitmap(
                original, (original.width * scale).roundToInt().coerceAtLeast(1),
                (original.height * scale).roundToInt().coerceAtLeast(1), true
            )
        }
    }

    /** Decodes, turns upright, resizes, and for JPG fills transparency with white. */
    private fun load(file: FileInfo, target: String = ""): Bitmap {
        fun open() = checkNotNull(context.contentResolver.openInputStream(file.uri))
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        open().use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) throw ImageError(R.string.image_unreadable)
        val pixels = bounds.outWidth.toLong() * bounds.outHeight
        if (target == PNG && (bounds.outMimeType != "image/jpeg" || pixels > MAX_IMAGE_PIXELS)) {
            throw ImageError(R.string.png_invalid)
        }
        val orientation = open().use { ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, 1) }
        val sideways = orientation in 5..8
        val (width, height) = outputSize(
            if (sideways) bounds.outHeight else bounds.outWidth,
            if (sideways) bounds.outWidth else bounds.outHeight, options
        )
        if (target == RESIZE && !options.keepRatio &&
            (width != (options.width ?: if (sideways) bounds.outHeight else bounds.outWidth) ||
             height != (options.height ?: if (sideways) bounds.outWidth else bounds.outHeight))) {
            throw ImageError(R.string.resize_invalid)
        }
        val rawWidth = if (sideways) height else width
        val rawHeight = if (sideways) width else height
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= rawWidth && bounds.outHeight / (sample * 2) >= rawHeight) sample *= 2
        while (bounds.outWidth.toLong() / sample * (bounds.outHeight / sample) > MAX_IMAGE_PIXELS) sample *= 2
        var bitmap = open().use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
        } ?: throw ImageError(R.string.image_unreadable)

        fun replace(next: Bitmap) {
            if (next !== bitmap) bitmap.recycle()
            bitmap = next
        }
        val matrix = Matrix()
        when (orientation) {
            2 -> matrix.postScale(-1f, 1f)
            3 -> matrix.postRotate(180f)
            4 -> matrix.postScale(1f, -1f)
            5 -> { matrix.postRotate(90f); matrix.postScale(-1f, 1f) }
            6 -> matrix.postRotate(90f)
            7 -> { matrix.postRotate(270f); matrix.postScale(-1f, 1f) }
            8 -> matrix.postRotate(270f)
        }
        if (!matrix.isIdentity) replace(Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true))
        replace(Bitmap.createScaledBitmap(bitmap, width, height, true))
        if (options.format == "JPG" && bitmap.hasAlpha()) {
            val flat = Bitmap.createBitmap(bitmap.width, bitmap.height, Bitmap.Config.ARGB_8888)
            Canvas(flat).apply { drawColor(Color.WHITE); drawBitmap(bitmap, 0f, 0f, null) }
            replace(flat)
        }
        return bitmap
    }

    @Suppress("DEPRECATION") // WEBP is the only WebP option below Android 11.
    private fun encoding() = when (options.format) {
        "PNG" -> Bitmap.CompressFormat.PNG
        "WEBP" -> Bitmap.CompressFormat.WEBP
        else -> Bitmap.CompressFormat.JPEG
    }

    private fun encode(bitmap: Bitmap, quality: Int): ByteArray {
        return ByteArrayOutputStream().also { check(bitmap.compress(encoding(), quality, it)) }.toByteArray()
    }

    private suspend fun zip(files: List<File>, out: File): File {
        ZipOutputStream(out.outputStream()).use { zip ->
            files.forEach { file ->
                currentCoroutineContext().ensureActive()
                zip.putNextEntry(ZipEntry(file.name))
                file.inputStream().use { it.copyTo(zip) }
                zip.closeEntry()
                file.delete()
            }
        }
        return out
    }
}
