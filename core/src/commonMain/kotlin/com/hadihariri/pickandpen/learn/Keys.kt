package com.hadihariri.pickandpen.learn

import com.hadihariri.pickandpen.theory.Chord
import com.hadihariri.pickandpen.theory.ChordQuality
import com.hadihariri.pickandpen.theory.Key
import com.hadihariri.pickandpen.theory.Note
import com.hadihariri.pickandpen.theory.diatonicChords

/**
 * The Keys lesson: the 12 notes, how a key picks 7 of them, the chords that come out, what the
 * numbers (I, ii, V7, bVII) mean, and the same pattern from another root. Everything here is
 * computed from the theory package, so the words and the notes can't drift apart.
 */
object Keys {
    /** The 12 notes from E, as the low E string plays them, sharps first. */
    val SHARP_NAMES = listOf("C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B")
    private val FLAT_NAMES = listOf("C", "Db", "D", "Eb", "E", "F", "Gb", "G", "Ab", "A", "Bb", "B")

    /** Both names of a pitch class: ["F#", "Gb"] for an in-between note, ["F"] for a plain one. */
    fun namesOf(pitchClass: Int): List<String> {
        val pc = pitchClass.mod(12)
        return if (SHARP_NAMES[pc] == FLAT_NAMES[pc]) listOf(SHARP_NAMES[pc]) else listOf(SHARP_NAMES[pc], FLAT_NAMES[pc])
    }

    /** The name of a fret on one string, sharps first. */
    fun nameAt(string: Int, fret: Int): String = SHARP_NAMES[Tuning.midi(string, fret).mod(12)]

    /** What a fret's names say, for the "twelve notes" page. */
    fun fretText(string: Int, fret: Int): String {
        val names = namesOf(Tuning.midi(string, fret))
        val where = if (fret == 0) "The open string" else "Fret $fret"
        return if (names.size == 2) {
            "$where: ${names[0]} or ${names[1]}. A fret above ${names[0].first()} and a fret below ${names[1].first()}, so it has both names."
        } else {
            "$where: ${names[0]}. A plain letter, one name."
        }
    }

    const val TWELVE_INTRO = "Twelve frets, twelve notes, then E again, an octave up."
    const val TWO_NAMES = "An in-between note has two names: F# is a fret above F, and Gb is a fret below G. Same fret, same sound."
    const val NO_GAP = "E to F and B to C have nothing in between. They're one fret apart."

    // A key picks 7 of the 12.

    /** C major on the A string from the 3rd fret: the frets of C D E F G A B C. */
    const val SCALE_STRING = 1
    const val SCALE_START = 3

    fun scaleFrets(key: Key = Key.major("C"), startFret: Int = SCALE_START): List<Int> =
        key.mode.steps.runningFold(startFret) { fret, step -> fret + step }

    const val PICK_SEVEN = "Start on C and step 2, 2, 1, 2, 2, 2, 1 frets. You land on C D E F G A B C. That pattern is the major scale, and its seven notes are the key of C."
    const val NO_SHARPS = "In C, the pattern lands only on plain letters, so there are no sharps."

    // Every note gets a chord.

    data class KeyChord(val numeral: String, val chord: Chord, val notes: List<String>) {
        val kind: String get() = when (chord.quality) {
            ChordQuality.MAJOR -> "major"
            ChordQuality.MINOR -> "minor"
            else -> "diminished"
        }
    }

    fun chordsOf(key: Key): List<KeyChord> = key.diatonicChords().map { d ->
        KeyChord(d.numeral, d.chord, d.chord.notes.map { it.name })
    }

    /** Close-voiced MIDI notes for a triad, root between C3 and B3. */
    fun midiOf(chord: Chord): List<Int> {
        val root = 48 + chord.root.pitchClass
        return listOf(root, root + chord.quality.third, root + chord.quality.fifth) +
            listOfNotNull(chord.quality.seventh?.let { root + it })
    }

    fun midiOf(key: Key): List<Int> {
        var midi = 48 + key.tonic.pitchClass
        return listOf(midi) + key.mode.steps.map { midi += it; midi }
    }

    const val EVERY_OTHER = "Each chord takes a note of the key, skips one, takes one, skips one, takes one. C, skip D, E, skip F, G: C E G."
    const val SEVEN_DECIDE = "You don't choose which come out major or minor. The seven notes decide."
    const val ODD_ONE = "Bdim is the odd one out, and songs rarely use it."

    // Numbers instead of names.

