package com.hadihariri.sketchpad.song

import com.hadihariri.sketchpad.theory.Mode

/**
 * Suggests chorus progressions that contrast with your verse.
 *
 * The rules of thumb a songwriter would use:
 * 1. Start the chorus on a different chord from the verse, so it's obvious a new section began.
 * 2. Starting away from the home chord (on IV or bVI, say) gives the chorus a lift.
 * 3. Bring in a chord the verse doesn't use, for a change of colour.
 *
 * Each candidate scores a point per rule it meets; the best three come back, with the reasons spelled out.
 */
object ChorusSuggestions {

    fun forVerse(verse: Progression, feel: Feel): List<Progression> {
        val verseBars = verse.bars
        return candidates(feel)
            .filter { it != verseBars }
            .map { bars -> bars to score(bars, verseBars) }
            .sortedByDescending { it.second }
            .take(3)
            .map { (bars, _) -> Progression(bars.joinToString(" – "), bars, reasons(bars, verseBars)) }
    }

    private fun isHome(numeral: String) = numeral.trimEnd('7') in setOf("I", "i")

    private fun newChords(bars: List<String>, verse: List<String>) = bars.distinct().filter { it !in verse }

    private fun score(bars: List<String>, verse: List<String>): Int {
        var score = 0
        if (bars.first() != verse.first()) score += 2
        if (!isHome(bars.first())) score += 1
        if (newChords(bars, verse).isNotEmpty()) score += 1
        return score
    }

    private fun reasons(bars: List<String>, verse: List<String>): String = buildList {
        if (bars.first() != verse.first()) {
            add("Your verse starts on ${verse.first()} and this starts on ${bars.first()}, so the chorus clearly sounds like a new section.")
        } else {
            add("It starts on the same chord as your verse, then goes somewhere different.")
        }
        if (!isHome(bars.first())) add("Starting away from the home chord gives it a lift.")
        val fresh = newChords(bars, verse)
        if (fresh.isNotEmpty()) add("It brings in ${fresh.joinToString(" and ")}, which the verse doesn't use.")
    }.joinToString(" ")

    private fun candidates(feel: Feel): List<List<String>> = when {
        feel == Feel.BLUESY -> listOf(
            listOf("IV7", "IV7", "I7", "I7", "V7", "IV7", "I7", "V7"),
            listOf("IV7", "I7", "IV7", "I7", "V7", "V7", "I7", "V7"),
            listOf("I7", "I7", "IV7", "IV7", "V7", "IV7", "I7", "V7"),
            listOf("I7", "I7", "I7", "I7", "IV7", "IV7", "I7", "I7", "V7", "IV7", "I7", "V7"),
        )
        feel.key.mode == Mode.MAJOR -> listOf(
            listOf("IV", "V", "I", "vi"),
            listOf("IV", "I", "V", "vi"),
            listOf("vi", "IV", "I", "V"),
            listOf("IV", "V", "iii", "vi"),
            listOf("I", "V", "vi", "IV"),
            listOf("ii", "IV", "I", "V"),
        )
        else -> listOf(
            listOf("bVI", "bVII", "i", "i"),
            listOf("bIII", "bVII", "bVI", "bVII"),
            listOf("bVI", "bIII", "bVII", "i"),
            listOf("iv", "bVII", "bIII", "bVI"),
            listOf("i", "bVI", "bIII", "bVII"),
            listOf("bVI", "iv", "i", "V7"),
        )
    }
}
