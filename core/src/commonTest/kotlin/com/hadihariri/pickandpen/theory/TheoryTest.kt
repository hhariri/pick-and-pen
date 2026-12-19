package com.hadihariri.pickandpen.theory

import kotlin.test.Test
import kotlin.test.assertEquals

class TheoryTest {

    private fun Key.chordSymbols() = diatonicChords().map { it.chord.symbol }
    private fun Key.numerals() = diatonicChords().map { it.numeral }

    @Test
    fun `C major scale has no sharps or flats`() {
        assertEquals("C D E F G A B", Key.major("C").scale.joinToString(" "))
    }

    @Test
    fun `D major is spelled with sharps - not flats`() {
        assertEquals("D E F# G A B C#", Key.major("D").scale.joinToString(" "))
    }

    @Test
    fun `F major has a Bb`() {
        assertEquals("F G A Bb C D E", Key.major("F").scale.joinToString(" "))
    }

    @Test
    fun `F sharp major needs an E sharp`() {
        assertEquals("F# G# A# B C# D# E#", Key.major("F#").scale.joinToString(" "))
    }

    @Test
    fun `B minor natural scale`() {
        assertEquals("B C# D E F# G A", Key.minor("B").scale.joinToString(" "))
    }

    @Test
    fun `major key chords follow I ii iii IV V vi vii°`() {
        assertEquals(listOf("I", "ii", "iii", "IV", "V", "vi", "vii°"), Key.major("G").numerals())
        assertEquals(listOf("G", "Am", "Bm", "C", "D", "Em", "F#dim"), Key.major("G").chordSymbols())
    }

    @Test
    fun `minor key chords follow i ii° III iv v VI VII`() {
        assertEquals(listOf("i", "ii°", "III", "iv", "v", "VI", "VII"), Key.minor("B").numerals())
        assertEquals(listOf("Bm", "C#dim", "D", "Em", "F#m", "G", "A"), Key.minor("B").chordSymbols())
    }

    @Test
    fun `E minor chords for the acoustic piece`() {
        assertEquals(listOf("Em", "F#dim", "G", "Am", "Bm", "C", "D"), Key.minor("E").chordSymbols())
    }

    @Test
    fun `relative keys`() {
        assertEquals(Key.minor("B"), Key.major("D").relativeMinor)
        assertEquals(Key.major("D"), Key.minor("B").relativeMajor)
        assertEquals(Key.minor("Bb"), Key.major("Db").relativeMinor)
    }

    @Test
    fun `key signatures count sharps and flats`() {
        assertEquals(0, Key.major("C").signature)
        assertEquals(2, Key.major("D").signature)
        assertEquals(-3, Key.major("Eb").signature)
        assertEquals(2, Key.minor("B").signature)
    }

    @Test
    fun `each step clockwise adds a sharp or removes a flat`() {
        CircleOfFifths.majorKeys.zipWithNext().forEach { (a, b) ->
            val diff = (b.signature - a.signature).mod(12)
            assertEquals(1, diff, "$a to $b")
        }
    }

    @Test
    fun `minor ring matches relative minors`() {
        assertEquals(
            "Am Em Bm F#m C#m G#m D#m Bbm Fm Cm Gm Dm",
            CircleOfFifths.minorKeys.joinToString(" ") { it.tonic.name + "m" },
        )
    }

    @Test
    fun `B minor sits with D major and its neighbours hold six of its chords`() {
        val key = Key.minor("B")
        assertEquals(2, CircleOfFifths.positionOf(key))
        val neighbours = CircleOfFifths.neighbourhood(key)
        val onCircle = neighbours.flatMap {
            listOf(CircleOfFifths.majorKeys[it].tonic.name, CircleOfFifths.minorKeys[it].tonic.name + "m")
        }.toSet()
        val chords = key.chordSymbols().toSet()
        assertEquals(chords - "C#dim", onCircle)
    }

    @Test
    fun `chord tones are spelled from the root`() {
        assertEquals("B D F#", Chord(Note.parse("B"), ChordQuality.MINOR).notes.joinToString(" "))
        assertEquals("Eb G Bb", Chord(Note.parse("Eb"), ChordQuality.MAJOR).notes.joinToString(" "))
        assertEquals("F# A C", Chord(Note.parse("F#"), ChordQuality.DIMINISHED).notes.joinToString(" "))
    }

    @Test
    fun `voicings sit in guitar range with the root in the bass`() {
        assertEquals(listOf(40, 47, 52, 55, 59), Chord(Note.parse("E"), ChordQuality.MINOR).voicing)
        assertEquals(listOf(47, 54, 59, 62, 66), Chord(Note.parse("B"), ChordQuality.MINOR).voicing)
        assertEquals(listOf(50, 57, 62, 66, 69), Chord(Note.parse("D"), ChordQuality.MAJOR).voicing)
    }
}
