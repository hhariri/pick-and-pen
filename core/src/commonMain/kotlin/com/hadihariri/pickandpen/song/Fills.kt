package com.hadihariri.pickandpen.song

import com.hadihariri.pickandpen.theory.Chord
import com.hadihariri.pickandpen.theory.Fretboard
import com.hadihariri.pickandpen.theory.Key
import com.hadihariri.pickandpen.theory.ScaleChoice
import com.hadihariri.pickandpen.theory.notesFor
import kotlin.math.abs

/**
 * Fill the gap: an example fill to start from. Three notes of the scale, close together in the
 * box where most players start (around the root on the low E string), stepping up to land on a
 * note of the chord that comes next. Ending on the next chord is what makes a fill lead somewhere.
 */
object Fills {
    const val LENGTH = 3

    fun example(key: Key, choice: ScaleChoice, next: Chord): List<Fretboard.Spot> {
        val box = box(key, choice)
        val targets = next.notes.map { it.pitchClass }.toSet()
        val byPitch = box.sortedWith(compareBy({ it.midi }, { it.string }))
            .distinctBy { it.midi } // one place for each pitch, so the steps are real steps
        val centre = byPitch.map { it.midi }.average()
        // Land on the next chord's note nearest the middle of the box, with room for two notes before it.
        val target = byPitch.withIndex()
            .filter { (i, spot) -> spot.note.pitchClass in targets && i >= LENGTH - 1 }
            .minByOrNull { (_, spot) -> abs(spot.midi - centre) }
            ?: return emptyList()
        return byPitch.subList(target.index - (LENGTH - 1), target.index + 1)
    }

    /** The scale's notes from a fret below the low-E root to three above it: one hand position. */
    fun box(key: Key, choice: ScaleChoice): List<Fretboard.Spot> {
        val root = Fretboard.rootFretOnLowE(key.tonic).let { if (it < 3) it + 12 else it }
        val frets = (root - 1)..(root + 3)
        return Fretboard.spots(key.notesFor(choice), key.tonic).filter { it.fret in frets }
    }
}
