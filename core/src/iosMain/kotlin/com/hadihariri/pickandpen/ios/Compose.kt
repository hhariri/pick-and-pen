package com.hadihariri.pickandpen.ios

import com.hadihariri.pickandpen.flow.ChordChange
import com.hadihariri.pickandpen.flow.Ring
import com.hadihariri.pickandpen.flow.SongSummary
import com.hadihariri.pickandpen.flow.displayName
import com.hadihariri.pickandpen.settings.AimWindow
import com.hadihariri.pickandpen.settings.FillMode
import com.hadihariri.pickandpen.song.Fills
import com.hadihariri.pickandpen.song.OrderEntry
import com.hadihariri.pickandpen.song.Part
import com.hadihariri.pickandpen.song.PartSuggestions
import com.hadihariri.pickandpen.song.PracticeIdea
import com.hadihariri.pickandpen.song.Progression
import com.hadihariri.pickandpen.song.SectionType
import com.hadihariri.pickandpen.song.SongDraft
import com.hadihariri.pickandpen.storage.SavedSong
import com.hadihariri.pickandpen.storage.SongLibrary
import com.hadihariri.pickandpen.theory.Chord
import com.hadihariri.pickandpen.theory.Fretboard
import com.hadihariri.pickandpen.theory.Key
import com.hadihariri.pickandpen.theory.Mode
import com.hadihariri.pickandpen.theory.ScaleChoice
import com.hadihariri.pickandpen.theory.notesFor
import kotlin.time.Clock

/**
 * What the SwiftUI Compose screens ask the shared code: your songs, Your loop's three ideas,
 * the parts of a song and the neck for each idea. In Swift it's `ComposeHelp.shared`.
 * Like Music, these are thin wrappers, so the words and the rules are the same on every platform.
 */
object ComposeHelp {

    // ---- Your songs

    fun nowMillis(): Long = Clock.System.now().toEpochMilliseconds()

    /** Your songs, the one you changed most recently first. */
    fun songs(library: SongLibrary): List<SavedSong> = library.songs.sortedByDescending { it.updatedAt }

    fun displayName(song: SavedSong): String = song.displayName

    /** "Sad · Am F C G · 70 BPM". */
    fun detail(song: SavedSong): String = SongSummary.detail(song)

    /** "Loop · aiming for the next chord · today". */
    fun status(song: SavedSong): String = SongSummary.status(song, nowMillis())

    fun plural(n: Int, word: String): String = SongSummary.plural(n, word)

    // ---- Your loop: the three ideas

    fun practiceIdeas(): List<PracticeIdea> = PracticeIdea.entries
    fun aimWindows(): List<AimWindow> = AimWindow.entries
    fun fillModes(): List<FillMode> = FillMode.entries

    /** The idea to suggest after [idea], or null after the last one. */
    fun nextIdea(idea: PracticeIdea): PracticeIdea? = idea.next

    /** The loop on its own, one round: what Your loop plays. */
    fun loopChords(song: SongDraft): List<Chord> = song.loopOnly().allChords()

    /** Aim for the next: the chord to show coming up, or null when there's nothing to show yet. */
    fun aimingAt(chords: List<Chord>, bar: Int, inLastBeat: Boolean, window: AimWindow, playing: Boolean): Chord? =
        ChordChange.aimingAt(chords, bar, inLastBeat, window, playing)

    /** What to do, in a sentence or three, for each idea. */
    fun practiceText(idea: PracticeIdea, window: AimWindow, mode: FillMode): String = when (idea) {
        PracticeIdea.LAND -> "Play only the ringed notes. They are the notes of the chord playing now, so they always fit. When the chord changes, the rings move. Follow them."
        PracticeIdea.AIM -> "In the ${window.label} before a change, the next chord's notes appear. Teal notes are in both chords, so they're the smoothest place to cross over. Hold one through the change and hear it fit both."
        PracticeIdea.FILL -> if (mode == FillMode.BEAT_FOUR)
            "Strum the chord for three beats. On beat 4 the backing drops out: play two or three notes, and end on a note of the next chord. Here's one to start with, then make up your own."
        else
            "Strum along for three bars. In the 4th bar the backing drops out: play a short riff, and end on a note of the chord that comes back in. Here's one to start with, then make up your own."
    }

    /** The chord a fill leads into: after this bar, or after the quiet 4th bar. */
    fun fillInto(chords: List<Chord>, bar: Int, mode: FillMode): Chord {
        val from = if (mode == FillMode.FOURTH_BAR) bar / 4 * 4 + 3 else bar
        return chords[(from + 1) % chords.size]
    }

