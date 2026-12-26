package com.convertly.app.ui.screens.conversion

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.convertly.app.R
import com.convertly.app.model.FileInfo
import com.convertly.app.model.RESIZE
import com.convertly.app.model.COMPRESS_PDF
import com.convertly.app.model.PNG
import com.convertly.app.model.PdfLevel
import com.convertly.app.model.resizeOptions
import com.convertly.app.model.SPLIT
import com.convertly.app.model.COMPRESS
import com.convertly.app.model.ImageForm
import com.convertly.app.model.ImageOptions
import com.convertly.app.model.parsePageRanges
import com.convertly.app.ui.components.*
import com.convertly.app.ui.theme.Spacing

/** onConvert is null until a converter is connected. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConvertScreen(
    files: List<FileInfo>, onChange: () -> Unit, toolId: String? = null,
    onConvert: ((target: String, name: String, pages: String, image: ImageOptions?, level: PdfLevel) -> Unit)? = null
) {
    val targets = commonTargets(files)
    val first = files.firstOrNull() ?: return
    val merging = files.size > 1 && files.all { it.format == "PDF" }
    var target by rememberSaveable { mutableStateOf(
        when {
            toolId == "split_pdf" && SPLIT in targets -> SPLIT
            toolId == "resize_image" && RESIZE in targets -> RESIZE
            toolId == "compress_image" && COMPRESS in targets -> COMPRESS
            toolId == "jpg_png" && PNG in targets -> PNG
            toolId == "compress_pdf" && COMPRESS_PDF in targets -> COMPRESS_PDF
            else -> targets.firstOrNull().orEmpty()
        }) }
    var form by rememberSaveable { mutableStateOf(ImageForm()) }
    var resize by rememberSaveable {
        mutableStateOf(ImageForm(format = if (first.format == "PNG") "PNG" else "JPG", quality = 92))
    }
    var level by rememberSaveable { mutableStateOf(PdfLevel.BALANCED) }
    var pages by rememberSaveable { mutableStateOf("") }
    var name by rememberSaveable { mutableStateOf(first.name.substringBeforeLast('.').let { if (merging) "${it.take(90)}_merged" else it }) }
    var picking by remember { mutableStateOf(false) }
    val splitting = target == SPLIT
    val ranges = parsePageRanges(pages)
    val compressing = target == COMPRESS
    val image = when (target) {
        RESIZE -> resize.resizeOptions()
        PNG -> ImageForm(format = PNG).options()
        else -> form.options()
    }
    val extension = when {
        target == COMPRESS_PDF -> "pdf"
        target == PNG -> if (files.size > 1) "zip" else "png"
        target == RESIZE -> if (files.size > 1) "zip" else resize.format.lowercase()
        compressing -> if (files.size > 1) "zip" else form.format.lowercase()
        !splitting -> target.lowercase()
        ranges?.size == 1 -> "pdf"
        else -> "zip" // a one-page PDF still comes out as .pdf
    }
    val splitLabel = stringResource(R.string.tool_split_pdf)
    val compressLabel = stringResource(R.string.tool_compress_image)
    val resizeLabel = stringResource(R.string.tool_resize_image)
    val pdfLabel = stringResource(R.string.tool_compress_pdf)
    fun label(format: String) = when (format) {
        SPLIT -> splitLabel
        COMPRESS -> compressLabel
        RESIZE -> resizeLabel
        COMPRESS_PDF -> pdfLabel
        else -> format
    }
    val validName = name.isNotBlank() && name.length <= 100 && name.none { it in "/\\:*?\"<>|" }

    Scaffold(
        topBar = { TopAppBar({ Text(stringResource(R.string.convert_file)) }) },
        bottomBar = {
            Column(Modifier.navigationBarsPadding().imePadding().padding(Spacing.screen)) {
                if (onConvert == null) Text(stringResource(R.string.no_converter))
                PrimaryButton(stringResource(R.string.convert_now), { onConvert?.invoke(target, name, pages, image, level) },
                    Modifier.fillMaxWidth(), onConvert != null && validName && target in targets && (!splitting || ranges != null) && ((!compressing && target != RESIZE) || image != null))
            }
        }
    ) { padding ->
        Column(Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = Spacing.screen),
            verticalArrangement = Arrangement.spacedBy(Spacing.l)) {
            FileRow(first) { TextButton(onChange) { Text(stringResource(R.string.change_file)) } }
            SecondaryButton("${first.format}  →  ${label(target)}", { picking = true }, Modifier.fillMaxWidth())
            OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), singleLine = true, isError = !validName,
                label = { Text(stringResource(R.string.output_name)) },
                suffix = { Text(".$extension") })
            if (splitting) OutlinedTextField(pages, { pages = it }, Modifier.fillMaxWidth(), singleLine = true,
                isError = ranges == null,
                label = { Text(stringResource(R.string.page_ranges)) },
                supportingText = { Text(stringResource(if (ranges == null) R.string.pages_invalid else R.string.page_ranges_hint)) })
            if (compressing) ImageOptionsForm(form) { form = it }
            if (target == RESIZE) ImageOptionsForm(resize, resizing = true) { resize = it }
            if (target == PNG) Text(stringResource(R.string.png_export_note))
            if (target == COMPRESS_PDF) PdfCompressionForm(level) { level = it }
            if (merging) Text(stringResource(R.string.merge_note, files.size))
            if (target == "JPG") Text(stringResource(R.string.pdf_jpg_note))
        }
    }
    if (picking) ModalBottomSheet({ picking = false }) {
        targets.forEach { format ->
            ListItem({ Text(label(format)) }, leadingContent = {
                RadioButton(format == target, { target = format; picking = false })
            })
        }
    }
}