    const val NUMBERS_INTRO = "Songs are often written as numbers, not chord names. The number is the chord's place in the key: C is I, Dm is ii, Em is iii, F is IV, G is V, Am is vi, Bdim is vii°."
    const val CASE = "Capitals mean major: I, IV, V. Lower case means minor: ii, iii, vi. The ° marks the odd one out, the diminished chord."
    const val TRAVEL = "Numbers travel. I–V–vi–IV is C–G–Am–F in C, and G–D–Em–C in G. Same song, different key."
    val travelling = listOf("I", "V", "vi", "IV")
    const val SEVEN_MARK = "A 7, as in V7, adds a b7, just like E7 in Chords."
    const val FLAT_MARK = "A b in front, as in bVII, means a chord built a fret below the key's own note. It's borrowed from outside the key, on purpose."
    const val MINOR_HOME = "In a minor key, home is i (lower case), and the numbers count from there."

    /** I–V–vi–IV spelled out in [key]. */
    fun travelIn(key: Key): List<String> {
        val chords = chordsOf(key)
        return travelling.map { n -> chords.first { it.numeral == n }.chord.symbol }
    }

    // Home and away.

    const val HOME = "C feels like home. G pulls back toward it, and F steps away and back. That's why I, IV and V turn up in so many songs."
    const val RELATIVE = "Am, the vi, is C's minor neighbour. It shares two notes with C."
    const val COMPOSE_USES = "Compose suggests progressions from these."

    // Same pattern, new key.

    val keys = listOf(Key.major("C"), Key.major("G"), Key.major("D"))

    fun sharpsIn(key: Key): List<String> = key.scale.filter { it.accidental > 0 }.map { it.name }

    fun keyText(key: Key): String {
        val sharps = sharpsIn(key)
        val notes = (key.scale + key.tonic).joinToString(" ") { it.name }
        val chords = chordsOf(key).filter { it.kind != "diminished" }.joinToString(", ") { it.chord.symbol }
        val signature = when (sharps.size) {
            0 -> "The pattern lands only on plain letters, so ${key.tonic.name} major has no sharps."
            1 -> "The pattern lands on ${sharps[0]}, not ${sharps[0].first()}. So ${key.tonic.name} major has one sharp."
            else -> "The pattern lands on ${sharps.joinToString(" and ")}. So ${key.tonic.name} major has ${COUNTS.getOrElse(sharps.size) { "${sharps.size}" }} sharps."
        }
        return "$notes. $signature Its chords are $chords."
    }

    private val COUNTS = listOf("no", "one", "two", "three", "four", "five", "six", "seven")

    // Same pattern, new key: the C strip shows what changed, a row from the root shows the steps didn't.

    const val COMPARED_WITH_C = "Compared with C"
    const val STEPS = "2 2 1 2 2 2 1"

    /** The notes of [key] that C major doesn't have. */
    fun addedIn(key: Key): List<String> {
        val c = Key.major("C").scale.map { it.pitchClass }.toSet()
        return key.scale.filter { it.pitchClass !in c }.map { it.name }
    }

    fun addedText(key: Key): String {
        val fresh = addedIn(key)
        return if (fresh.isEmpty()) "This is C itself: seven plain letters, no sharps."
        else "New in ${key.tonic.name}: ${fresh.joinToString(" and ")}. The other ${COUNTS[7 - fresh.size]} are the same as C."
    }

    fun startingFrom(key: Key) = "Starting from ${key.tonic.name}"

    /** The scale written from its own root, root again at the top: D E F# G A B C# D. */
    fun fromRoot(key: Key): List<String> = (key.scale + key.tonic).map { it.name }

    const val SAME_PATTERN = "Every key is the same pattern from a different root. That's how a song can move up or down and still sound like itself."
}

/**
 * Chords, "Hear it in a song": why C, Am, F and G go together (all their notes come from the same
 * seven), and what an outsider like F# sounds like.
 */
object InAKey {
    val key = Key.major("C")
    val loop = listOf("C", "Am", "F", "G")
    const val OUTSIDER = "F#"
    const val REPLACES = "G"

    fun chord(symbol: String): Chord {
        val minor = symbol.endsWith("m")
        return Chord(Note.parse(symbol.removeSuffix("m")), if (minor) ChordQuality.MINOR else ChordQuality.MAJOR)
    }

    /** Pitch classes of the key's seven notes. */
    val keyPitches: Set<Int> get() = key.scale.map { it.pitchClass }.toSet()

    fun pitchesOf(symbol: String): Set<Int> = chord(symbol).notes.map { it.pitchClass }.toSet()

    fun outsideNotes(symbol: String): List<String> = chord(symbol).notes.filter { it.pitchClass !in keyPitches }.map { it.name }

    const val WHY_THESE = "Why these four? Every note in them comes from the same seven: C D E F G A B."
    const val NEIGHBOURS = "Neighbours share notes. C and Am share C and E. Am and F share A and C. Only one note changes, so the move sounds smooth."
    const val OUTSIDER_TEXT = "It sounds like it came from another song. That's not wrong: songs borrow chords on purpose to make a moment stand out. But now you know why it stands out."
    const val NEXT = "Where do those seven notes come from? That's the next lesson, Keys."
}
