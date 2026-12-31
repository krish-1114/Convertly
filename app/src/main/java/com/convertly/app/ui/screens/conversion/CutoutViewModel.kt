package com.convertly.app.ui.screens.conversion

import android.app.Application
import android.content.Intent
import android.graphics.*
import android.media.ExifInterface
import android.net.Uri
import androidx.compose.runtime.*
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.convertly.app.R
import com.convertly.app.data.HistoryEntry
import com.convertly.app.data.HistoryRepository
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.segmentation.subject.SubjectSegmentation
import com.google.mlkit.vision.segmentation.subject.SubjectSegmenterOptions
import java.io.BufferedOutputStream
import java.io.OutputStream
import java.util.UUID
import kotlin.math.*
import kotlinx.coroutines.*

internal enum class Backdrop(val label: Int, val rgb: Int?) {
    Clear(R.string.cutout_clear, null), White(R.string.cutout_white, Color.WHITE),
    Black(R.string.cutout_black, Color.BLACK), Blue(R.string.cutout_blue, 0xff3976cb.toInt()),
    Photo(R.string.cutout_photo, null)
}

// Never upscale small photos. Cap the export on memory-constrained phones.
internal fun cutoutSize(w: Int, h: Int, edge: Int = 4096): Pair<Int,Int> {
    val scale = minOf(1.0, edge.toDouble() / max(w,h), sqrt(8_000_000.0 / w / h))
    return max(1,(w*scale).roundToInt()) to max(1,(h*scale).roundToInt())
}

private class ModelUnavailable : Exception()
private class NoSubject : Exception()

class CutoutViewModel(app: Application) : AndroidViewModel(app) {
    private val resolver = app.contentResolver
    private val history = HistoryRepository(app)
    private var source: Uri? = null
    private var replacement: Uri? = null
    private var mask: Bitmap? = null
    private var size = 0 to 0
    private var rawSize = 0 to 0
    internal var preview by mutableStateOf<Bitmap?>(null)
        private set
    internal var original by mutableStateOf<Bitmap?>(null)
        private set
    internal var background by mutableStateOf<Bitmap?>(null)
        private set
    internal var choice by mutableStateOf(Backdrop.Clear)
        private set
    internal var status by mutableIntStateOf(0)
        private set
    internal var busy by mutableIntStateOf(0)
        private set
    internal var retry by mutableStateOf(false)
        private set
    internal val dimensions get() = size

    private fun perform(message: Int, failure: Int, action: suspend () -> Unit) {
        if (busy != 0) return
        busy = message
        status = 0
        viewModelScope.launch {
            try {
                action()
            } catch (e: CancellationException) {
                throw e
            } catch (_: ModelUnavailable) {
                status = R.string.cutout_unavailable
                retry = true
            } catch (_: NoSubject) {
                status = R.string.cutout_empty
            } catch (_: Exception) {
                status = failure
            } catch (_: OutOfMemoryError) {
                status = R.string.cutout_failed
            } finally {
                busy = 0
            }
        }
    }

    internal fun retryRemoval() { source?.let { remove(it) } }

    internal fun remove(uri: Uri) = perform(R.string.cutout_wait, R.string.cutout_failed) {
        source = uri
        retry = false
        preview = null
        original = null
        mask = null
        background = null
        replacement = null
        choice = Backdrop.Clear
        val result = withContext(Dispatchers.IO) {
            val bounds = bounds(uri)
            val photo = decode(uri, 1280, bounds)
            val alpha = segment(photo)
            val cut = photo.copy(Bitmap.Config.ARGB_8888, true) ?: error("Copy")
            applyMask(cut, alpha)
            rawSize = bounds
            val (w, h) = bounds
            size = if (orientation(uri) in 5..8) cutoutSize(h,w) else cutoutSize(w,h)
            Triple(photo, alpha, cut)
        }
        original = result.first
        mask = result.second
        preview = result.third
    }

    internal fun select(value: Backdrop) {
        if (busy != 0 || value == Backdrop.Photo) return
        choice = value
        status = 0
    }

    internal fun replace(uri: Uri) = perform(R.string.cutout_loading, R.string.cutout_failed) {
        val photo = withContext(Dispatchers.IO) { decode(uri, 1280, bounds(uri)) }
        background = photo
        replacement = uri
        choice = Backdrop.Photo
    }

    private fun segment(photo: Bitmap): Bitmap {
        val cut = try {
            val options = SubjectSegmenterOptions.Builder().enableForegroundBitmap().build()
            val client = SubjectSegmentation.getClient(options)
            try {
                Tasks.await(client.process(InputImage.fromBitmap(photo, 0))).foregroundBitmap
            } finally {
                client.close()
            }
        } catch (_: Exception) {
            throw ModelUnavailable()
        } ?: throw NoSubject()
        val row = IntArray(cut.width)
        for (y in 0 until cut.height) {
            cut.getPixels(row, 0, cut.width, 0, y, cut.width, 1)
            if (row.any { (it ushr 24) > 64 }) return cut
        }
        throw NoSubject()
    }

