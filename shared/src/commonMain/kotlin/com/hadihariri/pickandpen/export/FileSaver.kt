package com.hadihariri.pickandpen.export

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalInspectionMode

/** Saves bytes somewhere the user picks. Each platform shows its own "Save as" window. */
fun interface FileSaver {
    fun save(suggestedName: String, bytes: ByteArray)
}

sealed interface SaveResult {
    /** [where] is a name to show the user. [open] opens the file, where the platform can. */
    data class Saved(val where: String, val open: (() -> Unit)? = null) : SaveResult
    data object Cancelled : SaveResult
    data class Failed(val message: String) : SaveResult
}

/**
 * A [FileSaver] tied to this screen. In @Preview (inspection mode) there's no window to show a picker,
 * so previews get one that does nothing.
 */
@Composable
fun rememberFileSaver(onResult: (SaveResult) -> Unit): FileSaver =
    if (LocalInspectionMode.current) remember { FileSaver { _, _ -> } }
    else rememberPlatformFileSaver(onResult)

@Composable
internal expect fun rememberPlatformFileSaver(onResult: (SaveResult) -> Unit): FileSaver
