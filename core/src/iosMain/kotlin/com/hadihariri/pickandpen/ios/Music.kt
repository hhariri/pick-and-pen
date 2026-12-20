package com.hadihariri.pickandpen.ios

import com.hadihariri.pickandpen.flow.ChordChange
import com.hadihariri.pickandpen.flow.Ring
import com.hadihariri.pickandpen.audio.LoopRenderer
import com.hadihariri.pickandpen.export.MidiWriter
import com.hadihariri.pickandpen.settings.GuitarSound
import com.hadihariri.pickandpen.settings.PlaybackSpeed
import com.hadihariri.pickandpen.settings.Handedness
import com.hadihariri.pickandpen.song.ChorusSuggestions
import com.hadihariri.pickandpen.song.ChordExplained
import com.hadihariri.pickandpen.song.Feel
import com.hadihariri.pickandpen.song.PatternEvent
import com.hadihariri.pickandpen.song.PlayStyle
import com.hadihariri.pickandpen.song.Progression
import com.hadihariri.pickandpen.song.RhythmPattern
import com.hadihariri.pickandpen.song.RhythmPatterns
import com.hadihariri.pickandpen.song.Section
import com.hadihariri.pickandpen.song.SectionType
import com.hadihariri.pickandpen.song.SongDraft
import com.hadihariri.pickandpen.song.StarterProgressions
import com.hadihariri.pickandpen.song.WhyItWorks
import com.hadihariri.pickandpen.theory.Chord
import com.hadihariri.pickandpen.theory.ChordQuality
import com.hadihariri.pickandpen.theory.CircleOfFifths
import com.hadihariri.pickandpen.theory.DiatonicChord
import com.hadihariri.pickandpen.theory.Fretboard
import com.hadihariri.pickandpen.theory.Key
import com.hadihariri.pickandpen.theory.Mode
import com.hadihariri.pickandpen.theory.ScaleChoice
import com.hadihariri.pickandpen.theory.diatonicChords
import com.hadihariri.pickandpen.theory.notesFor
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import platform.Foundation.NSData
import platform.Foundation.create

/**
 * Questions the SwiftUI screens ask about music, answered by the shared Kotlin code.
 * In Swift it's `Music.shared`, e.g. `Music.shared.starterProgressions(feel: .sad)`.
 *
 * Everything here is a thin wrapper. The real logic (theory, suggestions, explanations, MIDI)
 * is the same code Android, desktop and the web run. The wrappers just hand it over in shapes
 * that are easy to use from Swift: plain lists, strings and small data classes, rather than
 * Kotlin-only things like extension functions, sealed types or default arguments.
 */
object Music {

    // ---- Step 1: feel, key and tempo

    fun feels(): List<Feel> = Feel.entries

    /** The 12 keys you can switch to: same major or minor as [key], listed round the circle of fifths. */
    fun keyChoices(key: Key): List<Key> = (0 until 12).map { CircleOfFifths.keyAt(it, key.mode) }

    /** The key's own chord: what you hear when you pick a feel or a key. */
    fun homeChord(key: Key): Chord = key.diatonicChords().first().chord

    val minTempo: Int get() = SongDraft.MIN_TEMPO
    val maxTempo: Int get() = SongDraft.MAX_TEMPO

    // ---- Steps 2 and 3: progressions

    fun starterProgressions(feel: Feel): List<Progression> = StarterProgressions.forFeel(feel)

    /** Chorus ideas that contrast with the verse. Empty until there's a verse. */
    fun chorusSuggestions(song: SongDraft): List<Progression> {
        val verse = song.progression ?: return emptyList()
        val feel = song.feel ?: return emptyList()
        return ChorusSuggestions.forVerse(verse, feel)
    }

    /** What every chorus idea has in common, said once above them. Null when there's nothing to say. */
    fun chorusIntro(song: SongDraft): String? {
        val verse = song.progression ?: return null
        val feel = song.feel ?: return null
        return ChorusSuggestions.intro(verse, feel)
    }

    fun chords(progression: Progression, key: Key): List<Chord> = progression.chordsIn(key)

    fun sectionTypes(): List<SectionType> = SectionType.entries

    /** A section's chords as one short line, e.g. "Am  F  C  G". */
    fun sectionChords(song: SongDraft, section: Section): String {
        val key = song.key ?: return ""
        return song.progressionFor(section.type)?.chordsIn(key)?.joinToString("  ") { it.shortSymbol }.orEmpty()
    }

    fun totalBars(song: SongDraft): Int = song.barsPerSection().sum()

    /** How long the whole song lasts, as "m:ss". */
    fun lengthText(song: SongDraft): String {
        val seconds = (totalBars(song) * LoopRenderer.barMillis(song.tempo) / 1000).toInt()
        return "${seconds / 60}:${(seconds % 60).toString().padStart(2, '0')}"
    }

    /** Every bar of the song, in order. What the Play step and "play the whole song" loop. */
    fun songChords(song: SongDraft): List<Chord> = song.allChords()

