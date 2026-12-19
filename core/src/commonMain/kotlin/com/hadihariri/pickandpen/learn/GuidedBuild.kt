package com.hadihariri.pickandpen.learn

/**
 * Chords, "Build it from the root": A minor built one job at a time before the free version.
 * Each step lights up one more job on the neck. Nothing is marked wrong; any dot can be held.
 */
object GuidedBuild {
    const val ROOT = "A"

    /** One step: its chip title, what it says, and which jobs are lit on the neck by then. */
    data class Step(val title: String, val text: String, val shown: List<String>)

    val steps = listOf(
        Step(
            "1. Find the root",
            "Every chord starts from its root. Here are all the As in the first 7 frets. Tap the lowest one, the open A string, to hold it.",
            listOf("R"),
        ),
        Step(
            "2. Add the b3",
            "A minor needs a b3, 3 frets above A. That's C. Hold one C on a higher string: the B string's 1st fret is easiest.",
            listOf("R", "b3"),
        ),
        Step(
            "3. Add the 5",
            "Now the 5, 7 frets above A: E. Hold the D string's 2nd fret, and let the open high e ring too, since it's also E.",
            listOf("R", "b3", "5"),
        ),
        Step(
            "4. Hear what you built",
            "You're holding A, C and E: R, b3 and 5. That's A minor. You've just found the open Am shape yourself.",
            listOf("R", "b3", "5"),
        ),
    )

    /** Where the steps lead: open Am, string to fret (the low E is left out). */
    val suggested = mapOf(1 to 0, 2 to 2, 3 to 2, 4 to 1, 5 to 0)

    const val TRY_YOUR_OWN = "Hold one note per string. Put the root lowest, then add the other jobs anywhere you can reach."
}
