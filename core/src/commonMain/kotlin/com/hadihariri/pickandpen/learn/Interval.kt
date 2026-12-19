package com.hadihariri.pickandpen.learn

import com.hadihariri.pickandpen.theory.Chord
import com.hadihariri.pickandpen.theory.Note

/**
 * A note's job inside a chord, named by its distance from the root.
 *
 * This is the idea the whole Chords skill is built on: a chord chart is not a picture to memorise,
 * it's a root plus a few notes at fixed distances. Label every dot with its job and the shapes explain themselves.
 */
enum class Interval(val semitones: Int, val label: String, val job: String) {
    ROOT(0, "R", "the root, the chord's home note"),
    FLAT3(3, "b3", "makes it minor"),
    THIRD(4, "3", "makes it major"),
    FIFTH(7, "5", "adds weight"),
    FLAT7(10, "b7", "adds the bluesy pull");

    companion object {
        /** The job [pitchClass] does in [chord], or null if that note isn't part of the chord. */
        fun of(chord: Chord, pitchClass: Int): Interval? {
            val distance = (pitchClass - chord.root.pitchClass).mod(12)
            return chord.intervals.firstOrNull { it.semitones == distance }
        }
    }
}

/** The intervals a chord is made of, root first: a recipe such as R 3 5 b7. */
val Chord.intervals: List<Interval>
    get() = listOfNotNull(
        Interval.ROOT,
        Interval.entries.firstOrNull { it.semitones == quality.third && it != Interval.ROOT },
        Interval.entries.firstOrNull { it.semitones == quality.fifth },
        quality.seventh?.let { s -> Interval.entries.firstOrNull { it.semitones == s } },
    )

/** The recipe written out, e.g. "R 3 5 b7". */
val Chord.formula: String get() = intervals.joinToString(" ") { it.label }

/** Which note of the chord does [interval], e.g. the b7 of A7 is G. */
fun Chord.noteFor(interval: Interval): Note? = notes.firstOrNull { Interval.of(this, it.pitchClass) == interval }