    /** Where bar [bar] (counting from 0 across the whole song) falls: which section, and which bar of it. */
    fun position(song: SongDraft, bar: Int): SongPosition {
        val lengths = song.barsPerSection()
        var start = 0
        var index = 0
        while (index < lengths.lastIndex && bar >= start + lengths[index]) {
            start += lengths[index]
            index++
        }
        return SongPosition(
            sectionIndex = index,
            sectionLabel = song.layout.getOrNull(index)?.type?.label ?: "",
            barInSection = bar - start + 1,
            sectionBars = lengths.getOrElse(index) { 0 },
        )
    }

    // ---- Step 4: rhythm

    fun playStyles(): List<PlayStyle> = PlayStyle.entries

    fun rhythmPatterns(style: PlayStyle): List<RhythmPattern> = RhythmPatterns.forStyle(style)

    fun suits(pattern: RhythmPattern, feel: Feel): Boolean = feel in pattern.suits

    /** The song's rhythm, or one ringing strum per bar if none is picked yet. */
    fun rhythm(song: SongDraft): RhythmPattern = song.rhythm

    /** What to draw for a pattern: one mark per strum or pick, placed on the pattern's grid of slots. */
    fun patternMarks(pattern: RhythmPattern): List<PatternMark> = pattern.events.map { event ->
        val slot = event.tick / pattern.ticksPerSlot
        when (event) {
            is PatternEvent.Strum -> PatternMark(slot, isStrum = true, down = event.down, strings = emptyList())
            is PatternEvent.Pick -> PatternMark(slot, isStrum = false, down = false, strings = event.strings)
        }
    }

    /** The count written under a pattern: "1 & 2 & 3 & 4 &", or "1 · · 2 · ·" for triplets. */
    fun beatLabels(pattern: RhythmPattern): List<String> {
        val perBeat = pattern.slots / 4
        return (0 until pattern.slots).map { slot ->
            when {
                slot % perBeat == 0 -> "${slot / perBeat + 1}"
                perBeat == 2 -> "&"
                else -> "·"
            }
        }
    }

    // ---- Step 5: the fretboard

    fun scaleChoices(): List<ScaleChoice> = ScaleChoice.entries

    /** "A minor pentatonic", "A blues", "A minor scale". */
    fun scaleTitle(key: Key, choice: ScaleChoice): String {
        val mode = key.mode.name.lowercase()
        return when (choice) {
            ScaleChoice.PENTATONIC -> "${key.tonic.name} $mode pentatonic"
            ScaleChoice.BLUES -> "${key.tonic.name} blues"
            ScaleChoice.FULL -> "${key.tonic.name} $mode scale"
        }
    }

    /**
     * Every dot to draw on the neck, with its ring: [chord] is playing now, and [next] is the chord
     * coming next, given only in the last beat before the change (see ChordChange).
     */
    fun fretSpots(key: Key, choice: ScaleChoice, chord: Chord, next: Chord?, showNext: Boolean): List<FretSpot> =
        Fretboard.spots(key.notesFor(choice), key.tonic).map {
            val ring = ChordChange.ring(it.note.pitchClass, chord, next, showNext)
            FretSpot(it.string, it.fret, it.midi, it.note.name, it.isRoot,
                inChord = ring == Ring.NOW, inNext = ring == Ring.NEXT, inBoth = ring == Ring.BOTH)
        }

    fun chordNotesText(chord: Chord): String = ChordChange.notesText(chord)
    fun sharedText(now: Chord, next: Chord): String? = ChordChange.sharedText(now, next)
    fun nextNotesLabel(next: Chord): String = ChordChange.nextLabel(next)
    fun nextLegend(next: Chord): String = ChordChange.nextLegend(next)
    val bothLegend: String get() = ChordChange.BOTH_LEGEND
    val changeTip: String get() = ChordChange.TIP

    val frets: Int get() = Fretboard.FRETS
    val strings: Int get() = Fretboard.TUNING.size

    fun hasInlay(fret: Int): Boolean = fret in Fretboard.INLAYS

    /** The MIDI note at a spot on the neck. String 0 is the high E. */
    fun midiAt(string: Int, fret: Int): Int = Fretboard.TUNING[string] + fret

    /** Where the root sits on the low E string, so the neck can start scrolled to it. */
    fun rootFretOnLowE(key: Key): Int = Fretboard.rootFretOnLowE(key.tonic)

    // ---- Step 6: MIDI export

    fun midiFileName(song: SongDraft): String = MidiWriter.fileName(song)

    /** The song as a Standard MIDI File, ready to write to disk or share. */
    @OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
    fun midiFile(song: SongDraft): NSData {
        val bytes = MidiWriter.write(song)
        return bytes.usePinned { pinned -> NSData.create(bytes = pinned.addressOf(0), length = bytes.size.toULong()) }
    }

    // ---- "Why does this work?" and the circle of fifths

    fun whyChords(song: SongDraft): List<ChordExplained> = WhyItWorks.explain(song)

