package com.hadihariri.pickandpen.song

import kotlinx.serialization.Serializable

/**
 * One part of a song (a verse, a chorus, a solo...) with its own chords and length.
 *
 * The chords go round as many times as it takes to fill [bars]. Lengths are always whole rounds,
 * so a four-chord part can be 4, 8, 12 or 16 bars, and it always ends where it started.
 */
@Serializable
data class Part(
    val id: Int,
    val type: SectionType,
    val progression: Progression,
    val bars: Int = progression.bars.size,
) {
    init {
        require(progression.bars.isNotEmpty()) { "A part needs at least one chord" }
        require(isWholeRounds(bars, progression)) { "$bars bars isn't a whole number of rounds of ${progression.bars.size} chords" }
    }

    /** How many chords one time round is. */
    val roundLength: Int get() = progression.bars.size

    /** How many times the chords go round. */
    val rounds: Int get() = bars / roundLength

    companion object {
        fun isWholeRounds(bars: Int, progression: Progression): Boolean =
            bars > 0 && progression.bars.isNotEmpty() && bars % progression.bars.size == 0
    }
}

/**
 * One block in the song order: which part plays, and optionally a longer (or shorter) length for
 * just this block, also in whole rounds. [key] tells two blocks of the same part apart, so the UI
 * can follow each block as you drag them around.
 */
@Serializable
data class OrderEntry(
    val partId: Int,
    val barsOverride: Int? = null,
    val key: Int = 0,
)
