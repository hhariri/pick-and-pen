package com.hadihariri.pickandpen.theory

import com.hadihariri.pickandpen.theory.Fretboard
import com.hadihariri.pickandpen.theory.Key
import com.hadihariri.pickandpen.theory.ScaleChoice
import com.hadihariri.pickandpen.theory.notesFor
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class FretboardTest {
    private fun names(key: Key, choice: ScaleChoice) = key.notesFor(choice).joinToString(" ") { it.name }

    @Test
    fun `pentatonic scales`() {
        assertEquals("A C D E G", names(Key.minor("A"), ScaleChoice.PENTATONIC))
        assertEquals("G A B D E", names(Key.major("G"), ScaleChoice.PENTATONIC))
    }

    @Test
    fun `blues scale is minor on the root - even in a major key`() {
        assertEquals("A C D Eb E G", names(Key.major("A"), ScaleChoice.BLUES))
        assertEquals("E G A Bb B D", names(Key.minor("E"), ScaleChoice.BLUES))
    }

    @Test
    fun `A minor pentatonic sits where guitarists expect`() {
        val spots = Fretboard.spots(Key.minor("A").notesFor(ScaleChoice.PENTATONIC), Key.minor("A").tonic)
        val lowE = spots.filter { it.string == 5 }.map { it.fret }
        assertEquals(listOf(0, 3, 5, 8, 10, 12, 15), lowE)
        assertTrue(spots.single { it.string == 5 && it.fret == 5 }.isRoot)
        assertEquals(5, Fretboard.rootFretOnLowE(Key.minor("A").tonic))
        // Open high e is E, the fifth of A minor.
        assertEquals("E", spots.first { it.string == 0 && it.fret == 0 }.note.name)
    }
}
