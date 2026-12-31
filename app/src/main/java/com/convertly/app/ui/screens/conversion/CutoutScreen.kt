package com.convertly.app.ui.screens.conversion

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.convertly.app.R
import kotlin.math.ceil

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun CutoutScreen(keepHistory: Boolean, back: () -> Unit) {
    val vm: CutoutViewModel = viewModel()
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) {
        if (it != null) vm.remove(it)
    }
    val chooseBackground = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) {
        if (it != null) vm.replace(it)
    }
    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("image/png")) {
        if (it != null) vm.save(it, keepHistory)
    }
    val types = arrayOf("image/jpeg","image/png","image/webp")
    val cut = vm.preview
    val ready = vm.busy == 0
    var compare by remember(cut) { mutableStateOf(false) }
    Scaffold(topBar = {
        TopAppBar(
            title = { Text(stringResource(R.string.tool_remove_bg), style = MaterialTheme.typography.titleMedium) },
            navigationIcon = { TextButton(onClick = back) { Text(stringResource(R.string.cutout_back)) } }
        )
    }) { padding ->
        Column(Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState())
            .padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (cut == null) {
                Text(stringResource(R.string.cutout_intro), style = MaterialTheme.typography.titleLarge)
                Text(stringResource(R.string.cutout_model), color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                Box(Modifier.align(Alignment.CenterHorizontally).heightIn(max = 380.dp)
                    .aspectRatio(cut.width.toFloat()/cut.height)
                    .clip(RoundedCornerShape(16.dp)).drawBehind {
                        drawRect(Color(0xffeeeeee))
                        val step = 12.dp.toPx()
                        repeat(ceil(size.height/step).toInt()) { y ->
                            repeat(ceil(size.width/step).toInt()) { x ->
                                if ((x+y)%2 == 0) drawRect(Color(0xffcccccc),
                                    Offset(x*step,y*step), Size(step,step))
                            }
                        }
                    }) {
                    if (!compare) {
                        vm.choice.rgb?.let { Box(Modifier.matchParentSize().background(Color(it))) }
                        if (vm.choice == Backdrop.Photo) vm.background?.let {
                            Image(it.asImageBitmap(),null,Modifier.matchParentSize(),contentScale = ContentScale.Crop)
                        }
                    }
                    val image = if (compare) vm.original ?: cut else cut
                    Image(image.asImageBitmap(),stringResource(R.string.cutout_preview),
                        Modifier.matchParentSize(),contentScale = ContentScale.FillBounds)
                }
                Row(Modifier.fillMaxWidth(),verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.cutout_compare),Modifier.weight(1f))
                    Switch(checked = compare,onCheckedChange = { compare = it })
                }
                Text(stringResource(R.string.cutout_label),style = MaterialTheme.typography.titleMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Backdrop.entries.forEach { bg ->
                        FilterChip(selected = vm.choice == bg, enabled = ready, onClick = {
                            compare = false
                            if (bg == Backdrop.Photo) chooseBackground.launch(types) else vm.select(bg)
                        }, label = { Text(stringResource(bg.label)) })
                    }
                }
            }
            if (!ready) {
                LinearProgressIndicator(Modifier.fillMaxWidth())
                Text(stringResource(vm.busy))
            } else if (vm.status != 0) {
                Text(stringResource(vm.status), color = if (vm.status == R.string.cutout_saved)
                    MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)
            }
            if (vm.retry && ready) {
                vm.diagnostic?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                Button(onClick = { vm.retryRemoval() }) { Text(stringResource(R.string.cutout_retry)) }
            }
            if (cut != null) {
                val (w,h) = vm.dimensions
                Button(onClick = { save.launch("Convertly-cutout.png") },
                    modifier = Modifier.fillMaxWidth(), enabled = ready && !compare) {
                    Text(stringResource(R.string.cutout_save) + "  ·  " + stringResource(R.string.cutout_size,w,h))
                }
            }
            OutlinedButton(onClick = { pick.launch(types) }, modifier = Modifier.fillMaxWidth(), enabled = ready) {
                Text(stringResource(if (cut == null) R.string.cutout_pick else R.string.cutout_change))
            }
        }
    }
}
