package com.hadihariri.pickandpen.audio

import kotlin.math.abs

/**
 * A real steel-string acoustic guitar: one recording per note, from low E (MIDI 40) to the E two
 * octaves up (76). Strumming is just playing the right recordings, each a few milliseconds
 * after the last, and adding them together.
 *
 * Samples come from free soundfonts (Musyng Kite, FluidR3 and FatBoy; see the README), stored as raw
 * 16-bit mono at 32,000 Hz so there's nothing to decode at runtime. 32 kHz keeps the bright
 * "zing" of steel strings that a lower rate cuts off.
 */
class GuitarSampler(private val notes: Map<Int, ShortArray>) : ChordInstrument {

    override val sampleRate = SAMPLE_RATE

    override fun strum(midiNotes: List<Int>, seconds: Double, strumMillis: Int): ShortArray {
        val mix = FloatArray((seconds * sampleRate).toInt())
        val gap = sampleRate * strumMillis / 1000

        midiNotes.forEachIndexed { i, note ->
            val recording = notes[note.coerceIn(LOWEST, HIGHEST)] ?: return@forEachIndexed
            val start = i * gap
            for (j in recording.indices) {
                val k = start + j
                if (k >= mix.size) break
                mix[k] += recording[j].toFloat()
            }
        }
        return Reverb(sampleRate).process(mix, wet = 0.22f).toPcm(fadeSamples = sampleRate / 20)
    }

    override fun note(midiNote: Int): FloatArray {
        val recording = notes[midiNote.coerceIn(LOWEST, HIGHEST)] ?: return FloatArray(0)
        return FloatArray(recording.size) { recording[it] / Short.MAX_VALUE.toFloat() }
    }

    companion object {
        const val SAMPLE_RATE = 32_000
        const val LOWEST = 40
        const val HIGHEST = 76

        /** Reads every note's recording from one sample set's folder. `suspend` because it's file I/O. */
        suspend fun load(folder: String, files: SampleFiles): GuitarSampler {
            val notes = (LOWEST..HIGHEST).associateWith { midi ->
                files.read("guitar/$folder/$midi.pcm").toShorts()
            }
            return GuitarSampler(notes)
        }

        /** Two bytes per sample, low byte first (little-endian). */
        private fun ByteArray.toShorts() = ShortArray(size / 2) { i ->
            ((this[i * 2].toInt() and 0xFF) or (this[i * 2 + 1].toInt() shl 8)).toShort()
        }
    }
}

/**
 * Where the sample files come from. Each app bundles them its own way: Android, desktop and web
 * through Compose resources, the native iOS app inside its app bundle. [path] looks like
 * "guitar/musyngkite/40.pcm".
 */
fun interface SampleFiles {
    suspend fun read(path: String): ByteArray
}

/** Fades out the tail (so it doesn't click), then scales the loudest point to 80% of full volume. */
internal fun FloatArray.toPcm(fadeSamples: Int): ShortArray {
    for (i in 0 until minOf(fadeSamples, size)) this[size - 1 - i] *= i / fadeSamples.toFloat()
    val peak = maxOf { abs(it) }.coerceAtLeast(1e-6f)
    val gain = 0.8f * Short.MAX_VALUE / peak
    return ShortArray(size) { (this[it] * gain).toInt().toShort() }
}
