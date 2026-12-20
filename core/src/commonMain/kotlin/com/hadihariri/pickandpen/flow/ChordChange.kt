package com.hadihariri.pickandpen.flow

import com.hadihariri.pickandpen.settings.AimWindow
import com.hadihariri.pickandpen.theory.Chord

/**
 * Getting used to the notes of each chord on the Play step. The card names the notes of the chord
 * playing now and of the next one, in small type next to each name. On the neck, the chord playing now is ringed in white; in the last
 * beat before a change, notes the two chords share turn teal instead: they're the smooth ones to land on.
 * With "Show the next chord" on in Settings, the next chord's other notes also get a dashed ring then.
 */
enum class Ring { NONE, NOW, NEXT, BOTH }

object ChordChange {
    /** The ring for a note with [pitchClass]. [next] is given only in the last beat before a change. */
    fun ring(pitchClass: Int, now: Chord, next: Chord?, showNext: Boolean = false): Ring {
        val inNow = now.notes.any { it.pitchClass == pitchClass }
        val inNext = next != null && next.symbol != now.symbol && next.notes.any { it.pitchClass == pitchClass }
        return when {
            inNow && inNext -> Ring.BOTH
            inNow -> Ring.NOW
            inNext && showNext -> Ring.NEXT
            else -> Ring.NONE
        }
    }

    /**
     * Aim for the next: the chord to show coming up, or null when there's nothing to show yet.
     * It shows only before a real change (not A7 to A7), in the last beat or for the whole last bar.
     * When the loop isn't playing, the next chord after the first is shown, so there's something to look at.
     */
    fun aimingAt(chords: List<Chord>, bar: Int, inLastBeat: Boolean, window: AimWindow, playing: Boolean = true): Chord? {
        if (chords.isEmpty()) return null
        val now = chords[bar % chords.size]
        val next = chords[(bar + 1) % chords.size]
        if (next.symbol == now.symbol) return null
        return when {
            !playing -> next
            window == AimWindow.LAST_BAR -> next
            inLastBeat -> next
            else -> null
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

    /** The notes in small type next to a chord's name, so you learn what each chord is made of: "A  C#  E". */
    fun notesText(chord: Chord): String = names(chord).joinToString("  ")
    fun nextLabel(next: Chord) = "Next: ${next.symbol}"
    fun nextLegend(next: Chord) = "In ${next.symbol}, coming next"
    const val SETTING_TITLE = "Next chord on the neck"
    const val SETTING_TEXT = "On Play, just before each change, also ring the next chord's notes with a dashed line. Off keeps the neck simpler."
    const val BOTH_LEGEND = "In both, just before the change"
    const val TIP = "When the chord changes, aim for a ringed note. Those are the notes the chord is made of. Just before a change, the notes the two chords share turn teal: they're the smoothest to land on."
}
