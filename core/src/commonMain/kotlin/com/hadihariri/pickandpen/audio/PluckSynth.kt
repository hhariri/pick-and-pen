package com.hadihariri.pickandpen.audio

import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * Makes plucked-string sounds from nothing but arithmetic, using the Karplus-Strong algorithm.
 *
 * The idea, in plain terms:
 * 1. Fill a short buffer with random noise. That's the "pluck": a burst of energy.
 * 2. Play the buffer over and over. Repeating a buffer of N samples gives a pitch of sampleRate / N.
 * 3. Each time round, replace every sample with the average of it and its neighbour.
 *    Averaging smooths the noise, so high frequencies die first, just like a real string.
 *
 * All shared code: Android, desktop and iOS get the exact same sound.
 * The app now uses GuitarSampler (real recordings); this stays as a fallback while those load,
 * and as an example of making sound from scratch.
 */
class PluckSynth(override val sampleRate: Int = 44_100) : ChordInstrument {

    /** Frequency of a MIDI note. A4 (MIDI 69) is 440 Hz; each semitone multiplies by the 12th root of 2. */
    fun frequency(midiNote: Int): Double = 440.0 * 2.0.pow((midiNote - 69) / 12.0)

    override fun note(midiNote: Int): FloatArray = pluck(midiNote, seconds = 2.5)

    /** One plucked note, as samples between -1 and 1. */
    fun pluck(midiNote: Int, seconds: Double, random: Random = Random(midiNote)): FloatArray {
        // The averaging step delays the sound by half a sample each trip, which would make every
        // note a little flat. Taking half a sample off the buffer length keeps it in tune.
        val period = (sampleRate / frequency(midiNote) - 0.5).roundToInt().coerceAtLeast(2)
        val buffer = FloatArray(period) { random.nextFloat() * 2f - 1f }

        // Soften the initial noise a little, so the attack is more nylon/fingers than pick on steel.
        for (i in 1 until period) buffer[i] = (buffer[i] + buffer[i - 1]) * 0.5f

        // How much the string loses each trip round the loop. We aim for the same loss per second
        // (down to 30% after one second) whatever the pitch, so we spread it over the trips:
        // a 440 Hz note goes round 440 times a second, a low E only 82 times.
        // The averaging step also takes a bit off the top, which makes high notes die a little faster.
        val decay = 0.3.pow(1.0 / frequency(midiNote)).toFloat()

        val out = FloatArray((seconds * sampleRate).toInt())
        var index = 0
        for (i in out.indices) {
            val next = (index + 1) % period
            val sample = buffer[index]
            out[i] = sample
            buffer[index] = (sample + buffer[next]) * 0.5f * decay
            index = next
        }
        return out
    }

    /**
     * Strums a chord: each note starts [strumMillis] after the one below it, like a downstroke.
     * Returns 16-bit samples, the format the speakers want.
     */
    override fun strum(midiNotes: List<Int>, seconds: Double, strumMillis: Int): ShortArray {
        val mix = FloatArray((seconds * sampleRate).toInt())
        val gap = sampleRate * strumMillis / 1000

        midiNotes.forEachIndexed { i, note ->
            val start = i * gap
            val samples = pluck(note, seconds)
            for (j in samples.indices) {
                val k = start + j
                if (k < mix.size) mix[k] += samples[j]
            }
        }

        return mix.toPcm(fadeSamples = sampleRate / 20)
    }
}
