package com.hadihariri.pickandpen.song

import com.hadihariri.pickandpen.theory.Mode

/**
 * Chords to suggest for a new part, three at a time, each with a one-line reason that fits the
 * part's job: a chorus lifts, an intro sets the key, a solo leaves room, an outro settles home.
 * The chorus uses [ChorusSuggestions]; the rest are built from your verse.
 */
object PartSuggestions {

    /** The part types you can add. The verse is the loop, so there's always exactly one. */
    val ADDABLE = listOf(SectionType.CHORUS, SectionType.INTRO, SectionType.SOLO, SectionType.OUTRO)

    fun forPart(type: SectionType, verse: Progression, feel: Feel, minor: Boolean): List<Progression> = when (type) {
        SectionType.CHORUS -> chorus(verse, feel)
        SectionType.INTRO -> intro(verse, minor)
        SectionType.SOLO -> solo(verse, minor)
        SectionType.OUTRO -> outro(verse, minor)
        SectionType.VERSE -> listOf(verse)
    }

    private fun chorus(verse: Progression, feel: Feel): List<Progression> {
        val shared = ChorusSuggestions.intro(verse, feel)
        return ChorusSuggestions.forVerse(verse, feel).map { it.copy(why = it.why.ifBlank { shared ?: "A change of colour from the verse." }) }
    }

    /** The chord the verse calls home (A7 in a blues), or the plain I or i. */
    private fun home(verse: Progression, minor: Boolean): String =
        verse.bars.firstOrNull { it.trimEnd('7') in setOf("I", "i") } ?: if (minor) "i" else "I"

    private fun intro(verse: Progression, minor: Boolean): List<Progression> {
        val home = home(verse, minor)
        val half = verse.bars.take((verse.bars.size / 2).coerceAtLeast(1))
        return listOf(
            Progression("From the verse", half, "The first half of your verse, so the song opens with its own sound."),
            Progression("Home, then lead in", listOf(home, verse.bars.last()), "The home chord sets the key, then the verse's last chord leads straight into the verse."),
            Progression("The verse, softer", verse.bars, "The whole verse once, played quietly or on fewer strings. It lets the song settle in."),
        )
    }

    private fun solo(verse: Progression, minor: Boolean): List<Progression> {
        val home = home(verse, minor)
        val other = verse.bars.firstOrNull { it != home } ?: if (minor) "bVII" else "IV"
        return listOf(
            Progression("Over the verse", verse.bars, "Plenty of solos go over the verse chords, and you already know where the good notes are."),
            Progression("Two-chord vamp", listOf(home, other), "Just two chords going back and forth. Fewer changes leave more room to play."),
            Progression("Verse, slowed down", verse.bars.flatMap { listOf(it, it) }, "Your verse chords for two bars each, so there's more time on each one to try ideas."),
        )
    }

    private fun outro(verse: Progression, minor: Boolean): List<Progression> {
        val home = home(verse, minor)
        val four = if (minor) "iv" else "IV"
        val end = verse.bars.takeLast(2)
        return listOf(
            Progression("Wind down home", end + listOf(home, home), "The verse's last two chords, then home, and it stays there. It sounds like the end."),
            Progression("The amen ending", listOf(four, four, home, home), "The four chord settling onto home: the soft, final sound of a hymn's amen."),
            Progression("Verse, then home", verse.bars + home, "Your verse once more, with one last bar on the home chord to finish."),
        )
    }

    /** "8 bars, 4 chords round twice". */
    fun lengthText(bars: Int, chords: Int): String {
        val rounds = bars / chords
        val times = when (rounds) { 1 -> "once"; 2 -> "round twice"; else -> "round $rounds times" }
        val chordWord = if (chords == 1) "1 chord" else "$chords chords"
        return "$chordWord, $times"
    }

    fun isMinor(mode: Mode) = mode == Mode.MINOR
}
