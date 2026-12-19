package com.hadihariri.pickandpen.theory

/** Which set of notes to show on the fretboard. */
enum class ScaleChoice(val title: String, val description: String) {
    PENTATONIC(
        "Pentatonic",
        "Five notes that never clash with your chords. The safest place to start a melody or a solo.",
    ),
    BLUES(
        "Blues",
        "Minor pentatonic plus one extra \"blue\" note. Slide into it or bend up to it, but don't sit on it.",
    ),
    FULL(
        "Full scale",
        "All seven notes of the key. More colour, but a couple of them can rub against the chords.",
    ),
}

/**
 * The notes of [choice] in this key, starting from the root.
 *
 * - Pentatonic: the full scale minus the two notes most likely to clash.
 *   Major keeps degrees 1 2 3 5 6, minor keeps 1 3 4 5 7.
 * - Blues: always built on the root as a minor scale (1 b3 4 b5 5 b7). That's what blues players
 *   reach for even over major-key songs: the minor third rubbing against a major chord is the sound.
 */
fun Key.notesFor(choice: ScaleChoice): List<Note> = when (choice) {
    ScaleChoice.FULL -> scale
    ScaleChoice.PENTATONIC ->
        if (mode == Mode.MAJOR) listOf(0, 1, 2, 4, 5).map { scale[it] }
        else listOf(0, 2, 3, 4, 6).map { scale[it] }
    ScaleChoice.BLUES -> {
        val root = tonic.pitchClass
        // (letters above the root, semitones above the root)
        listOf(0 to 0, 2 to 3, 3 to 5, 4 to 6, 4 to 7, 6 to 10).map { (letters, semis) ->
            Note.spell(tonic.letter.plus(letters), root + semis)
        }
    }
}

/**
 * A guitar neck in standard tuning, and where notes fall on it.
 *
 * Strings are numbered the way they're drawn: 0 is the high E at the top, 5 the low E at the bottom.
 * That matches tab, so anything you learn here reads the same way in a tab book.
 */
object Fretboard {
    /** MIDI note of each open string, high E first. */
    val TUNING = listOf(64, 59, 55, 50, 45, 40)
    val STRING_NAMES = listOf("e", "B", "G", "D", "A", "E")
    const val FRETS = 15

    /** Frets that get a dot inlay on most guitars (12 gets two). */
    val INLAYS = setOf(3, 5, 7, 9, 12, 15)

    data class Spot(val string: Int, val fret: Int, val midi: Int, val note: Note, val isRoot: Boolean)

    /** Every place on the neck, up to [frets], where one of [notes] can be played. */
    fun spots(notes: List<Note>, root: Note, frets: Int = FRETS): List<Spot> {
        val byPitch = notes.associateBy { it.pitchClass }
        return TUNING.flatMapIndexed { string, open ->
            (0..frets).mapNotNull { fret ->
                val midi = open + fret
                byPitch[midi.mod(12)]?.let { note ->
                    Spot(string, fret, midi, note, isRoot = note.pitchClass == root.pitchClass)
                }
            }
        }
    }

    /** The fret of [root] on the low E string, where most scale shapes start. */
    fun rootFretOnLowE(root: Note): Int = (root.pitchClass - TUNING.last()).mod(12)
}
