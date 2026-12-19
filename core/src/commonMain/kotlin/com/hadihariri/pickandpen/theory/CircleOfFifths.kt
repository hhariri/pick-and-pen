package com.hadihariri.pickandpen.theory

/**
 * The circle of fifths: twelve major keys, each a fifth above the one before,
 * with its relative minor sitting just inside it.
 *
 * Going clockwise adds a sharp, going anticlockwise adds a flat.
 * At the bottom (position 6) F# and Gb are the same key, so we pick one spelling per spot,
 * the way most charts do.
 */
object CircleOfFifths {

    /** Major keys clockwise from C at the top. */
    val majorKeys: List<Key> = listOf(
        "C", "G", "D", "A", "E", "B", "F#", "Db", "Ab", "Eb", "Bb", "F",
    ).map(Key::major)

    /** The relative minor of each major key, in the same positions. */
    val minorKeys: List<Key> = majorKeys.map { it.relativeMinor }

    /** Where a key sits on the circle, 0 to 11 (0 is the top). Works for major and minor keys. */
    fun positionOf(key: Key): Int {
        val pc = key.relativeMajor.tonic.pitchClass
        return majorKeys.indexOfFirst { it.tonic.pitchClass == pc }
    }

    fun keyAt(position: Int, mode: Mode): Key =
        if (mode == Mode.MAJOR) majorKeys[position.mod(12)] else minorKeys[position.mod(12)]

    /**
     * The positions holding a key's chords: its own spot and the one either side.
     * Those three slices (outer and inner ring) contain six of the seven diatonic chords.
     * The seventh, the diminished chord, isn't on the circle.
     */
    fun neighbourhood(key: Key): List<Int> {
        val p = positionOf(key)
        return listOf((p - 1).mod(12), p, (p + 1).mod(12))
    }
}
