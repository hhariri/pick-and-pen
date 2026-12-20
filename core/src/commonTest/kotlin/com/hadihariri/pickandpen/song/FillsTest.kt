package com.hadihariri.pickandpen.song

import com.hadihariri.pickandpen.theory.ScaleChoice
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class FillsTest {
    @Test
    fun `a fill is three scale notes stepping up to a note of the next chord`() {
        for (feel in Feel.entries) {
            val key = feel.key
            val chords = StarterProgressions.forFeel(feel).first().chordsIn(key)
            for (next in chords) {
                val fill = Fills.example(key, ScaleChoice.PENTATONIC, next)
                assertEquals(3, fill.size, "$feel into ${next.symbol}")
                assertTrue(next.notes.any { it.pitchClass == fill.last().note.pitchClass }, "$feel ends on ${next.symbol}")
                assertTrue(fill.zipWithNext().all { (a, b) -> b.midi > a.midi && b.midi - a.midi <= 5 }, "$feel steps up")
                val box = Fills.box(key, ScaleChoice.PENTATONIC)
                assertTrue(fill.all { it in box }, "$feel stays in one hand position")
            }
        }
    }
}
