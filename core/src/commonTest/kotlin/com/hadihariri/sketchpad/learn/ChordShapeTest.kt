package com.hadihariri.sketchpad.learn

import com.hadihariri.sketchpad.theory.Chord
import com.hadihariri.sketchpad.theory.ChordQuality
import com.hadihariri.sketchpad.theory.Note
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class ChordShapeTest {
    private val a7 = Chord(Note.parse("A"), ChordQuality.DOMINANT7)

    @Test
    fun `every open shape really is its chord`() {
        OpenShapes.all.forEach { shape ->
            assertEquals(ChordCheck.Correct, ChordCheck.of(shape.chord, shape.frets), "${shape.chord} ${shape.code}")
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
    fun `any fingering with the right notes counts`() {
        // A7 with the G on the high e string instead of the open G string.
        assertEquals(ChordCheck.Correct, ChordCheck.of(a7, ChordShape.parse(a7, "x02223").frets))
    }

    @Test
    fun `checks explain what's wrong without giving it away`() {
        assertEquals(ChordCheck.Missing(listOf(Interval.FLAT7)), ChordCheck.of(a7, OpenShapes["A"].frets))
        val wrong = ChordCheck.of(a7, ChordShape.parse(a7, "x02120").frets)
        assertIs<ChordCheck.WrongNotes>(wrong)
        assertEquals(listOf(3), wrong.strings)
        // Low E open under an A7: right notes, wrong bass.
        assertEquals(ChordCheck.RootNotLowest, ChordCheck.of(a7, ChordShape.parse(a7, "002020").frets))
        assertEquals(ChordCheck.TooFewStrings, ChordCheck.of(a7, ChordShape.parse(a7, "xxxx20").frets))
        assertTrue(ChordCheck.RootNotLowest.message(a7).contains("A"))
    }
}
