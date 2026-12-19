package com.hadihariri.pickandpen.learn

import kotlin.test.Test
import kotlin.test.assertEquals

class BarsAndBeatsTest {
    @Test
    fun theArithmeticReadsRight() {
        assertEquals("60 BPM: one beat a second.", BarsAndBeats.tempoText(60))
        assertEquals("120 BPM: a beat every 0.5 seconds.", BarsAndBeats.tempoText(120))
        assertEquals("80 BPM: a beat every 0.75 seconds.", BarsAndBeats.tempoText(80))
        assertEquals("At 100 BPM, one bar of 4 lasts 2.4 seconds, so 8 bars is about 19 seconds.", BarsAndBeats.lengthText(8, 100))
    }

    @Test
    fun chordsChangeOnTheOneOrOnOneAndThree() {
        // One per bar: bar 0 is C on every beat, bar 1 is Am.
        assertEquals(0, BarsAndBeats.chordAt(0, 3, 4, 1))
        assertEquals(1, BarsAndBeats.chordAt(1, 0, 4, 1))
        // Two per bar: C on 1, Am on 3, then F and G in the next bar.
        assertEquals(1, BarsAndBeats.chordAt(0, 2, 4, 2))
        assertEquals(3, BarsAndBeats.chordAt(1, 2, 4, 2))
        assertEquals(4, BarsAndBeats.loopNotes().size)
    }

    @Test
    fun aTapCountsJustBeforeOrJustAfterTheClick() {
        // 120 BPM: a beat every 500 ms.
        assertEquals(true, BarsAndBeats.onTheBeat(40, 120))
        assertEquals(true, BarsAndBeats.onTheBeat(460, 120))
        assertEquals(false, BarsAndBeats.onTheBeat(250, 120))
        assertEquals(-40, BarsAndBeats.offset(460, 120))
        assertEquals(150, BarsAndBeats.offset(150, 120))
        assertEquals("A bit early, by 120 ms. Wait for the click.", BarsAndBeats.tapText(-120))
        assertEquals("On the beat", BarsAndBeats.tapText(30))
    }
}
