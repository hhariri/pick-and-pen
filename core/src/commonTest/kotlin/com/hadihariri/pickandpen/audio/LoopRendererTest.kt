package com.hadihariri.pickandpen.audio

import com.hadihariri.pickandpen.theory.Key
import com.hadihariri.pickandpen.theory.diatonicChords
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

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

    private fun loudness(samples: ShortArray, from: Int, to: Int) = (from until to).maxOf { kotlin.math.abs(samples[it].toInt()) }

    @Test
    fun `the backing drops out on beat 4 or for every 4th bar`() {
        val synth = PluckSynth(sampleRate = 8_000)
        val chords = Key.major("C").diatonicChords().take(4).map { it.chord }
        val bar = 2 * 8_000 // two seconds a bar at 120 BPM
        val beat = bar / 4
        val strummed = com.hadihariri.pickandpen.song.RhythmPatterns.forStyle(com.hadihariri.pickandpen.song.PlayStyle.STRUM).first()

        val full = LoopRenderer.render(synth, chords, 120, strummed)
        val beatFour = LoopRenderer.render(synth, chords, 120, strummed, com.hadihariri.pickandpen.settings.FillMode.BEAT_FOUR)
        // The last half of beat 4 is quiet (the reverb tail of beat 3 has died away by then).
        assertTrue(loudness(beatFour, bar + 3 * beat + beat / 2, 2 * bar) < loudness(full, bar + 3 * beat + beat / 2, 2 * bar) / 4)
        assertTrue(loudness(beatFour, bar, bar + beat) > 0)

        val fourth = LoopRenderer.render(synth, chords, 120, strummed, com.hadihariri.pickandpen.settings.FillMode.FOURTH_BAR)
        assertTrue(loudness(fourth, 3 * bar + bar / 2, 4 * bar) < loudness(full, 3 * bar + bar / 2, 4 * bar) / 4)
        assertTrue(loudness(fourth, 2 * bar + beat, 2 * bar + 3 * beat) > 0)
    }

    @Test
    fun `loop info says which beat is sounding`() {
        val info = LoopInfo(bars = 4, barMillis = 1_000_000, startedAt = kotlin.time.TimeSource.Monotonic.markNow())
        assertEquals(0, info.currentBeat())
    }
}
