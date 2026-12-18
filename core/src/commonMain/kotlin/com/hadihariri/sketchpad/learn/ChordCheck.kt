package com.hadihariri.sketchpad.learn

import com.hadihariri.sketchpad.theory.Chord

/**
 * Checks a shape someone built against the chord they were asked for.
 *
 * It doesn't compare against one "right answer" shape. Any fingering counts, as long as it plays the
 * chord's notes and nothing else, with the root lowest. That's the point: learn the rule and you can
 * find shapes the app never showed you.
 */
sealed interface ChordCheck {
    /** All good. */
    data object Correct : ChordCheck

    /** Fewer than three strings ring, so there isn't really a chord yet. */
    data object TooFewStrings : ChordCheck

    /** These strings play notes that aren't in the chord (string indexes, low E = 0). */
    data class WrongNotes(val strings: List<Int>) : ChordCheck

    /** Every note fits, but some of the chord's jobs are missing, e.g. no b7 yet. */
    data class Missing(val intervals: List<Interval>) : ChordCheck

    /** The right notes, but the lowest one isn't the root, so it sounds like a different chord. */
    data object RootNotLowest : ChordCheck

    companion object {
        fun of(target: Chord, frets: List<Int?>): ChordCheck {
            val sounding = ChordShape(target, frets).sounding
            if (sounding.size < 3) return TooFewStrings
            val wrong = sounding.filter { it.interval == null }.map { it.string }
            if (wrong.isNotEmpty()) return WrongNotes(wrong)
            val missing = target.required - sounding.mapNotNull { it.interval }.toSet()
            if (missing.isNotEmpty()) return Missing(missing)
            if (sounding.minBy { it.midi }.interval != Interval.ROOT) return RootNotLowest
            return Correct
        }
    }
}

/** A short, friendly line about a check result, without giving the answer away. */
fun ChordCheck.message(target: Chord): String = when (this) {
    ChordCheck.Correct -> "That's ${target.symbol}."
    ChordCheck.TooFewStrings -> "Let at least three strings ring."
    is ChordCheck.WrongNotes -> if (strings.size == 1) "One string plays a note that isn't in ${target.symbol}." else "${strings.size} strings play notes that aren't in ${target.symbol}."
    is ChordCheck.Missing -> "Every note fits, but there's no ${intervals.joinToString(" or ") { it.label }} yet."
    ChordCheck.RootNotLowest -> "Right notes, but the lowest one should be the root, ${target.root}. Try muting the lowest string."
}

/**
 * The notes a chord can't do without. In a 7 chord the 5 is optional: it adds weight but no colour,
 * so guitarists often leave it out (the open C7 has no G).
 */
private val Chord.required: List<Interval>
    get() = if (quality.seventh != null) intervals - Interval.FIFTH else intervals
