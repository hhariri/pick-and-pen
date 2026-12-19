package com.hadihariri.pickandpen.audio

import com.hadihariri.pickandpen.song.PatternEvent
import com.hadihariri.pickandpen.song.PlayStyle
import com.hadihariri.pickandpen.song.RhythmPatterns
import com.hadihariri.pickandpen.song.TICKS_PER_BAR
import com.hadihariri.pickandpen.theory.Key
import com.hadihariri.pickandpen.theory.diatonicChords
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class RhythmTest {
    @Test
    fun `every pattern fits in one bar and sits on its grid`() {
        (RhythmPatterns.all + RhythmPatterns.RING).forEach { p ->
            assertTrue(p.events.isNotEmpty(), p.id)
            p.events.forEach { e ->
                assertTrue(e.tick in 0 until TICKS_PER_BAR, "${p.id} tick ${e.tick}")
                assertEquals(0, e.tick % p.ticksPerSlot, "${p.id} tick ${e.tick} is off the grid")
                if (e is PatternEvent.Pick) assertTrue(e.strings.all { it in 0..4 }, p.id)
            }
            assertEquals(p.events.size, p.events.map { it.tick }.distinct().size, "${p.id} has two events at once")
        }
    }

    @Test
    fun `there are patterns for both styles and ids are unique`() {
        PlayStyle.entries.forEach { assertTrue(RhythmPatterns.forStyle(it).size >= 3) }
        val ids = RhythmPatterns.all.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
        RhythmPatterns.all.forEach { assertEquals(it, RhythmPatterns.byId(it.id)) }
    }

    @Test
    fun `any pattern renders a loop of the right length with sound in it`() {
        val synth = PluckSynth(sampleRate = 8_000)
        val chords = Key.major("C").diatonicChords().take(2).map { it.chord }
        RhythmPatterns.all.forEach { p ->
            val samples = LoopRenderer.render(synth, chords, tempo = 120, pattern = p)
            assertEquals(2 * 2 * 8_000, samples.size, p.id)
            assertTrue(samples.maxOf { kotlin.math.abs(it.toFloat()) } > 0f, p.id)
        }
    }
}
