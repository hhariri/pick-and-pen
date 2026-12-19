package com.hadihariri.pickandpen.song

import com.hadihariri.pickandpen.theory.Chord
import com.hadihariri.pickandpen.theory.Key
import kotlinx.serialization.Serializable

/**
 * The song as it takes shape, one guided step at a time.
 * Each step fills in more of it: feel, key and tempo; verse chords; chorus chords and layout; rhythm.
 *
 * It's immutable (all `val`s): to change it we make a copy with `copy(...)`.
 * That makes it easy for Compose to notice changes and redraw.
 * `@Serializable` lets us save it as text (JSON) and load it back next time.
 */
@Serializable
data class SongDraft(
    val feel: Feel? = null,
    val key: Key? = null,
    val tempo: Int = 90,
    /** The verse chords, picked in step 2. */
    val progression: Progression? = null,
    val chorus: Progression? = null,
    /** The song from top to bottom, e.g. verse, chorus, verse, chorus. */
    val layout: List<Section> = emptyList(),
    val style: PlayStyle? = null,
    /** The picked RhythmPattern's id (patterns themselves aren't saved, just which one). */
    val rhythmId: String? = null,
) {
    /** The chosen rhythm, or one ringing strum per bar until you pick one. */
    val rhythm: RhythmPattern get() = RhythmPatterns.byId(rhythmId) ?: RhythmPatterns.RING

    /** Which chords a section plays. Falls back to the verse chords if there's no chorus yet. */
    fun progressionFor(type: SectionType): Progression? =
        if (type.usesChorusChords) chorus ?: progression else progression

    /** Every bar of the whole song, in order, as real chords. */
    fun allChords(): List<Chord> {
        val key = key ?: return emptyList()
        return layout.flatMap { progressionFor(it.type)?.chordsIn(key).orEmpty() }
    }

    /** How many bars each section lasts, in layout order. */
    fun barsPerSection(): List<Int> = layout.map { progressionFor(it.type)?.bars?.size ?: 0 }

    companion object {
        const val MIN_TEMPO = 50
        const val MAX_TEMPO = 180

        /** The usual starting shape: verse, chorus, verse, chorus. */
        val DEFAULT_LAYOUT = listOf(SectionType.VERSE, SectionType.CHORUS, SectionType.VERSE, SectionType.CHORUS)
    }
}
