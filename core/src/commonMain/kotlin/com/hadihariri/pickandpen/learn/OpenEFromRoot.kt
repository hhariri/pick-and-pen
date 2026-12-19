package com.hadihariri.pickandpen.learn

/**
 * Chords, "Where the three notes come from": open E's G# and B worked out from the root with the
 * distances from Intervals, first along one string, then string by string through the shape.
 */
object OpenEFromRoot {
    /** One distance counted up the low E string from the open E. */
    data class Count(val label: String, val frets: Int, val note: String, val text: String)

    val counts = listOf(
        Count("3", 4, "G#", "Count 4 frets up from E: F, F#, G, G#. G# is 4 frets above the root, so it's the 3."),
        Count("5", 7, "B", "Count 7 frets up from E: F, F#, G, G#, A, A#, B. B is 7 frets above the root, so it's the 5."),
    )

    /** One string of the open E shape: where it is, its note and job, and how you'd find it from the root. */
    data class StringRow(val string: Int, val fret: Int, val label: String, val note: String, val where: String, val how: String)

    val rows = listOf(
        StringRow(0, 0, "R", "E", "Low E, open", "The root."),
        StringRow(1, 2, "5", "B", "A string, 2nd fret", "The 5: next string from the root, 2 frets toward the body."),
        StringRow(2, 2, "R", "E", "D string, 2nd fret", "The root again, an octave up: two strings over, 2 frets toward the body."),
        StringRow(3, 1, "3", "G#", "G string, 1st fret", "The 3: next string from that E, 1 fret back toward the nut."),
        StringRow(
            4, 0, "5", "B", "B string, open",
            "The 5 again. Counted from the E on the D string, it lands on the G string's 4th fret, which is the same note as the open B: the G to B exception.",
        ),
        StringRow(5, 0, "R", "E", "High e, open", "The root, two octaves up."),
    )

    /** A, C# and E: the same recipe from another root, on the A string. */
    val fromA = listOf(45, 49, 52)
}
