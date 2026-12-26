package com.convertly.app.model

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns

data class FileInfo(val uri: Uri, val name: String, val bytes: Long, val mime: String) {
    val format: String get() = when (mime) {
        "application/pdf" -> "PDF"
        "image/jpeg" -> "JPG"
        "image/png" -> "PNG"
        "image/webp" -> "WEBP"
        else -> "?"
    }
}

/** Target that splits one PDF, as opposed to "PDF", which merges. */
const val SPLIT = "SPLIT"

/** Target that resizes and compresses images. */
const val COMPRESS = "COMPRESS"

const val RESIZE = "RESIZE"
const val COMPRESS_PDF = "COMPRESS_PDF"
const val PNG = "PNG"

/** Targets every selected file supports. Two or more PDFs are merged. */
fun targetsFor(formats: List<String>): List<String> = when {
    formats.isEmpty() -> emptyList()
    formats.all { it == "PDF" } -> if (formats.size > 1) listOf("PDF") else listOf("JPG", SPLIT, COMPRESS_PDF)
    formats.all { it in listOf("JPG", "PNG", "WEBP") } -> buildList {
        add("PDF")
        add(COMPRESS)
        add(RESIZE)
        if (formats.all { it == "JPG" }) add(PNG)
    }
    else -> emptyList()
}

/** Returns null if the file can no longer be read. Call off the main thread. */
fun readFileInfo(context: Context, uri: Uri): FileInfo? = runCatching {
    val resolver = context.contentResolver
    resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { c ->
        if (!c.moveToFirst()) null
        else FileInfo(uri, c.getString(0) ?: "file", if (c.isNull(1)) -1 else c.getLong(1), resolver.getType(uri).orEmpty())
    }
}.getOrNull()
