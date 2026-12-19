package com.hadihariri.pickandpen.export

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import org.khronos.webgl.Uint8Array
import org.khronos.webgl.set

/** In the browser, "save" means an ordinary download, which lands in the Downloads folder (or Files on iPhone). */
@Composable
internal actual fun rememberPlatformFileSaver(onResult: (SaveResult) -> Unit): FileSaver {
    val latestOnResult by rememberUpdatedState(onResult)
    return remember {
        FileSaver { name, bytes ->
            val data = Uint8Array(bytes.size)
            for (i in bytes.indices) data[i] = bytes[i]
            download(data, name)
            latestOnResult(SaveResult.Saved("your downloads, as $name"))
        }
    }
}

/** Wrap the bytes in a Blob, point a hidden link at it, and click the link. That's how web pages save files. */
private fun download(data: Uint8Array, name: String): Unit = js("""{
    const url = URL.createObjectURL(new Blob([data], { type: 'audio/midi' }));
    const link = document.createElement('a');
    link.href = url;
    link.download = name;
    document.body.appendChild(link);
    link.click();
    link.remove();
    setTimeout(() => URL.revokeObjectURL(url), 10000);
}""")