    /** The labels under Aim and Fill: the four beats, or the four bars with the quiet one last. */
    fun beatLabels(idea: PracticeIdea, mode: FillMode): List<String> = when {
        idea == PracticeIdea.FILL && mode == FillMode.BEAT_FOUR -> listOf("1 strum", "2 strum", "3 strum", "4 fill")
        idea == PracticeIdea.FILL -> listOf("Bar 1", "Bar 2", "Bar 3", "Bar 4 fill")
        else -> listOf("1", "2", "3", "4")
    }

    /** Which of those four cells is lit now: the beat, or for a 4th-bar fill, the bar. */
    fun beatLit(idea: PracticeIdea, mode: FillMode, bar: Int, beat: Int): Int =
        if (idea == PracticeIdea.FILL && mode == FillMode.FOURTH_BAR) bar % 4 else beat

    /**
     * Every dot on the neck for an idea. [aiming] adds the next chord's notes (also those outside
     * the scale); [fillInto] numbers a fill into that chord, in the order to play it.
     */
    fun practiceSpots(key: Key, choice: ScaleChoice, chord: Chord, next: Chord?, aiming: Boolean, fillInto: Chord?): List<FretSpot> {
        val scale = Fretboard.spots(key.notesFor(choice), key.tonic)
        val fill = fillInto?.let { Fills.example(key, choice, it) }.orEmpty()
            .withIndex().associate { (i, spot) -> (spot.string to spot.fret) to i + 1 }
        fun spot(s: Fretboard.Spot, outside: Boolean): FretSpot {
            val ring = ChordChange.ring(s.note.pitchClass, chord, next, aiming)
            return FretSpot(s.string, s.fret, s.midi, s.note.name, s.isRoot,
                inChord = ring == Ring.NOW, inNext = ring == Ring.NEXT, inBoth = ring == Ring.BOTH,
                outside = outside, number = fill[s.string to s.fret])
        }
        val inScale = scale.map { it.note.pitchClass }.toSet()
        val extra = if (aiming && next != null) Fretboard.spots(next.notes.filter { it.pitchClass !in inScale }, key.tonic) else emptyList()
        return extra.map { spot(it, outside = true) } + scale.map { spot(it, outside = false) }
    }

    /** The note names of [chord], root first. */
    fun noteNames(chord: Chord): List<String> = ChordChange.names(chord)

    /** The notes [chord] shares with [other]. */
    fun sharedNotes(chord: Chord, other: Chord): Set<String> = ChordChange.shared(chord, other)

    // ---- Grow it into a song

    fun addableTypes(): List<SectionType> = PartSuggestions.ADDABLE

    /** Three ideas for a part's chords, each with why it works. */
    fun partSuggestions(song: SongDraft, type: SectionType): List<Progression> {
        val verse = song.progression ?: return emptyList()
        val feel = song.feel ?: return emptyList()
        return PartSuggestions.forPart(type, verse, feel, song.key?.mode == Mode.MINOR)
    }

    /** A new part's starting length: two rounds, or four for a one- or two-chord idea. */
    fun startingBars(progression: Progression): Int = progression.bars.size * if (progression.bars.size <= 2) 4 else 2

    /** "4 chords, round twice". */
    fun lengthText(bars: Int, roundLength: Int): String = PartSuggestions.lengthText(bars, roundLength)

    /** No part longer than 8 rounds, or 32 bars for short ones. */
    fun maxBars(roundLength: Int): Int = maxOf(roundLength * 8, 32)

    /** A part's chords in one line: "Am F C G". */
    fun partChords(song: SongDraft, part: Part): String {
        val key = song.key ?: return ""
        return part.progression.chordsIn(key).joinToString(" ") { it.shortSymbol }
    }

    fun chordsText(progression: Progression, key: Key): String = progression.chordsIn(key).joinToString("  ") { it.shortSymbol }

    fun isLoop(song: SongDraft, part: Part): Boolean = part.id == song.loop?.id

    fun part(song: SongDraft, entry: OrderEntry): Part? = song.part(entry.partId)

    fun barsOf(song: SongDraft, entry: OrderEntry): Int = song.barsOf(entry)

    /** The bars of each block in the song order. */
    fun lengths(song: SongDraft): List<Int> = song.barsPerSection()

    /** "The song · 40 bars · about 2:15". */
    fun timelineTitle(song: SongDraft): String {
        val bars = song.barsPerSection().sum()
        val seconds = bars * 4 * 60 / song.tempo.coerceAtLeast(1)
        return "The song · ${SongSummary.plural(bars, "bar")} · about ${seconds / 60}:${(seconds % 60).toString().padStart(2, '0')}"
    }

    /** The chords of one block of the order, repeated to fill its length. */
    fun blockChords(song: SongDraft, index: Int): List<Chord> = song.order.getOrNull(index)?.let(song::chordsOf).orEmpty()
}
