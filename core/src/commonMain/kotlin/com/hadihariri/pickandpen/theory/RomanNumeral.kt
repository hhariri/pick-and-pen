package com.hadihariri.pickandpen.theory

/**
 * A chord written as a Roman numeral, like "IV", "bVI" or "V7", so a progression can be
 * written once and played in any key.
 *
 * How to read one:
 * - The numeral (I to VII) is the scale degree, counted up from the key's root.
 * - Upper case is a major chord, lower case is minor. "°" makes it diminished.
 * - A "7" adds a seventh: "V7" is a dominant 7th, "ii7" a minor 7th.
 * - A "b" or "#" in front moves the root down or up a semitone from where the MAJOR scale puts it.
 *   That's the usual convention, so in a minor key you'll see "bIII", "bVI" and "bVII".
 */
data class RomanNumeral(
    val text: String,
    /** 1 to 7 */
    val degree: Int,
    /** Semitones above the key's root. */
    val semitones: Int,
    val quality: ChordQuality,
) {
    /** The actual chord this numeral means in [key]: "bVI" in A minor is F. */
    fun chordIn(key: Key): Chord {
        val letter = key.tonic.letter.plus(degree - 1)
        val root = Note.spell(letter, key.tonic.pitchClass + semitones)
        return Chord(root, quality)
    }

    override fun toString() = text

    companion object {
        private val ROMANS = listOf("VII", "III", "VI", "IV", "II", "V", "I") // longest first, so "VII" wins over "V"
        private val ROMAN_DEGREE = mapOf("I" to 1, "II" to 2, "III" to 3, "IV" to 4, "V" to 5, "VI" to 6, "VII" to 7)
        private val MAJOR_SCALE = listOf(0, 2, 4, 5, 7, 9, 11)

        fun parse(text: String): RomanNumeral {
            var rest = text
            var shift = 0
            while (rest.startsWith("b") || rest.startsWith("#")) {
                shift += if (rest[0] == 'b') -1 else 1
                rest = rest.drop(1)
            }
            val roman = ROMANS.firstOrNull { rest.uppercase().startsWith(it) }
                ?: error("'$text' doesn't start with a Roman numeral")
            val written = rest.take(roman.length)
            val suffix = rest.drop(roman.length)
            val upper = written == written.uppercase()

            val quality = when {
                suffix == "°" || suffix == "dim" -> ChordQuality.DIMINISHED
                suffix == "+" -> ChordQuality.AUGMENTED
                suffix == "7" && upper -> ChordQuality.DOMINANT7
                suffix == "7" -> ChordQuality.MINOR7
                suffix.isEmpty() && upper -> ChordQuality.MAJOR
                suffix.isEmpty() -> ChordQuality.MINOR
                else -> error("Don't know the suffix '$suffix' in '$text'")
            }
            val degree = ROMAN_DEGREE.getValue(roman)
            return RomanNumeral(text, degree, MAJOR_SCALE[degree - 1] + shift, quality)
        }
    }
}
