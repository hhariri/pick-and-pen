package com.hadihariri.pickandpen.learn

/**
 * The distance between two notes, counted in frets (semitones), and what musicians call it.
 *
 * This is the first thing the app teaches: an interval is just a distance. Count frets and you can
 * name it, and the same distance sounds the same wherever you play it.
 */
object Distance {
    private val SHORT = listOf("R", "b2", "2", "b3", "3", "4", "b5", "5", "b6", "6", "b7", "7")
    private val LONG = listOf(
        "the same note", "a minor second", "a major second", "a minor third", "a major third", "a perfect fourth",
        "a flat fifth", "a perfect fifth", "a minor sixth", "a major sixth", "a minor seventh", "a major seventh",
    )

    /** The short label for [frets] apart, e.g. 4 → "3", 3 → "b3", 12 → "8" (an octave). */
    fun label(frets: Int): String = when {
        frets == 0 -> "R"
        frets % 12 == 0 -> "8"
        else -> SHORT[frets.mod(12)]
    }

    /** The full name, e.g. 4 → "a major third", 12 → "an octave". */
    fun name(frets: Int): String = when {
        frets == 0 -> "the same note"
        frets % 12 == 0 -> "an octave"
        else -> LONG[frets.mod(12)] + if (frets > 12) ", an octave up" else ""
    }

    /** Note names using the spelling guitarists see most often (F#, Bb, Eb…). */
    val NOTE_NAMES = listOf("C", "C#", "D", "Eb", "E", "F", "F#", "G", "G#", "A", "Bb", "B")

    fun noteName(midi: Int): String = NOTE_NAMES[midi.mod(12)]
}

/**
 * The five distances the Intervals lesson starts with, and how each one tends to sound.
 * The descriptions are how most people hear them, never a right answer.
 */
enum class FirstInterval(val frets: Int, val label: String, val title: String, val sound: String) {
    THIRD(4, "3", "Major third", "Bright and settled. It's what makes a chord major."),
    FLAT_THIRD(3, "b3", "Minor third", "Darker, a bit sad. One fret lower than the 3, and it makes a chord minor."),
    FIFTH(7, "5", "Perfect fifth", "Solid and open. It goes with almost anything, which is why power chords are just a root and a 5."),
    FLAT_SEVENTH(10, "b7", "Minor seventh", "Bluesy. It leans, as if it wants to move somewhere."),
    OCTAVE(12, "8", "Octave", "The same note, higher. So close it's almost one sound."),
    ;

    /** "b3 · 3 frets above the root", so it's clear what the frets count from. */
    val aboveRoot: String get() = "$label · $frets frets above the root"
}

/**
 * Standard tuning, low E first (string 0) to high e (string 5), the way chord shapes are written.
 * Each string starts 5 frets above the one below it, except G to B, which is 4.
 */
object Tuning {
    val OPEN = ChordShape.OPEN_LOW_FIRST
    val NAMES = ChordShape.STRING_NAMES_LOW_FIRST

    fun midi(string: Int, fret: Int): Int = OPEN[string] + fret

    /** How many frets higher string [string] + 1 starts than [string]. 5, except 4 from G to B. */
    fun gapToNext(string: Int): Int = OPEN[string + 1] - OPEN[string]

    /**
     * Where [frets] above the note at ([string], [fret]) is on the string [across] strings higher.
     * Null if that's off the neck (below the nut). Each string you cross takes its gap off the count.
     */
    fun across(string: Int, fret: Int, frets: Int, across: Int): Int? {
        if (string + across > OPEN.lastIndex) return null
        val target = midi(string, fret) + frets - OPEN[string + across]
        return target.takeIf { it >= 0 }
    }
}

/** A chord named from the notes you're holding. */
data class NamedChord(
    val root: String,
    /** The recipe, e.g. ["R", "b3", "5"], with a label for every different note held. */
    val recipe: List<String>,
    /** "A minor", or null if the notes don't make one of the chords we've learned. */
    val name: String?,
    val notes: List<String>,
)

/**
 * Names whatever is held, so the app can describe it instead of marking it right or wrong.
 * The lowest note is taken as the root, the way we hear it.
 */
object ChordNamer {
    private val KNOWN = mapOf(
        setOf(0, 4, 7) to " major",
        setOf(0, 3, 7) to " minor",
        setOf(0, 4, 7, 10) to "7",
        setOf(0, 3, 7, 10) to "m7",
        // 7 chords often leave out the 5.
        setOf(0, 4, 10) to "7",
        setOf(0, 3, 10) to "m7",
    )

    fun name(midi: List<Int>): NamedChord? {
        if (midi.isEmpty()) return null
        val bass = midi.min()
        val distances = midi.map { (it - bass).mod(12) }.distinct().sorted()
        val rootName = Distance.noteName(bass)
        val quality = KNOWN[distances.toSet()]
        return NamedChord(
            root = rootName,
            recipe = distances.map { Distance.label(it) },
            name = quality?.let { rootName + it },
            notes = distances.map { Distance.noteName(bass + it) },
        )
    }
}
