package com.hadihariri.sketchpad.flow

import com.hadihariri.sketchpad.theory.Chord

/**
 * Getting used to the notes of each chord on the Play step. The card names the notes of the chord
 * playing now and of the next one. On the neck, the chord playing now is ringed in white; in the last
 * beat before a change, notes the two chords share turn teal instead: they're the smooth ones to land on.
 */
enum class Ring { NONE, NOW, BOTH }

object ChordChange {
    /** The ring for a note with [pitchClass]. [next] is given only in the last beat before a change. */
    fun ring(pitchClass: Int, now: Chord, next: Chord?): Ring {
        val inNow = now.notes.any { it.pitchClass == pitchClass }
        val inNext = next != null && next.symbol != now.symbol && next.notes.any { it.pitchClass == pitchClass }
        return when {
            inNow && inNext -> Ring.BOTH
            inNow -> Ring.NOW
            else -> Ring.NONE
        }
    }

    /** The note names of [chord], root first: "G", "B", "D". */
    fun names(chord: Chord): List<String> = chord.notes.map { it.name }

    /** The names of [chord]'s notes that [other] has too. */
    fun shared(chord: Chord, other: Chord): Set<String> =
        if (chord.symbol == other.symbol) emptySet()
        else chord.notes.filter { n -> other.notes.any { it.pitchClass == n.pitchClass } }.map { it.name }.toSet()

    /** "D is in both", "C and E are in both", or null when they share nothing or are the same chord. */
    fun sharedText(now: Chord, next: Chord): String? {
        val both = names(now).filter { it in shared(now, next) }
        return when (both.size) {
            0 -> null
            1 -> "${both[0]} is in both"
            else -> "${both.dropLast(1).joinToString(", ")} and ${both.last()} are in both"
        }
    }

    fun nowLabel(now: Chord) = "Notes in ${now.symbol}"
    fun nextLabel(next: Chord) = "Next: ${next.symbol}"
    const val BOTH_LEGEND = "In both, just before the change"
    const val TIP = "When the chord changes, aim for a ringed note. Those are the notes the chord is made of. Just before a change, the notes the two chords share turn teal: they're the smoothest to land on."
}
