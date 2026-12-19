package com.hadihariri.pickandpen.export

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext

/**
 * Android doesn't let apps write anywhere they like. Instead we ask the system's file picker
 * (the Storage Access Framework) to create a document; the user chooses the folder, and we get
 * back a Uri we're allowed to write to. No storage permission needed.
 */
@Composable
internal actual fun rememberPlatformFileSaver(onResult: (SaveResult) -> Unit): FileSaver {
    val context = LocalContext.current
    val latestOnResult by rememberUpdatedState(onResult)
    // The picker opens and closes asynchronously, so hold the bytes until it comes back.
    var pending by remember { mutableStateOf<ByteArray?>(null) }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("audio/midi")) { uri: Uri? ->
        val bytes = pending
        pending = null
        if (uri == null || bytes == null) {
            latestOnResult(SaveResult.Cancelled)
            return@rememberLauncherForActivityResult
        }
        runCatching {
            context.contentResolver.openOutputStream(uri)!!.use { it.write(bytes) }
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            } ?: "your file"
        }.onSuccess { name -> latestOnResult(SaveResult.Saved(name)) }
            .onFailure { latestOnResult(SaveResult.Failed(it.message ?: "Couldn't write the file")) }
    }

    return remember(launcher) {
        FileSaver { name, bytes ->
            pending = bytes
            launcher.launch(name)
        }
    }
}
