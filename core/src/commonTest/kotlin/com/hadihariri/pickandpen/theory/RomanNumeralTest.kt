package com.hadihariri.pickandpen.theory

import com.hadihariri.pickandpen.song.Feel
import com.hadihariri.pickandpen.song.StarterProgressions
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class RomanNumeralTest {
    private fun chords(key: Key, vararg numerals: String) =
        numerals.joinToString(" ") { RomanNumeral.parse(it).chordIn(key).symbol }

    @Test
    fun `major key numerals`() {
        assertEquals("G D Em C", chords(Key.major("G"), "I", "V", "vi", "IV"))
        assertEquals("Am F#dim", chords(Key.major("G"), "ii", "vii°"))
    }

    @Test
    fun `flat numerals in a minor key`() {
        assertEquals("Am F C G", chords(Key.minor("A"), "i", "bVI", "bIII", "bVII"))
        assertEquals("Bm G D A", chords(Key.minor("B"), "i", "bVI", "bIII", "bVII"))
    }

    @Test
    fun `flats are spelled as flats`() {
        // In D minor the bVI is Bb, not A#.
        assertEquals("Dm Bb Gm A7", chords(Key.minor("D"), "i", "bVI", "iv", "V7"))
        assertEquals("F Eb Bb F", chords(Key.major("F"), "I", "bVII", "IV", "I"))
    }

    @Test
    fun `sevenths`() {
        assertEquals("A7 D7 E7", chords(Key.major("A"), "I7", "IV7", "V7"))
        assertEquals("Em7", chords(Key.major("D"), "ii7"))
        assertEquals("A C# E G", RomanNumeral.parse("I7").chordIn(Key.major("A")).notes.joinToString(" "))
    }

    @Test
    fun `dominant 7th voicing swaps the doubled root for the 7th`() {
        // E7 like the open shape: E B D G# B
        assertEquals(listOf(40, 47, 50, 56, 59), Chord(Note.parse("E"), ChordQuality.DOMINANT7).voicing)
    }

    @Test
    fun `every starter progression works in every key`() {
        for (feel in Feel.entries) {
            for (position in 0 until 12) {
                val key = CircleOfFifths.keyAt(position, feel.key.mode)
                for (p in StarterProgressions.forFeel(feel)) {
                    val result = p.chordsIn(key)
                    assertEquals(p.bars.size, result.size)
                    // No double sharps or double flats in chord roots.
                    assertTrue(result.all { kotlin.math.abs(it.root.accidental) <= 1 }, "$p in $key: $result")
                }
            }
        }
    }
}
