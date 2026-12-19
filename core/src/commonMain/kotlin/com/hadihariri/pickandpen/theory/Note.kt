package com.hadihariri.pickandpen.theory

import kotlinx.serialization.Serializable

/**
 * The seven note letters. [semitones] is how far each natural note sits above C.
 */
enum class Letter(val semitones: Int) {
    C(0), D(2), E(4), F(5), G(7), A(9), B(11);

    /** The letter [steps] places further up the alphabet, wrapping B back to C. */
    fun plus(steps: Int): Letter = entries[(ordinal + steps).mod(entries.size)]
}

/**
 * A spelled note, such as F#, Bb or E.
 *
 * We keep the letter and the accidental separately, rather than just a number from 0 to 11,
 * because spelling matters in theory. In D major the third note is F#, never Gb,
 * even though they are the same key on a piano.
 *
 * [accidental] is +1 for a sharp, -1 for a flat, +2 for a double sharp, and so on.
 */
@Serializable
data class Note(val letter: Letter, val accidental: Int = 0) {

    /** Position in the octave from 0 (C) to 11 (B). Two different spellings can share one. */
    val pitchClass: Int get() = (letter.semitones + accidental).mod(12)

    val name: String get() = letter.name + accidentalSymbol(accidental)

    override fun toString() = name

    companion object {
        /** Parses names like "C", "F#", "Bb", "Ebb". Handy in tests. */
        fun parse(text: String): Note {
            val letter = Letter.valueOf(text.first().uppercase())
            val accidental = text.drop(1).sumOf { ch ->
                when (ch) {
                    '#', '♯' -> 1
                    'b', '♭' -> -1
                    else -> error("Unknown accidental '$ch' in '$text'")
                }
            }
            return Note(letter, accidental)
        }

        /**
         * Spells [pitchClass] using [letter], working out whatever sharps or flats are needed.
         * For example pitch class 6 spelled with F gives F#, spelled with G gives Gb.
         */
        fun spell(letter: Letter, pitchClass: Int): Note {
            var diff = (pitchClass - letter.semitones).mod(12)
            if (diff > 6) diff -= 12 // prefer the nearer direction: -1 (flat) over +11
            return Note(letter, diff)
        }
    }
}

private fun accidentalSymbol(accidental: Int): String = when {
    accidental > 0 -> "#".repeat(accidental)
    accidental < 0 -> "b".repeat(-accidental)
    else -> ""
}
