package com.convertly.app.model

import kotlin.math.roundToInt
import kotlin.math.sqrt

const val MAX_IMAGE_SIDE = 6000
const val MAX_IMAGE_PIXELS = 16_000_000L // about 64 MB once decoded
const val MAX_TARGET_KB = 20_000

/** What the user typed. Serializable so it survives rotation. */
data class ImageForm(
    val format: String = "JPG", val width: String = "", val height: String = "",
    val keepRatio: Boolean = true, val maxKb: String = "", val quality: Int = 80
) : java.io.Serializable {
    /** Null if any number is invalid. */
    fun options(): ImageOptions? {
        fun number(text: String, max: Int): Int? = text.trim().toIntOrNull()?.takeIf { it in 1..max }
        val w = number(width, MAX_IMAGE_SIDE)
        val h = number(height, MAX_IMAGE_SIDE)
        val kb = number(maxKb, MAX_TARGET_KB)
        if (width.isNotBlank() && w == null || height.isNotBlank() && h == null || maxKb.isNotBlank() && kb == null) return null
        return ImageOptions(format, w, h, keepRatio, kb, quality)
    }
}

data class ImageOptions(
    val format: String, val width: Int?, val height: Int?,
    val keepRatio: Boolean, val maxKb: Int?, val quality: Int
)

/**
 * Output size in pixels. With the ratio kept, the image fits inside width x height.
 * With it unlocked, a blank side keeps its original length.
 */
fun outputSize(sourceWidth: Int, sourceHeight: Int, options: ImageOptions): Pair<Int, Int> {
    var w = sourceWidth.toDouble()
    var h = sourceHeight.toDouble()
    val tw = options.width
    val th = options.height
    if (tw != null || th != null) {
        if (options.keepRatio) {
            val scale = minOf(tw?.let { it / w } ?: Double.MAX_VALUE, th?.let { it / h } ?: Double.MAX_VALUE)
            w *= scale
            h *= scale
        } else {
            w = tw?.toDouble() ?: w
            h = th?.toDouble() ?: h
        }
    }
    val cap = minOf(1.0, sqrt(MAX_IMAGE_PIXELS / (w * h)))
    return (w * cap).roundToInt().coerceAtLeast(1) to (h * cap).roundToInt().coerceAtLeast(1)
}

fun ImageForm.resizeOptions(): ImageOptions? {
    val settings = copy(maxKb = "").options() ?: return null
    if (settings.width == null && settings.height == null) return null
    if (!keepRatio && (settings.width ?: 0).toLong() * (settings.height ?: 0) > MAX_IMAGE_PIXELS) return null
    return settings
}

enum class PdfLevel(val quality: Int, val longestEdge: Int) {
    LIGHT(88, 2600), BALANCED(74, 1800), STRONG(55, 1280)
}

/** Highest quality whose encoded size is within [limit] bytes, or null if none is. */
fun bestWithin(limit: Int, minQuality: Int, maxQuality: Int, encode: (Int) -> ByteArray): ByteArray? {
    var low = minQuality
    var high = maxQuality
    var best: ByteArray? = null
    while (low <= high) {
        val middle = (low + high) / 2
        val bytes = encode(middle)
        if (bytes.size <= limit) {
            best = bytes
            low = middle + 1
        } else high = middle - 1
    }
    return best
}
