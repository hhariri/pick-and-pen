package com.hadihariri.pickandpen.song

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class WhyItWorksTest {
    private fun song(feel: Feel, verse: Int = 0): SongDraft {
        val v = StarterProgressions.forFeel(feel)[verse]
        return SongDraft.legacy(feel = feel, key = feel.key, progression = v, chorus = ChorusSuggestions.forVerse(v, feel).first())
    }

    @Test
    fun `the sad loop is all in key and explained`() {
        val chords = WhyItWorks.explain(song(Feel.SAD))
        val am = chords.first()
        assertEquals("i", am.numeral)
        assertEquals("Home", am.role)
        assertTrue(chords.take(4).all { it.inKey })
        val f = chords.single { it.numeral == "bVI" }
        assertTrue("A and C" in f.why, f.why)
        assertTrue("Verse" in f.sections)
    }

    @Test
    fun `a major V in a minor key is borrowed and pulls home`() {
        val chords = WhyItWorks.explain(song(Feel.SAD, verse = 1)) // i bVII bVI V7
        val e7 = chords.single { it.numeral == "V7" }
        assertFalse(e7.inKey)
        assertEquals("Pulls home", e7.role)
        assertTrue("G#" in e7.why, e7.why)
        assertTrue("borrowed" in WhyItWorks.summary(song(Feel.SAD, verse = 1)))
    }

    @Test
    fun `blues sevenths are explained as the blues rub`() {
        val a7 = WhyItWorks.explain(song(Feel.BLUESY)).first()
        assertEquals("A7", a7.chord.symbol)
        assertTrue("blues sound" in a7.why, a7.why)
    }
}
