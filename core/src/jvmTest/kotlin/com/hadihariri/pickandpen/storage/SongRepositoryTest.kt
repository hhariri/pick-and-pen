package com.hadihariri.pickandpen.storage

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.hadihariri.pickandpen.flow.FlowState
import com.hadihariri.pickandpen.flow.FlowViewModel
import com.hadihariri.pickandpen.flow.Step
import com.hadihariri.pickandpen.song.ChorusSuggestions
import com.hadihariri.pickandpen.song.Feel
import com.hadihariri.pickandpen.song.SectionType
import com.hadihariri.pickandpen.song.StarterProgressions
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import okio.Path.Companion.toPath
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SongRepositoryTest {
    private fun tempFile() = File.createTempFile("song-test", ".preferences_pb").apply { delete(); deleteOnExit() }.absolutePath

    private fun tempStorage() = AppStorage.create(tempFile())

    @Test
    fun `nothing saved yet`() = runBlocking {
        val storage = tempStorage()
        assertNull(storage.songs.load())
        assertTrue(storage.songs.loadLibrary().songs.isEmpty())
    }

    @Test
    fun `a library survives a round trip`() = runBlocking {
        val storage = tempStorage()
        val vm = FlowViewModel()
        vm.chooseFeel(Feel.EPIC)
        val verse = StarterProgressions.forFeel(Feel.EPIC)[1]
        vm.chooseProgression(verse)
        vm.chooseChorus(ChorusSuggestions.forVerse(verse, Feel.EPIC).first())
        vm.createSong()
        vm.chooseFeel(Feel.SAD)

        storage.songs.saveLibrary(vm.library.value)
        assertEquals(vm.library.value, storage.songs.loadLibrary())
        assertEquals(2, storage.songs.loadLibrary().songs.size)
    }

    @Test
    fun `the old single song moves into the library`() = runBlocking {
        val dataStore = PreferenceDataStoreFactory.createWithPath(produceFile = { tempFile().toPath() })
        val vm = FlowViewModel()
        vm.chooseFeel(Feel.SAD)
        vm.chooseProgression(StarterProgressions.forFeel(Feel.SAD).first())
        // The old format: verse chords, chorus chords and a layout, written straight under the old key.
        val verse = StarterProgressions.forFeel(Feel.SAD).first()
        val old = """{"step":"STRUCTURE","song":{"feel":"SAD","key":${SongRepository.json.encodeToString(com.hadihariri.pickandpen.theory.Key.serializer(), Feel.SAD.key)},
            "progression":${SongRepository.json.encodeToString(com.hadihariri.pickandpen.song.Progression.serializer(), verse)},
            "layout":[{"id":0,"type":"VERSE"},{"id":1,"type":"SOLO"}]}}"""
        SongRepository.writeOldFormat(dataStore, old)

        val repo = SongRepository(dataStore)
        val library = repo.loadLibrary()
        val song = library.songs.single()
        assertEquals("Untitled in A minor", song.name)
        assertEquals(song.id, library.currentId)
        assertEquals(Step.RHYTHM, song.state.step) // the old "build the song" step maps to the next step that still exists
        assertEquals(listOf(SectionType.VERSE, SectionType.SOLO), song.state.song.layout.map { it.type })

        // Once saved in the new format, it stays a list of one.
        repo.saveLibrary(library)
        assertEquals(library, repo.loadLibrary())
    }

    @Test
    fun `the view model saves as you go and picks up where you left off`() = runBlocking {
        val storage = tempStorage()
        val first = FlowViewModel(storage.songs)
        delay(200) // let it finish loading (nothing there yet)
        first.chooseFeel(Feel.SAD)
        first.next()
        withTimeout(5_000) { while (storage.songs.load()?.step != Step.PROGRESSION) delay(50) }

        val second = FlowViewModel(storage.songs)
        withTimeout(5_000) { while (second.state.value.step != Step.PROGRESSION) delay(50) }
        assertEquals(Feel.SAD, second.state.value.song.feel)
        assertEquals(1, second.library.value.songs.size)
    }
}
