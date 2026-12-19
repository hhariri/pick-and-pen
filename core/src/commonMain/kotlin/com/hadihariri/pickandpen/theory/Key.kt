package com.hadihariri.pickandpen.theory

import kotlinx.serialization.Serializable

enum class Mode(
    /** Semitone gaps between the seven scale notes (the last gap gets you back to the tonic). */
    val steps: List<Int>,
) {
    /** W W H W W W H */
    MAJOR(listOf(2, 2, 1, 2, 2, 2, 1)),

    /** Natural minor: W H W W H W W */
    MINOR(listOf(2, 1, 2, 2, 1, 2, 2)),
}

/**
 * A key, such as D major or B minor.
 */
@Serializable
data class Key(val tonic: Note, val mode: Mode) {

    /**
     * The seven notes of the scale, each on its own letter.
     * That "one note per letter" rule is what makes D major come out as F# and C# rather than Gb and Db.
     */
    val scale: List<Note> by lazy {
        var pitch = tonic.pitchClass
        List(7) { degree ->
            val note = Note.spell(tonic.letter.plus(degree), pitch)
            pitch += mode.steps[degree]
            note
        }
    }

    /** The major key that shares this key's notes (for B minor, that's D major). */
    val relativeMajor: Key
        get() = if (mode == Mode.MAJOR) this else Key(scale[2], Mode.MAJOR)

    /** The minor key that shares this key's notes (for D major, that's B minor). */
    val relativeMinor: Key
        get() = if (mode == Mode.MINOR) this else Key(scale[5], Mode.MINOR)

    /** How many sharps (positive) or flats (negative) are in the key signature. */
    val signature: Int get() = scale.sumOf { it.accidental }

    val name: String get() = "${tonic.name} ${if (mode == Mode.MAJOR) "major" else "minor"}"

    override fun toString() = name

    companion object {
        fun major(tonic: String) = Key(Note.parse(tonic), Mode.MAJOR)
        fun minor(tonic: String) = Key(Note.parse(tonic), Mode.MINOR)
    }
}
