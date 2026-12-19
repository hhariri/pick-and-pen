package com.hadihariri.pickandpen.audio

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PluckSynthTest {
    private val synth = PluckSynth()

    @Test
    fun `A4 is 440 Hz and an octave doubles it`() {
        assertEquals(440.0, synth.frequency(69), 0.001)
        assertEquals(880.0, synth.frequency(81), 0.001)
        assertEquals(82.41, synth.frequency(40), 0.01) // low E string
    }

    @Test
    fun `a pluck fades out`() {
        val note = synth.pluck(52, seconds = 2.0)
        fun loudness(from: Int) = (from until from + 2000).maxOf { abs(note[it]) }
        assertTrue(loudness(0) > loudness(note.size - 2000) * 5, "should be much quieter at the end")
    }

    @Test
    fun `a strum fills the requested time and doesn't clip`() {
        val samples = synth.strum(listOf(40, 47, 52, 55, 59), seconds = 1.0, strumMillis = 22)
        assertEquals(44_100, samples.size)
        assertTrue(samples.maxOf { abs(it.toInt()) } <= Short.MAX_VALUE * 0.81)
        assertEquals(0, samples.last().toInt())
    }
}
