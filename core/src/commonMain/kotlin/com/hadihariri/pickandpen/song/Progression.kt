package com.hadihariri.pickandpen.song

import com.hadihariri.pickandpen.theory.Chord
import com.hadihariri.pickandpen.theory.Key
import com.hadihariri.pickandpen.theory.RomanNumeral
import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient

/**
 * A chord progression written in Roman numerals, one chord per bar, so it works in any key.
 */
@Serializable
data class Progression(
    val name: String,
    /** One per bar, e.g. "i", "bVI", "bIII", "bVII". */
    val bars: List<String>,
    /** One or two plain sentences on why it sounds the way it does. */
    val why: String,
) {
    // Worked out from `bars` when needed, so it isn't saved.
    @Transient
    val numerals: List<RomanNumeral> = bars.map(RomanNumeral::parse)


    fun chordsIn(key: Key): List<Chord> = numerals.map { it.chordIn(key) }
}

/**
 * The starter progressions offered for each feel. Minor-key feels use minor-key numerals
 * (i, bIII, bVI, bVII); major-key feels use major ones (I, IV, V, vi).
 */
object StarterProgressions {

    fun forFeel(feel: Feel): List<Progression> = when (feel) {
        Feel.SAD -> listOf(
            Progression(
                "The sad loop",
                listOf("i", "bVI", "bIII", "bVII"),
                "Starts on the minor home chord. The bVI lifts it a little, and the bVII walks you back round to the start.",
            ),
            Progression(
                "Walking down",
                listOf("i", "bVII", "bVI", "V7"),
                "Each chord steps down from the last, then the V7 (major, with a 7th) pulls hard back to i. Very Spanish-sounding.",
            ),
            Progression(
                "Minor and home",
                listOf("i", "iv", "i", "V7"),
                "Just three chords. The iv darkens it, and the V7 creates tension that resolves when the loop comes round.",
            ),
        )

        Feel.BLUESY -> listOf(
            Progression(
                "12-bar blues",
                listOf("I7", "I7", "I7", "I7", "IV7", "IV7", "I7", "I7", "V7", "IV7", "I7", "V7"),
                "The classic. Every chord is a dominant 7th, which is what makes it bluesy rather than happy. The last V7 turns it round to the top.",
            ),
            Progression(
                "Quick-change 12-bar",
                listOf("I7", "IV7", "I7", "I7", "IV7", "IV7", "I7", "I7", "V7", "IV7", "I7", "V7"),
                "Same as the 12-bar, but it jumps to the IV7 in bar 2 for a moment. Keeps the opening from sitting still.",
            ),
            Progression(
                "8-bar blues",
                listOf("I7", "V7", "IV7", "IV7", "I7", "V7", "I7", "V7"),
                "A shorter blues that moves faster. Good when 12 bars feels too long for your idea.",
            ),
        )

        Feel.UPLIFTING -> listOf(
            Progression(
                "The pop four",
                listOf("I", "V", "vi", "IV"),
                "The most-used progression in pop. It starts at home, rises to V, dips into the minor vi, and IV sets up the return.",
            ),
            Progression(
                "Hopeful",
                listOf("vi", "IV", "I", "V"),
                "The same four chords, started on vi. A bit more wistful at first, then it opens up.",
            ),
            Progression(
                "Anthem",
                listOf("I", "bVII", "IV", "I"),
                "The bVII is borrowed from outside the key, and it gives a big, open, stadium-rock sound.",
            ),
        )

        Feel.EPIC -> listOf(
            Progression(
                "Rise and fall",
                listOf("i", "bVI", "bIII", "bVII"),
                "Big minor sound. The bVI and bIII are major chords inside a minor key, which is what gives it the lift.",
            ),
            Progression(
                "Brooding",
                listOf("i", "bVII", "bVI", "bVII"),
                "It rocks between bVI and bVII and never quite lands, so it feels like it could go on forever.",
            ),
            Progression(
                "Dramatic",
                listOf("i", "bVI", "iv", "V7"),
                "Builds through the bVI and iv, then ends on a major V7 that demands to resolve back to i.",
            ),
        )
    }
}
