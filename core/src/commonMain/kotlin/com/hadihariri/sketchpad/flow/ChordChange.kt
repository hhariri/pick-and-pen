package com.hadihariri.sketchpad.flow

import com.hadihariri.sketchpad.theory.Chord

/**
 * The rings on the Play step's neck. Normally only the chord playing now is ringed. In the last beat
 * before a change, the next chord's notes get a dashed ring too, and notes in both chords get a teal
 * ring: they're the smoothest to land on across the change.
 */
enum class Ring { NONE, NOW, NEXT, BOTH }

object ChordChange {
    /** The ring for a note with [pitchClass], with [next] null when the change isn't close yet. */
    fun ring(pitchClass: Int, now: Chord, next: Chord?): Ring {
        val inNow = now.notes.any { it.pitchClass == pitchClass }
        val inNext = next != null && next.symbol != now.symbol && next.notes.any { it.pitchClass == pitchClass }
        return when {
            inNow && inNext -> Ring.BOTH
            inNow -> Ring.NOW
            inNext -> Ring.NEXT
            else -> Ring.NONE
        }
    }

    fun nextLegend(next: Chord) = "In ${next.symbol}, coming next"
    const val BOTH_LEGEND = "In both"
    const val TIP = "When the chord changes, aim for a ringed note. Those are the notes the chord is made of. Just before a change, dashed rings show the next chord, and teal rings the notes the two share."
}
