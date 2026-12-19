package com.hadihariri.pickandpen.song

import com.hadihariri.pickandpen.theory.Mode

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

    fun forVerse(verse: Progression, feel: Feel): List<Progression> = build(verse, feel).first

    /**
     * What every suggestion has in common, said once above the cards instead of on each one.
     * Null when they share nothing worth saying.
     */
    fun intro(verse: Progression, feel: Feel): String? {
        val (cards, shared) = build(verse, feel)
        val first = verse.bars.first()
        val lines = buildList {
            if (cards.isNotEmpty() && cards.all { it.bars.first() != first }) {
                add("Your verse starts on $first. Each of these starts somewhere else, so the chorus will clearly sound like a new section.")
            }
            shared.forEach { add(it.group) }
        }
        return lines.takeIf { it.isNotEmpty() }?.joinToString(" ")
    }

    /** One reason, as it reads on a card and as it reads once for all of them. */
    private data class Reason(val card: String, val group: String)

    /** The cards, each with only what's particular to it, and the sentences they'd all have shared. */
    private fun build(verse: Progression, feel: Feel): Pair<List<Progression>, List<Reason>> {
        val verseBars = verse.bars
        val picked = candidates(feel)
            .filter { it != verseBars }
            .map { bars -> bars to score(bars, verseBars) }
            .sortedByDescending { it.second }
            .take(3)
            .map { it.first }
        val sentences = picked.map { reasons(it, verseBars) }
        val shared = if (picked.size > 1) sentences.reduce { a, b -> a.filter { it in b } } else emptyList()
        val cards = picked.zip(sentences).map { (bars, lines) ->
            Progression(bars.joinToString(" – "), bars, lines.filter { it !in shared }.joinToString(" ") { it.card })
        }
        return cards to shared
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

    /** How this chorus opens, moves, what it brings in, how long it is and how it ends, one sentence each. */
    private fun reasons(bars: List<String>, verse: List<String>): List<Reason> = buildList {
        if (bars.first() == verse.first()) {
            add(Reason("It starts on ${bars.first()}, like your verse, then goes somewhere different.", "They all start on ${bars.first()}, like your verse, then go somewhere different."))
        } else {
            add(Reason(opening(bars.first()), "They all open on ${bars.first()}."))
        }
        movement(bars)?.let { add(Reason(it, it)) }
        val fresh = newChords(bars, verse)
        if (fresh.isNotEmpty()) add(Reason("It brings in ${listed(fresh)}, which the verse doesn't use.", "They all bring in ${listed(fresh)}, which the verse doesn't use."))
        when {
            bars.size < verse.size -> add(Reason("At ${bars.size} bars it's shorter than your verse, so it comes round quicker.", "They're all ${bars.size} bars, shorter than your verse, so they come round quicker."))
            bars.size > verse.size -> add(Reason("At ${bars.size} bars it's longer than your verse, so it has room to build.", "They're all ${bars.size} bars, longer than your verse, so they have room to build."))
        }
        add(Reason(ending(bars.last()), endingForAll(bars.last())))
    }

    private fun listed(chords: List<String>) =
        if (chords.size < 3) chords.joinToString(" and ") else chords.dropLast(1).joinToString(", ") + " and " + chords.last()

    private fun movement(bars: List<String>): String? = when {
        bars.size >= 4 && bars[0] == bars[2] && bars[1] == bars[3] && bars[0] != bars[1] ->
            "It rocks back and forth between ${bars[0]} and ${bars[1]}."
        bars.size >= 2 && bars[0] == bars[1] -> "It stays on ${bars[0]} for two bars before moving, so it takes its time."
        else -> path(bars)
    }

    /** The chords between the first and the last, or for a long one, the bar where it first gets home. */
    private fun path(bars: List<String>): String? {
        val middle = bars.drop(1).dropLast(1).fold(listOf<String>()) { acc, c -> if (acc.lastOrNull() == c) acc else acc + c }
        if (middle.isEmpty()) return null
        if (middle.size <= 2) return "On the way it goes through ${middle.joinToString(", then ")}."
        val home = bars.indexOfFirst(::isHome)
        return if (home > 0) "It gets home at bar ${home + 1}." else null
    }

    private fun opening(numeral: String): String = when (numeral.trimEnd('7')) {
        "I", "i" -> "It opens on the home chord, so the change comes from where it goes next."
        "IV" -> "It opens on $numeral, a step away from home, so it lifts straight away."
        "iv" -> "It opens on $numeral, a darker step away from home."
        "V" -> "It opens on $numeral, already leaning back toward home."
        "ii" -> "It opens on the minor $numeral, gentle, and climbs from there."
        "iii" -> "It opens on the minor $numeral, soft and a little unsettled."
        "vi" -> "It opens on the minor $numeral, a more wistful start than the verse."
        "bVI" -> "It opens on $numeral, a big major chord that lifts the minor key."
        "bIII" -> "It opens on $numeral, the brightest chord a minor key has."
        "bVII" -> "It opens on $numeral, open and rolling."
        else -> "It opens on $numeral."
    }

    private fun endingForAll(numeral: String): String = when (numeral.trimEnd('7')) {
        "I", "i" -> "They all end at home, so they feel settled before the next section."
        "V" -> "They all end on $numeral, which pulls you back into the next verse."
        else -> "They all end on $numeral."
    }

    private fun ending(numeral: String): String = when (numeral.trimEnd('7')) {
        "I", "i" -> "It ends at home, so it feels settled before the next section."
        "V" -> "It ends on $numeral, which pulls you back into the next verse."
        "vi" -> "It ends on the minor $numeral, soft and unresolved."
        "IV", "iv" -> "It ends on $numeral, hanging open."
        else -> "It ends on $numeral, so it rolls straight back round."
    }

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
