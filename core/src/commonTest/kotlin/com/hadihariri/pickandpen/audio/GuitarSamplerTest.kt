package com.hadihariri.pickandpen.audio

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class GuitarSamplerTest {
    @Test
    fun `strum mixes notes and stays under full volume`() {
        // Fake "recordings": a constant level, so we can check the mixing maths.
        val fake = (40..76).associateWith { ShortArray(1000) { 1000 } }
        val out = GuitarSampler(fake).strum(listOf(40, 47, 52), seconds = 0.1, strumMillis = 10)
        assertEquals(GuitarSampler.SAMPLE_RATE / 10, out.size)
        assertTrue(out.maxOf { abs(it.toInt()) } <= Short.MAX_VALUE * 0.81)
        // Three notes overlap after the strum, so the middle is louder than the very start.
        assertTrue(out[600] > out[10])
    }
}
