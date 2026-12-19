package com.hadihariri.pickandpen.ios

import com.hadihariri.pickandpen.learn.ChordNamer
import com.hadihariri.pickandpen.learn.ChordShape
import com.hadihariri.pickandpen.learn.Distance
import com.hadihariri.pickandpen.learn.FirstInterval
import com.hadihariri.pickandpen.learn.Interval
import com.hadihariri.pickandpen.learn.Learn
import com.hadihariri.pickandpen.learn.LearnLesson
import com.hadihariri.pickandpen.learn.NamedChord
import com.hadihariri.pickandpen.learn.OpenShapes
import com.hadihariri.pickandpen.learn.Tuning
import com.hadihariri.pickandpen.learn.intervals
import com.hadihariri.pickandpen.learn.noteFor
import com.hadihariri.pickandpen.song.RhythmPattern
import com.hadihariri.pickandpen.song.RhythmPatterns
import com.hadihariri.pickandpen.theory.Chord
import com.hadihariri.pickandpen.theory.ChordQuality
import com.hadihariri.pickandpen.theory.Note
import com.hadihariri.pickandpen.storage.nextLesson as nextOnPath

/**
 * What the SwiftUI lessons ask the shared Kotlin code. In Swift it's `Learning.shared`,
 * e.g. `Learning.shared.noteName(midi: 45)`.
 *
 * Like [Music], these are thin wrappers. The real logic (intervals, tuning, chord shapes, naming what
 * you hold) is the same code the Compose lessons use. The wrappers hand it over as plain numbers,
 * strings and small data classes, because Swift can't see Kotlin extension properties or nullable Ints well.
 *
 * Strings are numbered low E first (0) to high e (5), as everywhere in the lessons.
 */
object Learning {

    // ---- The path

    fun lessons(): List<LearnLesson> = Learn.path

    fun lesson(id: String): LearnLesson = Learn.lesson(id)

    /** The first lesson you haven't finished, or null when they're all done. */
    fun nextLesson(done: Set<String>): LearnLesson? = nextOnPath(done)

    /** 1 for the first lesson on the path, 2 for the next, and so on. */
    fun number(lesson: LearnLesson): Int = Learn.path.indexOf(lesson) + 1

    // ---- Notes, distances and the tuning

    fun noteName(midi: Int): String = Distance.noteName(midi)

    fun midi(string: Int, fret: Int): Int = Tuning.midi(string, fret)

    fun stringName(string: Int): String = Tuning.NAMES[string]

    /** The short label for a distance in frets, e.g. 4 → "3", 3 → "b3", 12 → "8". */
    fun label(frets: Int): String = Distance.label(frets)

    /** The full name for a distance, e.g. 4 → "a major third". */
    fun distanceName(frets: Int): String = Distance.name(frets)

    fun firstIntervals(): List<FirstInterval> = FirstInterval.entries

    /** See [Tuning.across]. -1 instead of null when it's off the neck. */
    fun across(string: Int, fret: Int, frets: Int, across: Int): Int = Tuning.across(string, fret, frets, across) ?: -1

    // ---- Chords

    fun chord(root: String, quality: ChordQuality): Chord = Chord(Note.parse(root), quality)

    /** The recipe as labels, root first, e.g. ["R", "b3", "5", "b7"]. */
    fun recipe(chord: Chord): List<String> = chord.intervals.map { it.label }

    /** The chord's notes, e.g. ["A", "C", "E"]. */
    fun notes(chord: Chord): List<String> = chord.notes.map { it.name }

    /** The chord's note for a label, spelled the way the chord spells it (G# in E, not Ab). Null if it has none. */
    fun noteFor(chord: Chord, label: String): String? =
        Interval.entries.firstOrNull { it.label == label }?.let { chord.noteFor(it)?.name }

    /** The job a note does in [chord], e.g. "b3", or null if the note isn't in it. */
    fun jobOf(chord: Chord, midi: Int): String? = Interval.of(chord, midi.mod(12))?.label

    /** An open shape by its symbol, e.g. "E7". */
    fun openShape(symbol: String): ChartShape = OpenShapes[symbol].toChart()

    /** Any shape, low E first. -1 is a muted string. */
    fun shape(chord: Chord, frets: List<Int>): ChartShape = ChordShape(chord, frets.map { it.takeIf { f -> f >= 0 } }).toChart()

    /** Names what you're holding, taking the lowest note as the root. Null if you hold nothing. */
    fun nameHeld(midi: List<Int>): NamedChord? = ChordNamer.name(midi)

    /** A plain ringing pattern: each chord strummed once a bar. */
    fun ringPattern(): RhythmPattern = RhythmPatterns.RING

    private fun ChordShape.toChart() = ChartShape(
        chord = chord,
        symbol = chord.symbol,
        frets = frets.map { it ?: -1 },
        notes = sounding.map { ChartNote(it.string, it.fret, it.midi, it.interval?.label ?: "?") },
        midi = midi,
        spaced = spaced,
        barres = barres.map { ChartBarre(it.fret, it.firstString, it.lastString) },
    )
}

/** A chord shape ready to draw. [frets] is low E first, with -1 for a muted string. */
data class ChartShape(
    val chord: Chord,
    val symbol: String,
    val frets: List<Int>,
    /** Every string that sounds, with its job in the chord ("?" if the note doesn't belong). */
    val notes: List<ChartNote>,
    /** MIDI notes that sound, low to high. */
    val midi: List<Int>,
    /** The shape spaced out, e.g. "X 0 2 2 2 0". */
    val spaced: String,
    /** Fingers laid flat across several strings. The notes under them still sound. */
    val barres: List<ChartBarre>,
)

/** One finger flat across strings [firstString] to [lastString] (low E is 0) at [fret]. */
data class ChartBarre(val fret: Int, val firstString: Int, val lastString: Int)

data class ChartNote(val string: Int, val fret: Int, val midi: Int, val label: String)
