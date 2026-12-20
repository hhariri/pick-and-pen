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
    fun `the guided steps are feel, chords, rhythm, then your loop`() {
        val vm = FlowViewModel()
        vm.back()
        assertEquals(Step.FEEL, vm.state.value.step)
        vm.chooseFeel(Feel.BLUESY)
        assertEquals("Next: pick your chords", vm.state.value.nextLabel)
        vm.next()
        vm.chooseProgression(StarterProgressions.forFeel(Feel.BLUESY).first())
        vm.next()
        assertEquals(Step.RHYTHM, vm.state.value.step)
        assertFalse(vm.state.value.canGoNext)
        vm.chooseStyle(PlayStyle.STRUM)
        vm.chooseRhythm(RhythmPatterns.forStyle(PlayStyle.STRUM).first())
        assertTrue(vm.state.value.canGoNext)
        vm.next()
        assertEquals(Step.LOOP, vm.state.value.step)
        assertEquals(4, vm.state.value.totalSteps)
        assertEquals(null, vm.state.value.nextLabel) // the loop grows into a song with its own button
        repeat(10) { vm.next() }
        assertEquals(Step.EXPORT, vm.state.value.step)
        assertFalse(vm.state.value.canGoNext)
        vm.back()
        assertEquals(Step.PLAY_SONG, vm.state.value.step)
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
    fun `picking verse chords makes a loop - one verse going round`() {
        val vm = FlowViewModel()
        vm.chooseFeel(Feel.UPLIFTING)
        val verse = StarterProgressions.forFeel(Feel.UPLIFTING).first()
        vm.chooseProgression(verse)
        val song = vm.state.value.song
        assertEquals(listOf(SectionType.VERSE), song.layout.map { it.type })
        assertEquals(verse, song.loop?.progression)
        assertEquals(null, song.chorus)
    }

    @Test
    fun `picking a chorus for a loop gives verse chorus verse chorus`() {
        val vm = FlowViewModel()
        vm.chooseFeel(Feel.SAD)
        val verse = StarterProgressions.forFeel(Feel.SAD).first()
        vm.chooseProgression(verse)
        val chorus = ChorusSuggestions.forVerse(verse, Feel.SAD).first()
        vm.chooseChorus(chorus)
        assertEquals(SongDraft.DEFAULT_LAYOUT, vm.state.value.song.layout.map { it.type })
        assertEquals(chorus, vm.state.value.song.chorus)
        assertEquals(verse.bars.size * 2 + chorus.bars.size * 2, vm.state.value.song.allChords().size)
    }

    @Test
    fun `sections can be added and moved and removed`() {
        val vm = FlowViewModel()
        vm.chooseFeel(Feel.UPLIFTING)
        vm.chooseProgression(StarterProgressions.forFeel(Feel.UPLIFTING).first())
        vm.addSection(SectionType.SOLO)
        vm.addSection(SectionType.VERSE)
        vm.moveSection(from = 1, to = 0)
        assertEquals(listOf(SectionType.SOLO, SectionType.VERSE, SectionType.VERSE), vm.state.value.song.layout.map { it.type })
        vm.removeSection(vm.state.value.song.layout.first().id)
        assertEquals(2, vm.state.value.song.layout.size)
        assertEquals(2, vm.state.value.song.layout.map { it.id }.toSet().size)
        // Nothing plays the solo any more, so its part goes too.
        assertEquals(listOf(SectionType.VERSE), vm.state.value.song.parts.map { it.type })
    }

    @Test
    fun `no chorus needed to play the song - bug 24`() {
        val vm = FlowViewModel()
        vm.chooseFeel(Feel.SAD)
        val verse = StarterProgressions.forFeel(Feel.SAD).first()
        vm.chooseProgression(verse)
        vm.goTo(Step.SONG)
        assertTrue(vm.state.value.canGoNext)
        vm.next()
        assertEquals(Step.PLAY_SONG, vm.state.value.step)
        assertTrue(vm.state.value.song.parts.none { it.type == SectionType.CHORUS })
    }

    @Test
    fun `changing the loop chords keeps how many times it goes round`() {
        val vm = FlowViewModel()
        vm.chooseFeel(Feel.BLUESY)
        val (twelve, _, eight) = StarterProgressions.forFeel(Feel.BLUESY)
        vm.chooseProgression(eight)
        val loopId = vm.state.value.song.loop!!.id
        vm.setPartBars(loopId, 16)
        vm.chooseProgression(twelve)
        assertEquals(24, vm.state.value.song.loop!!.bars)
    }

    @Test
    fun `lengths only change in whole rounds`() {
        val vm = FlowViewModel()
        vm.chooseFeel(Feel.SAD)
        vm.chooseProgression(StarterProgressions.forFeel(Feel.SAD).first()) // four chords
        val loop = vm.state.value.song.loop!!
        vm.setPartBars(loop.id, 6)
        assertEquals(4, vm.state.value.song.loop!!.bars)
        vm.setPartBars(loop.id, 8)
        assertEquals(8, vm.state.value.song.loop!!.bars)
        val key = vm.state.value.song.order.first().key
        vm.setBlockBars(key, 10)
        assertEquals(null, vm.state.value.song.order.first().barsOverride)
        vm.setBlockBars(key, 16)
        assertEquals(listOf(16), vm.state.value.song.barsPerSection())
        vm.setBlockBars(key, null)
        assertEquals(listOf(8), vm.state.value.song.barsPerSection())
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
