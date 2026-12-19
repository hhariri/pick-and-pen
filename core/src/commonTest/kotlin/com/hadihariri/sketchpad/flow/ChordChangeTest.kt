package com.hadihariri.sketchpad.flow

import com.hadihariri.sketchpad.learn.InAKey
import kotlin.test.Test
import kotlin.test.assertEquals

class ChordChangeTest {
    private val c = InAKey.chord("C")
    private val am = InAKey.chord("Am")

    @Test
    fun cToAmSharesCAndE() {
        // Pitch classes: C 0, E 4, G 7, A 9, D 2.
        assertEquals(Ring.BOTH, ChordChange.ring(0, c, am))
        assertEquals(Ring.BOTH, ChordChange.ring(4, c, am))
        assertEquals(Ring.NOW, ChordChange.ring(7, c, am))
        assertEquals(Ring.NEXT, ChordChange.ring(9, c, am))
        assertEquals(Ring.NONE, ChordChange.ring(2, c, am))
    }

    @Test
    fun noPreviewBeforeTheLastBeatOrWhenTheChordStays() {
        assertEquals(Ring.NOW, ChordChange.ring(0, c, null))
        assertEquals(Ring.NONE, ChordChange.ring(9, c, null))
        assertEquals(Ring.NOW, ChordChange.ring(0, c, c))
    }
}
