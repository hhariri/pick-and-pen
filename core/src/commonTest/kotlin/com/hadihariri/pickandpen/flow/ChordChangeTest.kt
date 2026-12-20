package com.hadihariri.pickandpen.flow

import com.hadihariri.pickandpen.learn.InAKey
import com.hadihariri.pickandpen.settings.AimWindow
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ChordChangeTest {
    private val c = InAKey.chord("C")
    private val am = InAKey.chord("Am")
    private val g = InAKey.chord("G")
    private val d = InAKey.chord("D")

    @Test
    fun onlyTheSharedNotesChangeJustBeforeTheChange() {
        // Pitch classes: C 0, E 4, G 7, A 9.
        assertEquals(Ring.BOTH, ChordChange.ring(0, c, am))
        assertEquals(Ring.BOTH, ChordChange.ring(4, c, am))
        assertEquals(Ring.NOW, ChordChange.ring(7, c, am))
        assertEquals(Ring.NONE, ChordChange.ring(9, c, am))
        assertEquals(Ring.NEXT, ChordChange.ring(9, c, am, showNext = true))
        assertEquals(Ring.BOTH, ChordChange.ring(0, c, am, showNext = true))
        assertEquals(Ring.NOW, ChordChange.ring(0, c, null))
        assertEquals(Ring.NOW, ChordChange.ring(0, c, c))
    }

    @Test
    fun theCardNamesTheNotesAndWhatTheyShare() {
        assertEquals(listOf("G", "B", "D"), ChordChange.names(g))
        assertEquals("A  C#  E", ChordChange.notesText(InAKey.chord("A")))
        assertEquals(setOf("D"), ChordChange.shared(d, g))
        assertEquals("D is in both", ChordChange.sharedText(g, d))
        assertEquals("C and E are in both", ChordChange.sharedText(c, am))
        assertNull(ChordChange.sharedText(c, d))
        assertNull(ChordChange.sharedText(c, c))
    }

    @Test
    fun aimingShowsTheNextChordInTheLastBeatOrTheWholeLastBar() {
        val loop = listOf(am, am, c, g)
        // Am to Am isn't a change, so there's nothing to aim for.
        assertNull(ChordChange.aimingAt(loop, 0, inLastBeat = true, window = AimWindow.LAST_BEAT))
        assertNull(ChordChange.aimingAt(loop, 1, inLastBeat = false, window = AimWindow.LAST_BEAT))
        assertEquals(c, ChordChange.aimingAt(loop, 1, inLastBeat = true, window = AimWindow.LAST_BEAT))
        assertEquals(c, ChordChange.aimingAt(loop, 1, inLastBeat = false, window = AimWindow.LAST_BAR))
        // The loop wraps round: after G comes Am.
        assertEquals(am, ChordChange.aimingAt(loop, 3, inLastBeat = true, window = AimWindow.LAST_BEAT))
        // Not playing: show the first change, so there's something to look at.
        assertEquals(c, ChordChange.aimingAt(loop, 1, inLastBeat = false, window = AimWindow.LAST_BEAT, playing = false))
    }
}
