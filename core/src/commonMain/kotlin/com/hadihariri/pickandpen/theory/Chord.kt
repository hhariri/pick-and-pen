package com.hadihariri.pickandpen.theory

enum class ChordQuality(
    /** Semitones above the root for the third and the fifth. */
    val third: Int,
    val fifth: Int,
    /** What gets written after the root name: "" for C, "m" for Cm, "dim" for Cdim. */
    val suffix: String,
    /** Semitones to the seventh, for four-note chords. Null for plain triads. */
    val seventh: Int? = null,
) {
    MAJOR(4, 7, ""),
    MINOR(3, 7, "m"),
    DIMINISHED(3, 6, "dim"),
    AUGMENTED(4, 8, "aug"),

    /** A major chord plus a flat 7th (A7). The sound of the blues, and of a V chord pulling home. */
    DOMINANT7(4, 7, "7", seventh = 10),

    /** A minor chord plus a flat 7th (Am7). Softer, jazzier minor. */
    MINOR7(3, 7, "m7", seventh = 10),
}

/** A chord: root, third and fifth (a triad), plus a seventh for 7th chords. */
data class Chord(val root: Note, val quality: ChordQuality) {

    val symbol: String get() = root.name + quality.suffix

    /** Compact form for tight spaces: diminished written as ° (C#° instead of C#dim). */
    val shortSymbol: String
        get() = if (quality == ChordQuality.DIMINISHED) root.name + "°" else symbol

    /** The chord's notes, spelled properly: the third is two letters above the root, the fifth four, the seventh six. */
    val notes: List<Note>
        get() = listOfNotNull(
            root,
            Note.spell(root.letter.plus(2), root.pitchClass + quality.third),
            Note.spell(root.letter.plus(4), root.pitchClass + quality.fifth),
            quality.seventh?.let { Note.spell(root.letter.plus(6), root.pitchClass + it) },
        )

    /**
     * MIDI note numbers for a guitar-ish voicing (middle C is 60, low E on a guitar is 40).
     *
     * The root goes in the bass, somewhere between low E (40) and D# (51), the range of the
     * bottom two strings. Above it: the fifth, the root an octave up, then the third and fifth
     * again. Five notes, spread out like a barre chord, so it sounds full rather than like
     * three piano keys squashed together.
     * For a 7th chord the seventh replaces the doubled root, like an open E7 or A7 shape.
     */
    val voicing: List<Int>
        get() {
            val bass = 40 + (root.pitchClass - 4).mod(12)
            return listOf(
                bass,
                bass + quality.fifth,
                bass + (quality.seventh ?: 12),
                bass + 12 + quality.third,
                bass + 12 + quality.fifth,
            )
        }

    override fun toString() = symbol

    companion object {
        /** Works out the quality from the gaps between three stacked notes. */
        fun fromNotes(root: Note, third: Note, fifth: Note): Chord {
            val t = (third.pitchClass - root.pitchClass).mod(12)
            val f = (fifth.pitchClass - root.pitchClass).mod(12)
            val quality = ChordQuality.entries.firstOrNull { it.third == t && it.fifth == f && it.seventh == null }
                ?: error("$root $third $fifth is not a triad we know")
            return Chord(root, quality)
        }
    }
}

/**
 * A chord's job inside a key, written as a Roman numeral.
 * Upper case for major chords (IV), lower case for minor (ii), lower case plus ° for diminished (vii°).
 */
data class DiatonicChord(
    /** 1 to 7 */
    val degree: Int,
    val chord: Chord,
) {
    val numeral: String
        get() {
            val base = ROMAN[degree - 1]
            return when (chord.quality) {
                ChordQuality.MAJOR -> base
                ChordQuality.MINOR -> base.lowercase()
                ChordQuality.DIMINISHED -> base.lowercase() + "°"
                ChordQuality.AUGMENTED -> "$base+"
                ChordQuality.DOMINANT7 -> "${base}7"
                ChordQuality.MINOR7 -> base.lowercase() + "7"
            }
        }

    private companion object {
        val ROMAN = listOf("I", "II", "III", "IV", "V", "VI", "VII")
    }
}

/**
 * The seven chords that live in a key.
 *
 * Each one is built by stacking every other note of the scale on top of a scale note:
 * root, skip one, third, skip one, fifth. Using only scale notes is what "diatonic" means.
 */
fun Key.diatonicChords(): List<DiatonicChord> = scale.indices.map { i ->
    DiatonicChord(
        degree = i + 1,
        chord = Chord.fromNotes(scale[i], scale[(i + 2) % 7], scale[(i + 4) % 7]),
    )
}