    fun whySummary(song: SongDraft): String = WhyItWorks.summary(song)

    fun diatonicChords(key: Key): List<DiatonicChord> = key.diatonicChords()

    fun defaultKey(): Key = Key.major("C")

    /** "Relative minor: A minor" or "Relative major: C major". */
    fun relativeKeyLine(key: Key): String = when (key.mode) {
        Mode.MAJOR -> "Relative minor: ${key.relativeMinor.name}"
        Mode.MINOR -> "Relative major: ${key.relativeMajor.name}"
    }

    /** "C: C E G". */
    fun chordNotesLine(chord: Chord): String = "${chord.symbol}: ${chord.notes.joinToString(" ")}"

    /** What's written in the middle of the wheel: "Am" and "no sharps or flats", "D" and "2 sharps". */
    fun wheelCentre(key: Key): String {
        val sig = key.signature
        val signature = when {
            sig > 0 -> "$sig sharp${if (sig > 1) "s" else ""}"
            sig < 0 -> "${-sig} flat${if (sig < -1) "s" else ""}"
            else -> "no sharps\nor flats"
        }
        return "${key.tonic.name}${if (key.mode == Mode.MINOR) "m" else ""}\n$signature"
    }

    /**
     * The twelve slices of the circle of fifths, clockwise from C at the top, each with its major key
     * (outer ring) and relative minor (inner ring), worked out for [selectedKey].
     * Pass [song] to ring the chords it uses; null rings nothing.
     */
    fun wheel(selectedKey: Key, song: SongDraft?): List<WheelSlice> {
        val numeralBySymbol = selectedKey.diatonicChords().associate { it.chord.symbol to it.numeral }
        val marked = song?.let { s ->
            WhyItWorks.explain(s)
                .filter { it.chord.quality != ChordQuality.DIMINISHED }
                .map { it.chord.root.pitchClass to (it.chord.quality.third == 3) }
                .toSet()
        }.orEmpty()

        fun ringKey(key: Key): WheelKey {
            val minor = key.mode == Mode.MINOR
            val label = key.tonic.name + if (minor) "m" else ""
            val numeral = numeralBySymbol[label]
            return WheelKey(
                key = key,
                label = label,
                numeral = numeral,
                isSelected = key == selectedKey,
                inKey = numeral != null,
                isHome = numeral == "I" || numeral == "i",
                marked = (key.tonic.pitchClass to minor) in marked,
            )
        }

        return (0 until 12).map { position ->
            WheelSlice(
                position = position,
                major = ringKey(CircleOfFifths.keyAt(position, Mode.MAJOR)),
                minor = ringKey(CircleOfFifths.keyAt(position, Mode.MINOR)),
            )
        }
    }

    // ---- Settings

    fun handednessOptions(): List<Handedness> = Handedness.entries

    fun guitarSounds(): List<GuitarSound> = GuitarSound.entries

    fun playbackSpeeds(): List<PlaybackSpeed> = PlaybackSpeed.entries

    /** The chord Settings plays so you can compare the guitars: A minor. */
    fun sampleChord(): Chord = homeChord(Key.minor("A"))
}

/** Where a bar falls in the song: section 2 ("Chorus"), bar 3 of 4. [sectionIndex] counts from 0. */
data class SongPosition(val sectionIndex: Int, val sectionLabel: String, val barInSection: Int, val sectionBars: Int)

/**
 * One strum or pick in a rhythm pattern, on a grid of [RhythmPattern.slots] per bar.
 * Strums go [down] or up. Picks list which [strings] sound, 0 being the bass.
 */
data class PatternMark(val slot: Int, val isStrum: Boolean, val down: Boolean, val strings: List<Int>)

/** One dot on the fretboard. String 0 is the high E (drawn at the top, like tab). */
data class FretSpot(
    val string: Int,
    val fret: Int,
    val midi: Int,
    val name: String,
    val isRoot: Boolean,
    /** In the chord playing now only: a white ring. */
    val inChord: Boolean,
    /** Only in the next chord, in the last beat, with the setting on: a dashed ring. */
    val inNext: Boolean = false,
    /** In this chord and the next, in the last beat before the change: a teal ring. */
    val inBoth: Boolean = false,
    /** Outside the scale, shown only because the next chord has it: an empty dot. */
    val outside: Boolean = false,
    /** Its place in a fill to try, from 1, or null. */
    val number: Int? = null,
)

/** One slice of the circle of fifths: a major key and its relative minor. Position 0 is C, at the top. */
data class WheelSlice(val position: Int, val major: WheelKey, val minor: WheelKey)

/** A key on the wheel, and how to draw it for the key that's picked. */
data class WheelKey(
    val key: Key,
    val label: String,
    /** Its Roman numeral in the picked key, or null if it isn't one of that key's chords. */
    val numeral: String?,
    val isSelected: Boolean,
    val inKey: Boolean,
    val isHome: Boolean,
    /** Ringed in white: one of the song's chords. */
    val marked: Boolean,
)
