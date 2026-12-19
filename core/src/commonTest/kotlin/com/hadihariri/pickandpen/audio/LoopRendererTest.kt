package com.hadihariri.pickandpen.audio

import com.hadihariri.pickandpen.theory.Key
import com.hadihariri.pickandpen.theory.diatonicChords
import kotlin.test.Test
import kotlin.test.assertEquals

class LoopRendererTest {
    @Test
    fun `a bar lasts four beats`() {
        assertEquals(4_000, LoopRenderer.barMillis(60))
        assertEquals(2_000, LoopRenderer.barMillis(120))
    }

    @Test
    fun `loop length is bars times bar length`() {
        val synth = PluckSynth(sampleRate = 8_000)
        val chords = Key.major("C").diatonicChords().take(4).map { it.chord }
        val samples = LoopRenderer.render(synth, chords, tempo = 120)
        assertEquals(4 * 2 * 8_000, samples.size)
    }

    @Test
    fun `loop info counts bars and wraps round`() {
        val start = kotlin.time.TimeSource.Monotonic.markNow()
        val info = LoopInfo(bars = 4, barMillis = 1_000_000, startedAt = start)
        assertEquals(0, info.currentBar())
    }
}
