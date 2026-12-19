package com.hadihariri.pickandpen.learn

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class DistanceTest {
    @Test
    fun `distances have names`() {
        assertEquals("3", Distance.label(4))
        assertEquals("b3", Distance.label(3))
        assertEquals("5", Distance.label(7))
        assertEquals("b7", Distance.label(10))
        assertEquals("8", Distance.label(12))
        assertEquals("a major third", Distance.name(4))
        assertEquals("an octave", Distance.name(12))
    }

    @Test
    fun `the 5th fret of a string is the next open string - except G to B`() {
        for (s in 0..4) {
            val gap = Tuning.gapToNext(s)
            assertEquals(Tuning.midi(s + 1, 0), Tuning.midi(s, gap))
            assertEquals(if (s == 3) 4 else 5, gap)
        }
    }

    @Test
    fun `intervals across strings`() {
        // Root A on the low E, 5th fret.
        assertEquals(7, Tuning.across(0, 5, 7, 1)) // the 5: next string, 2 frets on
        assertEquals(4, Tuning.across(0, 5, 4, 1)) // the 3: next string, 1 fret back
        assertEquals(3, Tuning.across(0, 5, 3, 1)) // the b3: next string, 2 frets back
        assertEquals(5, Tuning.across(0, 5, 10, 2)) // the b7: two strings over, same fret
        assertEquals(7, Tuning.across(0, 5, 12, 2)) // the octave: two strings over, 2 frets on
        // Crossing G to B shifts things a fret.
        assertEquals(8, Tuning.across(3, 5, 7, 1))
        assertNull(Tuning.across(0, 1, 3, 1))
    }

    @Test
    fun `whatever you hold gets named`() {
        assertEquals("A minor", ChordNamer.name(listOf(45, 52, 57, 60, 64))?.name)
        assertEquals("E major", ChordNamer.name(OpenShapes["E"].midi)?.name)
        assertEquals("E7", ChordNamer.name(OpenShapes["E7"].midi)?.name)
        assertEquals(listOf("R", "3", "5", "b7"), ChordNamer.name(OpenShapes["A7"].midi)?.recipe)
        // Not a chord we've learned: still described, just not named.
        val sus = ChordNamer.name(listOf(45, 52, 57, 59, 64))!!
        assertNull(sus.name)
        assertEquals(listOf("R", "2", "5"), sus.recipe)
    }
}
