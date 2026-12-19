package com.hadihariri.pickandpen.learn

import com.hadihariri.pickandpen.theory.Chord
import com.hadihariri.pickandpen.theory.ChordQuality
import com.hadihariri.pickandpen.theory.Note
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

    @Test
    fun `a full barre covers every string at the lowest fret`() {
        val a = Chord(Note.parse("A"), ChordQuality.MAJOR)
        assertEquals(listOf(ChordShape.Barre(5, 0, 5)), ChordShape(a, listOf(5, 7, 7, 6, 5, 5)).barres)
    }

    @Test
    fun `three strings at one higher fret are a second barre`() {
        val a = Chord(Note.parse("A"), ChordQuality.MAJOR)
        assertEquals(
            listOf(ChordShape.Barre(12, 1, 5), ChordShape.Barre(14, 2, 4)),
            ChordShape(a, listOf(null, 12, 14, 14, 14, 12)).barres,
        )
    }

    @Test
    fun `open shapes have no barre`() {
        OpenShapes.all.forEach { assertEquals(emptyList(), it.barres, "${it.chord} ${it.code}") }
    }
}
