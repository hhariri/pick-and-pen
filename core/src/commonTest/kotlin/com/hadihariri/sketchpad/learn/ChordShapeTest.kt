package com.hadihariri.sketchpad.learn

import com.hadihariri.sketchpad.theory.Chord
import com.hadihariri.sketchpad.theory.ChordQuality
import com.hadihariri.sketchpad.theory.Note
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ChordShapeTest {
    private val a7 = Chord(Note.parse("A"), ChordQuality.DOMINANT7)

    @Test
    fun `every open shape really is its chord - with the root lowest`() {
        OpenShapes.all.forEach { shape ->
            val jobs = shape.sounding.map { it.interval }
            assertTrue(null !in jobs, "${shape.chord} ${shape.code} has a note outside the chord")
            val required = if (shape.chord.quality.seventh != null) shape.chord.intervals - Interval.FIFTH else shape.chord.intervals
            assertTrue(jobs.containsAll(required), "${shape.chord} ${shape.code} is missing a note")
            assertEquals(Interval.ROOT, shape.sounding.minBy { it.midi }.interval, "${shape.chord} ${shape.code}")
        }
    }

    @Test
    fun `recipes are written as intervals`() {
        assertEquals("R 3 5", Chord(Note.parse("C"), ChordQuality.MAJOR).formula)
        assertEquals("R b3 5", Chord(Note.parse("A"), ChordQuality.MINOR).formula)
        assertEquals("R 3 5 b7", a7.formula)
        assertEquals("R b3 5 b7", Chord(Note.parse("E"), ChordQuality.MINOR7).formula)
        assertEquals(Note.parse("G"), a7.noteFor(Interval.FLAT7))
    }

    @Test
    fun `each string of A7 knows its job`() {
        val labels = OpenShapes["A7"].sounding.map { it.interval?.label }
        // A string open = A, D2 = E, G open = G, B2 = C#, e open = E
        assertEquals(listOf("R", "5", "b7", "3", "5"), labels)
        assertEquals("X 0 2 0 2 0", OpenShapes["A7"].spaced)
    }
}
