package com.convertly.app

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast

fun toast(context: Context, message: Int) = Toast.makeText(context, message, Toast.LENGTH_SHORT).show()

fun openOrShare(context: Context, uri: Uri, share: Boolean) {
    runCatching {
        checkNotNull(context.contentResolver.openInputStream(uri)).close() // missing or revoked
        val mime = context.contentResolver.getType(uri) ?: "application/pdf"
        val intent = if (share) Intent(Intent.ACTION_SEND).setType(mime).putExtra(Intent.EXTRA_STREAM, uri)
            else Intent(Intent.ACTION_VIEW).setDataAndType(uri, mime)
        intent.clipData = ClipData.newRawUri(null, uri)
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        context.startActivity(if (share) Intent.createChooser(intent, null) else intent)
    }.onFailure { toast(context, R.string.cannot_open) }
}
