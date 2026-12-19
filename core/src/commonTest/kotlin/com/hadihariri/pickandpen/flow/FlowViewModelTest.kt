package com.hadihariri.pickandpen.flow

import com.hadihariri.pickandpen.song.ChorusSuggestions
import com.hadihariri.pickandpen.song.Feel
import com.hadihariri.pickandpen.song.PlayStyle
import com.hadihariri.pickandpen.song.RhythmPatterns
import com.hadihariri.pickandpen.song.SectionType
import com.hadihariri.pickandpen.song.SongDraft
import com.hadihariri.pickandpen.song.StarterProgressions
import com.hadihariri.pickandpen.theory.Key
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class FlowViewModelTest {

    @Test
    fun `you can't move on until you pick a feel`() {
        val vm = FlowViewModel()
        assertFalse(vm.state.value.canGoNext)
        vm.next()
        assertEquals(Step.FEEL, vm.state.value.step)
    }

    @Test
    fun `picking a feel sets its key and tempo`() {
        val vm = FlowViewModel()
        vm.chooseFeel(Feel.SAD)
        val song = vm.state.value.song
        assertEquals(Feel.SAD, song.feel)
        assertEquals(Key.minor("A"), song.key)
        assertEquals(68, song.tempo)
        assertTrue(vm.state.value.canGoNext)
    }

    @Test
    fun `key and tempo can be changed after picking a feel`() {
        val vm = FlowViewModel()
        vm.chooseFeel(Feel.EPIC)
        vm.changeKey(Key.minor("B"))
        vm.changeTempo(70)
        assertEquals(Key.minor("B"), vm.state.value.song.key)
        assertEquals(70, vm.state.value.song.tempo)
    }

    @Test
    fun `tempo stays within limits`() {
        val vm = FlowViewModel()
        vm.changeTempo(5)
        assertEquals(SongDraft.MIN_TEMPO, vm.state.value.song.tempo)
        vm.changeTempo(500)
        assertEquals(SongDraft.MAX_TEMPO, vm.state.value.song.tempo)
    }

    @Test
    fun `next and back walk through the steps without falling off either end`() {
        val vm = FlowViewModel()
        vm.back()
        assertEquals(Step.FEEL, vm.state.value.step)
        vm.chooseFeel(Feel.BLUESY)
        vm.next()
        val verse = StarterProgressions.forFeel(Feel.BLUESY).first()
        vm.chooseProgression(verse)
        vm.next()
        vm.chooseChorus(ChorusSuggestions.forVerse(verse, Feel.BLUESY).first())
        vm.next()
        assertEquals(Step.RHYTHM, vm.state.value.step)
        assertFalse(vm.state.value.canGoNext)
        vm.chooseStyle(PlayStyle.STRUM)
        vm.chooseRhythm(RhythmPatterns.forStyle(PlayStyle.STRUM).first())
        assertTrue(vm.state.value.canGoNext)
        repeat(10) { vm.next() }
        assertEquals(Step.EXPORT, vm.state.value.step)
        assertFalse(vm.state.value.canGoNext)
        vm.back()
        assertEquals(Step.PLAY, vm.state.value.step)
    }

    @Test
    fun `you need a progression to leave step 2`() {
        val vm = FlowViewModel()
        vm.chooseFeel(Feel.SAD)
        vm.next()
        assertEquals(Step.PROGRESSION, vm.state.value.step)
        assertFalse(vm.state.value.canGoNext)
        vm.chooseProgression(StarterProgressions.forFeel(Feel.SAD).first())
        assertTrue(vm.state.value.canGoNext)
    }

    @Test
    fun `changing feel clears the progression - picking the same feel keeps it`() {
        val vm = FlowViewModel()
        vm.chooseFeel(Feel.SAD)
        vm.changeTempo(80)
        vm.chooseProgression(StarterProgressions.forFeel(Feel.SAD).first())
        vm.chooseFeel(Feel.SAD)
        assertEquals(80, vm.state.value.song.tempo)
        assertTrue(vm.state.value.song.progression != null)
        vm.chooseFeel(Feel.EPIC)
        assertEquals(null, vm.state.value.song.progression)
    }

    @Test
    fun `picking verse chords sets up a default layout`() {
        val vm = FlowViewModel()
        vm.chooseFeel(Feel.UPLIFTING)
        vm.chooseProgression(StarterProgressions.forFeel(Feel.UPLIFTING).first())
        assertEquals(
            listOf(SectionType.VERSE, SectionType.CHORUS, SectionType.VERSE, SectionType.CHORUS),
            vm.state.value.song.layout.map { it.type },
        )
    }

    @Test
    fun `sections can be added and moved and removed`() {
        val vm = FlowViewModel()
        vm.chooseFeel(Feel.UPLIFTING)
        vm.chooseProgression(StarterProgressions.forFeel(Feel.UPLIFTING).first())
        vm.addSection(SectionType.SOLO)
        vm.moveSection(from = 4, to = 0)
        assertEquals(SectionType.SOLO, vm.state.value.song.layout.first().type)
        vm.removeSection(vm.state.value.song.layout.first().id)
        assertEquals(4, vm.state.value.song.layout.size)
        assertEquals(setOf(0, 1, 2, 3), vm.state.value.song.layout.map { it.id }.toSet())
    }

    @Test
    fun `step 3 needs a chorus`() {
        val vm = FlowViewModel()
        vm.chooseFeel(Feel.SAD)
        val verse = StarterProgressions.forFeel(Feel.SAD).first()
        vm.chooseProgression(verse)
        vm.next(); vm.next()
        assertEquals(Step.STRUCTURE, vm.state.value.step)
        assertFalse(vm.state.value.canGoNext)
        vm.chooseChorus(ChorusSuggestions.forVerse(verse, Feel.SAD).first())
        assertTrue(vm.state.value.canGoNext)
    }

    @Test
    fun `start over clears everything`() {
        val vm = FlowViewModel()
        vm.chooseFeel(Feel.SAD)
        vm.startOver()
        assertEquals(FlowState(), vm.state.value)
    }

    @Test
    fun `switching style clears the chosen pattern`() {
        val vm = FlowViewModel()
        vm.chooseFeel(Feel.SAD)
        vm.chooseRhythm(RhythmPatterns.forStyle(PlayStyle.STRUM).first())
        assertTrue(vm.state.value.song.rhythmId != null)
        vm.chooseStyle(PlayStyle.FINGERPICK)
        assertEquals(null, vm.state.value.song.rhythmId)
    }
}