    private fun applyMask(photo: Bitmap, alpha: Bitmap) {
        photo.setHasAlpha(true)
        val paint = Paint(Paint.FILTER_BITMAP_FLAG).apply {
            xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
        }
        Canvas(photo).drawBitmap(alpha, null, Rect(0,0,photo.width,photo.height), paint)
    }

    private fun open(uri: Uri) = checkNotNull(resolver.openInputStream(uri))
    private fun bounds(uri: Uri): Pair<Int,Int> {
        val b = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        open(uri).use { BitmapFactory.decodeStream(it, null, b) }
        require(min(b.outWidth,b.outHeight) > 0 && max(b.outWidth,b.outHeight) <= 65535)
        return b.outWidth to b.outHeight
    }

    private fun orientation(uri: Uri) = runCatching {
        open(uri).use { ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, 1) }
    }.getOrDefault(1)

    private fun decode(uri: Uri, limit: Int, bounds: Pair<Int,Int>): Bitmap {
        val orientation = orientation(uri)
        val (w,h) = cutoutSize(bounds.first,bounds.second,limit)
        var sample = 1
        while (max(bounds.first,bounds.second) > max(w,h) * sample * 1.5 ||
            (bounds.first.toLong()/sample) * (bounds.second/sample) > 10_000_000L) sample *= 2
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inMutable = true
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val raw = checkNotNull(open(uri).use { BitmapFactory.decodeStream(it, null, opts) })
        val matrix = Matrix()
        when (orientation) {
            2 -> matrix.postScale(-1f,1f)
            3 -> matrix.postRotate(180f)
            4 -> matrix.postScale(1f,-1f)
            5 -> { matrix.postRotate(90f); matrix.postScale(-1f,1f) }
            6 -> matrix.postRotate(90f)
            7 -> { matrix.postRotate(270f); matrix.postScale(-1f,1f) }
            8 -> matrix.postRotate(270f)
        }
        if (matrix.isIdentity && raw.width == w && raw.height == h &&
            raw.config == Bitmap.Config.ARGB_8888 && raw.isMutable) return raw
        val sideways = orientation in 5..8
        val result = Bitmap.createBitmap(if (sideways) h else w, if (sideways) w else h, Bitmap.Config.ARGB_8888)
        val rect = RectF(0f,0f,raw.width.toFloat(),raw.height.toFloat())
        matrix.mapRect(rect)
        matrix.postTranslate(-rect.left,-rect.top)
        matrix.postScale(result.width/rect.width(),result.height/rect.height())
        Canvas(result).drawBitmap(raw,matrix,Paint(Paint.FILTER_BITMAP_FLAG))
        raw.recycle()
        return result
    }

    internal fun save(uri: Uri, keep: Boolean) = perform(R.string.cutout_writing, R.string.save_failed) {
        val input = checkNotNull(source)
        val alpha = checkNotNull(mask)
        val bg = choice
        val other = replacement
        val bytes = withContext(Dispatchers.IO) {
            val bitmap = decode(input, 4096, rawSize)
            try {
                applyMask(bitmap, alpha)
                val canvas = Canvas(bitmap)
                bg.rgb?.let { canvas.drawColor(it, PorterDuff.Mode.DST_OVER) }
                if (bg == Backdrop.Photo) {
                    val photo = checkNotNull(other)
                    val back = decode(photo, 2048, bounds(photo))
                    try {
                        val w = bitmap.width.toFloat()
                        val h = bitmap.height.toFloat()
                        val s = max(w/back.width,h/back.height)
                        val dx = (w-back.width*s)/2
                        val dy = (h-back.height*s)/2
                        val paint = Paint(Paint.FILTER_BITMAP_FLAG).apply {
                            xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_OVER)
                        }
                        canvas.drawBitmap(back,null,RectF(dx,dy,w-dx,h-dy),paint)
                    } finally { back.recycle() }
                }
                val output = checkNotNull(resolver.openOutputStream(uri,"wt"))
                val counter = CountingStream(output)
                BufferedOutputStream(counter).use { check(bitmap.compress(Bitmap.CompressFormat.PNG,100,it)) }
                counter.count
            } finally { bitmap.recycle() }
        }
        status = R.string.cutout_saved
        if (keep) withContext(Dispatchers.IO) {
            runCatching {
                resolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                val name = resolver.query(uri,arrayOf(android.provider.OpenableColumns.DISPLAY_NAME),null,null,null)
                    ?.use { if (it.moveToFirst()) it.getString(0) else null } ?: "Convertly-cutout.png"
                history.add(HistoryEntry(UUID.randomUUID().toString(), name, "IMG", "PNG",
                    bytes,System.currentTimeMillis(),uri.toString()))
            }
        }
    }

    private class CountingStream(private val sink: OutputStream) : OutputStream() {
        var count = 0L
        override fun write(b: Int) { sink.write(b); count++ }
        override fun write(b: ByteArray, off: Int, len: Int) { sink.write(b,off,len); count += len }
        override fun flush() = sink.flush()
        override fun close() = sink.close()
    }
}
