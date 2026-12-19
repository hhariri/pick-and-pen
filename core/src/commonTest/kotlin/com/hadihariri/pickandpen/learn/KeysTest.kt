package com.hadihariri.pickandpen.learn

import com.hadihariri.pickandpen.theory.Key
import kotlin.test.Test
import kotlin.test.assertEquals

class KeysTest {
    @Test
    fun `in-between notes have two names and plain ones one`() {
        assertEquals(listOf("F#", "Gb"), Keys.namesOf(6))
        assertEquals(listOf("F"), Keys.namesOf(5))
        assertEquals("E", Keys.nameAt(0, 12))
    }

    @Test
    fun `C major on the A string lands on C D E F G A B C`() {
        val frets = Keys.scaleFrets()
        assertEquals(listOf(3, 5, 7, 8, 10, 12, 14, 15), frets)
        assertEquals(listOf("C", "D", "E", "F", "G", "A", "B", "C"), frets.map { Keys.nameAt(Keys.SCALE_STRING, it) })
    }

    @Test
    fun `the chords of C are numbered by place and case`() {
        val chords = Keys.chordsOf(Key.major("C"))
        assertEquals(listOf("C", "Dm", "Em", "F", "G", "Am", "Bdim"), chords.map { it.chord.symbol })
        assertEquals(listOf("I", "ii", "iii", "IV", "V", "vi", "vii°"), chords.map { it.numeral })
        assertEquals(listOf("C", "E", "G"), chords[0].notes)
    }

    @Test
    fun `numbers travel between keys`() {
        assertEquals(listOf("C", "G", "Am", "F"), Keys.travelIn(Key.major("C")))
        assertEquals(listOf("G", "D", "Em", "C"), Keys.travelIn(Key.major("G")))
    }

    @Test
    fun `G has one sharp and D has two`() {
        assertEquals(emptyList(), Keys.sharpsIn(Key.major("C")))
        assertEquals(listOf("F#"), Keys.sharpsIn(Key.major("G")))
        assertEquals(listOf("F#", "C#"), Keys.sharpsIn(Key.major("D")))
        assertEquals(
            "G A B C D E F# G. The pattern lands on F#, not F. So G major has one sharp. Its chords are G, Am, Bm, C, D, Em.",
            Keys.keyText(Key.major("G")),
        )
    }

    @Test
    fun `the loop stays in C and F sharp brings three outsiders`() {
        InAKey.loop.forEach { assertEquals(emptyList(), InAKey.outsideNotes(it), it) }
        assertEquals(listOf("F#", "A#", "C#"), InAKey.outsideNotes(InAKey.OUTSIDER))
    }

    @Test
    fun addedNotesAreTheOnesCDoesNotHave() {
        val (c, g, d) = Keys.keys
        assertEquals(emptyList(), Keys.addedIn(c))
        assertEquals(listOf("F#"), Keys.addedIn(g))
        assertEquals(listOf("F#", "C#"), Keys.addedIn(d))
        assertEquals("New in G: F#. The other six are the same as C.", Keys.addedText(g))
        assertEquals("New in D: F# and C#. The other five are the same as C.", Keys.addedText(d))
        assertEquals(listOf("D", "E", "F#", "G", "A", "B", "C#", "D"), Keys.fromRoot(d))
    }
}
