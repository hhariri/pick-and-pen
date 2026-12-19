package com.hadihariri.pickandpen.export

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import java.awt.Desktop
import java.awt.FileDialog
import java.awt.Frame
import java.io.File

/** On desktop, the usual Save window (the native one on macOS), starting in Downloads. */
@Composable
internal actual fun rememberPlatformFileSaver(onResult: (SaveResult) -> Unit): FileSaver {
    val latestOnResult by rememberUpdatedState(onResult)
    return remember {
        FileSaver { name, bytes ->
            val dialog = FileDialog(null as Frame?, "Save MIDI file", FileDialog.SAVE).apply {
                File(System.getProperty("user.home"), "Downloads").takeIf { it.isDirectory }?.let { directory = it.path }
                file = name
                isVisible = true // waits here until the window closes
            }
            val chosen = dialog.file
            if (chosen == null) {
                latestOnResult(SaveResult.Cancelled)
                return@FileSaver
            }
            val target = File(dialog.directory, if (chosen.endsWith(".mid")) chosen else "$chosen.mid")
            runCatching { target.writeBytes(bytes) }
                .onSuccess {
                    // Opens the file in whatever app the computer uses for MIDI (often GarageBand on a Mac).
                    val open = if (Desktop.isDesktopSupported()) ({ Desktop.getDesktop().open(target) }) else null
                    latestOnResult(SaveResult.Saved(target.path, open))
                }
                .onFailure { latestOnResult(SaveResult.Failed(it.message ?: "Couldn't write the file")) }
        }
    }
}
