package com.hadihariri.pickandpen.learn

import com.hadihariri.pickandpen.theory.Chord
import com.hadihariri.pickandpen.theory.ChordQuality
import com.hadihariri.pickandpen.theory.Note

/**
 * Where your fingers go for a chord, one entry per string.
 *
 * Unlike the scale fretboard (high E first, like tab), shapes are listed low E first, because that's
 * how chord shapes are usually written: A7 is "x02020". `null` is a muted string, 0 an open one.
 *
 * The shape only says where your fingers are. What each note *does* is worked out from the chord
 * and the tuning, never typed in by hand, so the labels can't be wrong.
 */
data class ChordShape(val chord: Chord, val frets: List<Int?>) {

    init {
        require(frets.size == STRINGS) { "A shape needs one entry per string, got ${frets.size}" }
    }

    /** The shape written the usual way, e.g. "x02020". */
    val code: String get() = frets.joinToString("") { it?.toString() ?: "x" }

    /** The same, spaced out for reading aloud: "X 0 2 0 2 0". */
    val spaced: String get() = frets.joinToString(" ") { it?.toString() ?: "X" }

    /** MIDI notes that sound, low to high. */
    val midi: List<Int> get() = frets.mapIndexedNotNull { string, fret -> fret?.let { OPEN_LOW_FIRST[string] + it } }

    /** What every sounding string does in this chord. A string whose note isn't in the chord gets a null interval. */
    val sounding: List<Sounding>
        get() = frets.mapIndexedNotNull { string, fret ->
            fret?.let {
                val midi = OPEN_LOW_FIRST[string] + it
                Sounding(string, it, midi, Interval.of(chord, midi.mod(12)))
            }
        }

    /**
     * Where one finger lies flat across several strings. Only for shapes with no open strings: up the
     * neck, the lowest fret is held by the index finger across every string it covers, and three or
     * more neighbouring strings at the same higher fret are usually one finger too (the 14s in
     * x 12 14 14 14 12). The notes underneath still sound; the barre only says how you hold them.
     */
    val barres: List<Barre>
        get() {
            if (frets.any { it == 0 }) return emptyList()
            val fretted = frets.withIndex().filter { it.value != null }
            if (fretted.isEmpty()) return emptyList()
            val lowest = fretted.minOf { it.value!! }
            val result = mutableListOf<Barre>()
            val atLowest = fretted.filter { it.value == lowest }.map { it.index }
            val from = atLowest.first()
            val to = atLowest.last()
            if (atLowest.size >= 2 && (from..to).all { frets[it] != null }) result += Barre(lowest, from, to)
            // Runs of three or more neighbouring strings at the same higher fret.
            var start = 0
            while (start < STRINGS) {
                val fret = frets[start]
                var end = start
                while (end + 1 < STRINGS && frets[end + 1] == fret) end++
                if (fret != null && fret > lowest && end - start >= 2) result += Barre(fret, start, end)
                start = end + 1
            }
            return result
        }

    fun withFret(string: Int, fret: Int?): ChordShape = copy(frets = frets.toMutableList().also { it[string] = fret })

    /** One finger flat across strings [firstString] to [lastString] (low E is 0) at [fret]. */
    data class Barre(val fret: Int, val firstString: Int, val lastString: Int)

    /** One sounding string: which one, which fret, its MIDI note, and its job (null means it doesn't belong). */
    data class Sounding(val string: Int, val fret: Int, val midi: Int, val interval: Interval?)

    companion object {
        const val STRINGS = 6

        /** Open strings, low E first: E A D G B E. */
        val OPEN_LOW_FIRST = listOf(40, 45, 50, 55, 59, 64)
        val STRING_NAMES_LOW_FIRST = listOf("E", "A", "D", "G", "B", "e")

        /** Reads "x02020" (or "x 0 2 0 2 0"). */
        fun parse(chord: Chord, code: String): ChordShape {
            val cells = code.filterNot { it.isWhitespace() }
            return ChordShape(chord, cells.map { if (it == 'x' || it == 'X') null else it.digitToInt() })
        }
    }
}

/**
 * The open chords most players learn first. The tests check that each one
 * plays exactly its chord's notes, with the root in the bass.
 */
object OpenShapes {
    private fun chord(root: String, quality: ChordQuality) = Chord(Note.parse(root), quality)
    private fun shape(root: String, quality: ChordQuality, code: String) = ChordShape.parse(chord(root, quality), code)

    val all: List<ChordShape> = listOf(
        shape("A", ChordQuality.MAJOR, "x02220"),
        shape("A", ChordQuality.MINOR, "x02210"),
        shape("A", ChordQuality.DOMINANT7, "x02020"),
        shape("A", ChordQuality.MINOR7, "x02010"),
        shape("B", ChordQuality.DOMINANT7, "x21202"),
        shape("C", ChordQuality.MAJOR, "x32010"),
        shape("C", ChordQuality.DOMINANT7, "x32310"),
        shape("D", ChordQuality.MAJOR, "xx0232"),
        shape("D", ChordQuality.MINOR, "xx0231"),
        shape("D", ChordQuality.DOMINANT7, "xx0212"),
        shape("E", ChordQuality.MAJOR, "022100"),
        shape("E", ChordQuality.MINOR, "022000"),
        shape("E", ChordQuality.DOMINANT7, "020100"),
        shape("E", ChordQuality.MINOR7, "020000"),
        shape("G", ChordQuality.MAJOR, "320003"),
        shape("G", ChordQuality.DOMINANT7, "320001"),
    )

    /** The open shape for [symbol], e.g. "A7". */
    operator fun get(symbol: String): ChordShape = all.first { it.chord.symbol == symbol }
}
