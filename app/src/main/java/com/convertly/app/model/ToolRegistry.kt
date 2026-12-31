package com.convertly.app.model

import androidx.annotation.StringRes
import com.convertly.app.R
import com.convertly.app.ui.theme.FileCategory

enum class ToolGroup(@StringRes val title: Int, val category: FileCategory, val label: String) {
    PDF(R.string.group_pdf, FileCategory.Pdf, "PDF"),
    IMAGE(R.string.group_image, FileCategory.Image, "IMG")
}

data class Tool(
    val id: String, @StringRes val name: Int, val format: String,
    val category: FileCategory, val group: ToolGroup, val keywords: String,
    val available: Boolean = false // set true only when its converter exists
)

/** First set of tools; the rest of the roadmap is added with its converters. */
object ToolRegistry {
    val all = listOf(
    Tool("jpg_pdf", R.string.tool_jpg_pdf, "JPG", FileCategory.Image, ToolGroup.PDF, "image to pdf convert photo", available = true),
    Tool("pdf_jpg", R.string.tool_pdf_jpg, "PDF", FileCategory.Pdf, ToolGroup.PDF, "pdf to image", available = true),
    Tool("merge_pdf", R.string.tool_merge_pdf, "PDF", FileCategory.Pdf, ToolGroup.PDF, "combine join", available = true),
    Tool("split_pdf", R.string.tool_split_pdf, "PDF", FileCategory.Pdf, ToolGroup.PDF, "extract pages separate", available = true),
    Tool("compress_image", R.string.tool_compress_image, "IMG", FileCategory.Image, ToolGroup.IMAGE, "reduce size smaller", available = true),
    Tool("resize_image", R.string.tool_resize_image, "IMG", FileCategory.Image, ToolGroup.IMAGE, "dimensions scale", available = true),
    Tool("compress_pdf", R.string.tool_compress_pdf, "PDF", FileCategory.Pdf, ToolGroup.PDF, "reduce pdf size smaller optimize", available = true),
    Tool("remove_bg", R.string.tool_remove_bg, "IMG", FileCategory.Image, ToolGroup.IMAGE,
        "bg remover remove background transparent erase cutout replace photo", available = true),
    Tool("jpg_png", R.string.tool_jpg_png, "JPG", FileCategory.Image, ToolGroup.IMAGE, "convert image jpeg to png", available = true)
    )

    fun visible(includeUnavailable: Boolean) = all.filter { it.available || includeUnavailable }
}
