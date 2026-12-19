package com.hadihariri.pickandpen

import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.hadihariri.pickandpen.storage.AppStorage
import com.hadihariri.pickandpen.ui.App
import java.io.File

/** Desktop version: the same App(), in a window. Quick to run on the Mac without the emulator. */
fun main() {
    // Keeps its old name on purpose, so songs and settings saved before the rename are still found.
    val folder = File(System.getProperty("user.home"), ".song-sketchpad").apply { mkdirs() }
    val storage = AppStorage.create(File(folder, AppStorage.FILE_NAME).absolutePath)

    application {
        Window(
            onCloseRequest = ::exitApplication,
            title = "Pick & Pen",
            state = rememberWindowState(width = 420.dp, height = 860.dp),
        ) {
            App(storage)
        }
    }
}
