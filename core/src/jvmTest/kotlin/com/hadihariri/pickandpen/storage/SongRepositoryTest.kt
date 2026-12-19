package com.hadihariri.pickandpen.storage

import com.hadihariri.pickandpen.song.ChorusSuggestions
import com.hadihariri.pickandpen.song.Feel
import com.hadihariri.pickandpen.song.StarterProgressions
import com.hadihariri.pickandpen.flow.FlowViewModel
import com.hadihariri.pickandpen.flow.Step
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SongRepositoryTest {
    private fun tempStorage() = AppStorage.create(
        File.createTempFile("song-test", ".preferences_pb").apply { delete(); deleteOnExit() }.absolutePath,
    )

    @Test
    fun `nothing saved yet`() = runBlocking {
        assertNull(tempStorage().songs.load())
    }

    @Test
    fun `a song survives a round trip`() = runBlocking {
        val storage = tempStorage()
        val vm = FlowViewModel()
        vm.chooseFeel(Feel.EPIC)
        val verse = StarterProgressions.forFeel(Feel.EPIC)[1]
        vm.chooseProgression(verse)
        vm.next(); vm.next()
        vm.chooseChorus(ChorusSuggestions.forVerse(verse, Feel.EPIC).first())

        storage.songs.save(vm.state.value)
        assertEquals(vm.state.value, storage.songs.load())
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
    }
}
