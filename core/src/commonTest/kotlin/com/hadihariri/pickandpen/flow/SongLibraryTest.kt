package com.hadihariri.pickandpen.flow

import com.hadihariri.pickandpen.song.Feel
import com.hadihariri.pickandpen.song.StarterProgressions
import com.hadihariri.pickandpen.storage.SongLibrary
import com.hadihariri.pickandpen.storage.SongRepository
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SongLibraryTest {
    private var clock = 1_000L
    private var ids = 0
    private fun vm() = FlowViewModel(now = { clock }, newId = { "song${ids++}" })

    private fun FlowViewModel.makeSong(feel: Feel) {
        createSong()
        chooseFeel(feel)
        chooseProgression(StarterProgressions.forFeel(feel).first())
    }

    @Test
    fun `a new song joins the list once you pick something`() {
        val vm = vm()
        vm.createSong()
        assertTrue(vm.library.value.songs.isEmpty())
        vm.chooseFeel(Feel.SAD)
        val songs = vm.library.value.songs
        assertEquals(1, songs.size)
        assertEquals(songs.single().id, vm.library.value.currentId)
        assertEquals("Untitled in A minor", songs.single().displayName)
        assertEquals(vm.state.value, songs.single().state)
    }

    @Test
    fun `changes go to the open song and bump its time`() {
        val vm = vm()
        vm.makeSong(Feel.SAD)
        vm.makeSong(Feel.EPIC)
        val (epic, sad) = vm.library.value.songs
        clock = 5_000
        vm.openSong(sad.id)
        assertEquals(Feel.SAD, vm.state.value.song.feel)
        vm.changeTempo(100)
        assertEquals(100, vm.library.value.song(sad.id)!!.state.song.tempo)
        assertEquals(5_000, vm.library.value.song(sad.id)!!.updatedAt)
        assertEquals(epic, vm.library.value.song(epic.id))
    }

    @Test
    fun `rename and copy`() {
        val vm = vm()
        vm.makeSong(Feel.BLUESY)
        val id = vm.library.value.songs.single().id
        vm.renameSong(id, "  Rainy day  ")
        assertEquals("Rainy day", vm.library.value.song(id)!!.displayName)
        val copyId = vm.copySong(id)!!
        val copy = vm.library.value.song(copyId)!!
        assertEquals("Rainy day (copy)", copy.name)
        assertEquals(vm.library.value.song(id)!!.state, copy.state)
        assertEquals(id, vm.library.value.currentId)
        assertEquals(listOf(id, copyId), vm.library.value.songs.map { it.id })
    }

    @Test
    fun `delete can be undone`() {
        val vm = vm()
        vm.makeSong(Feel.SAD)
        vm.makeSong(Feel.EPIC)
        vm.makeSong(Feel.UPLIFTING)
        val before = vm.library.value
        val middle = before.songs[1]
        vm.deleteSong(middle.id)
        assertEquals(2, vm.library.value.songs.size)
        assertEquals(middle, vm.lastDeleted.value)
        assertTrue(vm.restoreDeleted())
        assertEquals(before, vm.library.value)
        assertNull(vm.lastDeleted.value)
        assertFalse(vm.restoreDeleted())
    }

    @Test
    fun `deleting the open song closes it, and undo opens it again`() {
        val vm = vm()
        vm.makeSong(Feel.SAD)
        val song = vm.library.value.current!!
        vm.deleteSong(song.id)
        assertNull(vm.library.value.currentId)
        assertEquals(FlowState(), vm.state.value)
        vm.restoreDeleted()
        assertEquals(song.id, vm.library.value.currentId)
        assertEquals(song.state, vm.state.value)
    }

    @Test
    fun `only the last delete can be undone`() {
        val vm = vm()
        vm.makeSong(Feel.SAD)
        vm.makeSong(Feel.EPIC)
        val (a, b) = vm.library.value.songs
        vm.deleteSong(a.id)
        vm.deleteSong(b.id)
        vm.restoreDeleted()
        assertEquals(listOf(b.id), vm.library.value.songs.map { it.id })
    }

    @Test
    fun `the old single song migrates into a list of one`() {
        val vm = vm()
        vm.chooseFeel(Feel.EPIC)
        val library = SongRepository.migrate(vm.state.value, now = 5_000)
        assertEquals(1, library.songs.size)
        assertEquals("Untitled in ${Feel.EPIC.key.name}", library.songs.single().name)
        assertEquals(5_000, library.songs.single().updatedAt)
        assertEquals(library.songs.single().id, library.currentId)
    }

    @Test
    fun `an old song that was never started doesn't move over`() {
        assertEquals(SongLibrary(), SongRepository.migrate(FlowState(), now = 5_000))
    }
}

class SongSummaryTest {
    private val day = 24 * 60 * 60 * 1000L

    @Test
    fun `when it was edited`() {
        val t = 1000 * day
        assertEquals("today", SongSummary.whenEdited(t, t + day - 1))
        assertEquals("yesterday", SongSummary.whenEdited(t, t + day))
        assertEquals("3 days ago", SongSummary.whenEdited(t, t + 3 * day))
        assertEquals("2 weeks ago", SongSummary.whenEdited(t, t + 15 * day))
        assertEquals("earlier", SongSummary.whenEdited(0, t))
    }

    @Test
    fun `a loop and a song read differently`() {
        val t = 1000 * day
        val vm = FlowViewModel(now = { t })
        vm.chooseFeel(Feel.SAD)
        val verse = StarterProgressions.forFeel(Feel.SAD).first()
        vm.chooseProgression(verse)
        vm.changeTempo(70)
        val loop = vm.library.value.current!!
        assertEquals("Sad · Am F C G · 70 BPM", SongSummary.detail(loop))
        assertEquals("Loop · landing on the chord · today", SongSummary.status(loop, t))
        vm.chooseChorus(com.hadihariri.pickandpen.song.ChorusSuggestions.forVerse(verse, Feel.SAD).first())
        assertEquals("Song · 2 parts · 16 bars · yesterday", SongSummary.status(vm.library.value.current!!, t + day))
    }
}
