package com.hadihariri.pickandpen.audio

/** Anything that can turn a chord voicing into sound. The UI doesn't care which one it gets. */
interface ChordInstrument {
    val sampleRate: Int

    /** Strums [midiNotes] low to high and returns 16-bit mono samples. */
    fun strum(midiNotes: List<Int>, seconds: Double = 2.5, strumMillis: Int = 22): ShortArray

    /** A single plucked note, left to ring out, as samples between -1 and 1. */
    fun note(midiNote: Int): FloatArray
}
