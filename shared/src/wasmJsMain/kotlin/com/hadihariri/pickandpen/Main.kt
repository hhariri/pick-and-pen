package com.hadihariri.pickandpen

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.ComposeViewport
import androidx.datastore.core.okio.WebLocalStorage
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.PreferencesSerializer
import com.hadihariri.pickandpen.audio.unlockAudioOnFirstTouch
import com.hadihariri.pickandpen.storage.AppStorage
import com.hadihariri.pickandpen.ui.App
import kotlinx.browser.document

/**
 * The web version: the same App(), drawn into the page. Settings and your song are kept in the
 * browser's local storage, so they're still there next time you open the page (in the same browser).
 */
@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    unlockAudioOnFirstTouch()
    val dataStore = PreferenceDataStoreFactory.create(
        // Keeps its old name on purpose, so what the browser saved before the rename is still found.
        storage = WebLocalStorage(PreferencesSerializer, "song-sketchpad"),
    )
    ComposeViewport(document.body!!) {
        App(AppStorage(dataStore))
    }
}
