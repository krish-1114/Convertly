package com.convertly.app.ui.screens.conversion

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import com.convertly.app.R
import com.convertly.app.model.ImageForm
import com.convertly.app.model.PdfLevel
import com.convertly.app.model.resizeOptions
import com.convertly.app.ui.theme.Spacing
import kotlin.math.roundToInt

@Composable
fun ImageOptionsForm(form: ImageForm, resizing: Boolean = false, onChange: (ImageForm) -> Unit) {
    val number = KeyboardOptions(keyboardType = KeyboardType.Number)
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
        Text(stringResource(R.string.image_format))
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
            listOf("JPG", "PNG", "WEBP").forEach {
                FilterChip(form.format == it, { onChange(form.copy(format = it)) }, { Text(it) })
            }
        }
        if (resizing) {
            Text(stringResource(R.string.resize_hint), style = MaterialTheme.typography.bodySmall)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                listOf("640" to "480", "1080" to "1080", "1280" to "720", "1920" to "1080", "1080" to "1920")
                    .forEach { (w, h) ->
                        FilterChip(form.width == w && form.height == h,
                            { onChange(form.copy(width = w, height = h)) }, { Text("$w × $h") })
                    }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
            OutlinedTextField(form.width, { onChange(form.copy(width = it)) }, Modifier.weight(1f), singleLine = true,
                keyboardOptions = number, label = { Text(stringResource(R.string.image_width)) })
            OutlinedTextField(form.height, { onChange(form.copy(height = it)) }, Modifier.weight(1f), singleLine = true,
                keyboardOptions = number, label = { Text(stringResource(R.string.image_height)) })
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.keep_ratio), Modifier.weight(1f))
            Switch(form.keepRatio, { onChange(form.copy(keepRatio = it)) })
        }
        if (!resizing) {
            OutlinedTextField(form.maxKb, { onChange(form.copy(maxKb = it)) }, Modifier.fillMaxWidth(), singleLine = true,
                keyboardOptions = number, label = { Text(stringResource(R.string.max_size_kb)) })
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                listOf("20", "50", "100", "200", "500").forEach {
                    FilterChip(form.maxKb == it, { onChange(form.copy(maxKb = if (form.maxKb == it) "" else it)) }, { Text("$it KB") })
                }
            }
        }
        if (form.maxKb.isBlank() && form.format != "PNG") {
            Text(stringResource(R.string.quality, form.quality))
            Slider(form.quality.toFloat(), { onChange(form.copy(quality = it.roundToInt())) }, valueRange = 10f..100f)
        }
        if (resizing) {
            if (form.width.isBlank() && form.height.isBlank()) {
                Text(stringResource(R.string.resize_required))
            } else if (form.resizeOptions() == null) {
                Text(stringResource(R.string.resize_invalid), color = MaterialTheme.colorScheme.error)
            }
        } else {
            if (form.options() == null) Text(stringResource(R.string.image_invalid), color = MaterialTheme.colorScheme.error)
            Text(stringResource(R.string.image_note), style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
fun PdfCompressionForm(level: PdfLevel, onChange: (PdfLevel) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        Text(stringResource(R.string.pdf_strength))
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
            PdfLevel.entries.forEach { option ->
                val label = when (option) {
                    PdfLevel.LIGHT -> R.string.pdf_light
                    PdfLevel.BALANCED -> R.string.pdf_balanced
                    PdfLevel.STRONG -> R.string.pdf_strong
                }
                FilterChip(level == option, { onChange(option) }, { Text(stringResource(label)) })
            }
        }
        Text(stringResource(R.string.pdf_compress_note), style = MaterialTheme.typography.bodySmall)
    }
}
