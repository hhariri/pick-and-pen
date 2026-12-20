package com.hadihariri.pickandpen.ios

import com.hadihariri.pickandpen.learn.Progress

import com.hadihariri.pickandpen.audio.ChordSound
import com.hadihariri.pickandpen.audio.LoopInfo
import com.hadihariri.pickandpen.audio.SampleFiles
import com.hadihariri.pickandpen.flow.FlowState
import com.hadihariri.pickandpen.flow.FlowViewModel
import com.hadihariri.pickandpen.settings.Settings
import com.hadihariri.pickandpen.storage.SavedSong
import com.hadihariri.pickandpen.storage.SongLibrary
import com.hadihariri.pickandpen.settings.SettingsViewModel
import com.hadihariri.pickandpen.storage.AppStorage
import kotlinx.cinterop.ByteVar
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.readBytes
import kotlinx.cinterop.reinterpret
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import platform.Foundation.NSBundle
import platform.Foundation.NSData
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSUserDomainMask
import platform.Foundation.dataWithContentsOfFile

/**
 * Everything the SwiftUI app needs from Kotlin, in one object. Swift makes one of these when the app
 * starts (see AppModel.swift) and keeps it for as long as the app runs.
 *
 * It holds the same pieces the Compose app uses: the flow's view model (the song and which step you're on),
 * the settings, and the sound. Swift calls the view models' functions directly, for example
 * `app.flow.chooseFeel(feel: .sad)`, and hears about changes through the watch functions below.
 *
 * Why the watch functions? Kotlin's StateFlow doesn't mean anything to Swift. So we collect each
 * flow here, on the main thread, and call a plain Swift closure with every new value.
 */
class PickAndPenApp {
    private val scope = MainScope()

    private val storage = AppStorage.create("${documentsFolder()}/${AppStorage.FILE_NAME}")

    val sound = ChordSound(BundleSampleFiles)
    val flow = FlowViewModel(storage.songs)
    val settings = SettingsViewModel(storage.settings)

    init {
        // Load whichever guitar is picked in Settings, now and whenever it changes.
        scope.launch { settings.settings.collect { sound.useGuitar(it.guitarSound); sound.pace = it.playbackSpeed } }
    }

    /** The flow's state right now: which step, and the song so far. */
    fun currentFlow(): FlowState = flow.state.value

    fun currentSettings(): Settings = settings.settings.value

    /** Calls [onChange] with the flow's state now, and again after every change. */
    fun watchFlow(onChange: (FlowState) -> Unit): Watching = watch(flow.state, onChange)

    fun watchSettings(onChange: (Settings) -> Unit): Watching = watch(settings.settings, onChange)

    fun currentLibrary(): SongLibrary = flow.library.value

    /** Your songs and which one is open, now and after every change. */
    fun watchLibrary(onChange: (SongLibrary) -> Unit): Watching = watch(flow.library, onChange)

    /** The song you just deleted, while Undo can still bring it back; null otherwise. */
    fun watchLastDeleted(onChange: (SavedSong?) -> Unit): Watching = watch(flow.lastDeleted, onChange)

    /** What's looping (null when nothing is), so screens can light up the bar that's playing. */
    fun watchLoop(onChange: (LoopInfo?) -> Unit): Watching = watch(sound.looping, onChange)

    /** The ids of the lessons you've finished, now and after every change. Home uses it to pick what's next. */
    fun watchDone(onChange: (Set<String>) -> Unit): Watching = watch(storage.learning.done, onChange)

    /** Which lessons you've finished and the page you were on in each, now and after every change. */
    fun watchProgress(onChange: (Progress) -> Unit): Watching = watch(storage.learning.progress, onChange)

    /** Remembers you're on [page] of [lessonId], so Home's "Continue" can bring you back. */
    fun reachPage(lessonId: String, page: Int) {
        scope.launch { storage.learning.reachPage(lessonId, page) }
    }

    /** Remembers that you finished a lesson. */
    fun markDone(lessonId: String) {
        scope.launch { storage.learning.markDone(lessonId) }
    }

    private fun <T> watch(source: Flow<T>, onChange: (T) -> Unit) =
        Watching(scope.launch { source.collect { onChange(it) } })
}

/** A running watch. Call [stop] when you no longer need updates. */
class Watching internal constructor(private val job: Job) {
    fun stop() = job.cancel()
}

/**
 * The guitar samples, read from inside the app bundle. The Xcode build copies them there
 * (see the "Compile Kotlin" build phase) from the same folder the Compose apps use.
 */
@OptIn(ExperimentalForeignApi::class)
private object BundleSampleFiles : SampleFiles {
    override suspend fun read(path: String): ByteArray {
        val file = "${NSBundle.mainBundle.resourcePath}/$path"
        val data = NSData.dataWithContentsOfFile(file) ?: error("Missing sample file $file")
        return data.toByteArray()
    }
}

@OptIn(ExperimentalForeignApi::class)
internal fun NSData.toByteArray(): ByteArray {
    val size = length.toInt()
    return bytes?.reinterpret<ByteVar>()?.readBytes(size) ?: ByteArray(0)
}

/** The app's Documents folder: private to the app, and kept between launches. */
@OptIn(ExperimentalForeignApi::class)
private fun documentsFolder(): String =
    NSFileManager.defaultManager.URLForDirectory(
        NSDocumentDirectory, NSUserDomainMask, appropriateForURL = null, create = true, error = null,
    )?.path ?: error("No Documents folder")
