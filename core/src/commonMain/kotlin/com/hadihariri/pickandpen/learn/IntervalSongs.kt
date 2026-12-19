package com.hadihariri.pickandpen.learn

/**
 * Names for each distance, and a well-known tune for each one, going up and going down, to help you
 * hear it. Checked against ear-training reference lists (Musicca's interval song chart, and Maxim's
 * Guitar Workshop for going down). Index = frets apart, 1 to 12.
 */
object IntervalSongs {
    private val UP = listOf(
        null, "the Jaws theme", "Happy Birthday", "Smoke on the Water", "When the Saints Go Marching In",
        "Here Comes the Bride", "The Simpsons theme", "Twinkle Twinkle Little Star", "In My Life",
        "the NBC chimes", "the Star Trek theme", "Take On Me", "Somewhere Over the Rainbow",
    )
    private val DOWN = listOf(
        null, "Für Elise", "Mary Had a Little Lamb", "Hey Jude", "Swing Low, Sweet Chariot",
        "Eine Kleine Nachtmusik", "YYZ by Rush", "The Flintstones theme", "the Love Story theme",
        "Man in the Mirror", "Watermelon Man", "I Love You by Cole Porter", "Willow Weep for Me",
    )

    /** "Sounds like: Hey Jude." for [frets] apart, going [down] or up. Null for 0, or past an octave. */
    fun soundsLike(frets: Int, down: Boolean): String? =
        (if (down) DOWN else UP).getOrNull(frets)?.let { "Sounds like: $it." }

    /** "Minor third", "Octave", "Same note". */
    fun title(frets: Int): String =
        Distance.name(frets).removePrefix("a ").removePrefix("an ").removePrefix("the ").replaceFirstChar { it.uppercase() }

    /** Page 2's big line: "Minor third", or "Minor third, down" when the other note is below the root. */
    fun heading(distance: Int): String = when {
        distance == 0 -> "Same note"
        distance < 0 -> "${title(-distance)}, down"
        else -> title(distance)
    }

    /** "3 frets · written b3". */
    fun detail(frets: Int): String = "$frets fret${if (frets == 1) "" else "s"} · written ${Distance.label(frets)}"

    const val LABELS = "The short label is the interval's number: 3 for a third, 5 for a fifth. A b in front means one fret lower, so b3 is a 3 brought down a fret."

    // Intervals go both ways.

    const val BOTH_WAYS = "So far the second note has been above the root. It can be below it too. Going down 3 frets is still a minor third, the same distance with the same name. Your ear hears it differently though, so each direction has its own songs."
    const val UP_FROM_E = "Up from E"
    const val DOWN_FROM_E = "Down from E"

    /** Pick a distance: 1 to 12 frets. */
    val distances: List<Int> = (1..12).toList()
}
