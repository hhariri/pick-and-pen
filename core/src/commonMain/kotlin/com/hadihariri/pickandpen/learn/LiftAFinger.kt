package com.hadihariri.pickandpen.learn

/**
 * Chords, "Change one note, change the chord": why lifting one finger from E gives Em or E7.
 * Lifting a finger never removes a note; the string rings open instead, which is a lower note.
 */
object LiftAFinger {
    const val INTRO = "Start from E. Lifting a finger doesn't take a note away. That string still rings, just open, and the open string is a lower note."

    /** The G string on its own: held at the 1st fret (G#), or lifted (open G). */
    const val G_STRING = 3
    const val HELD_TEXT = "Held, the G string plays G#, the 3. Lift the finger and it drops one fret, to G: the open string."
    const val LIFTED_TEXT = "Lifted, the G string rings open: G. One fret lower than G#, so the 3 has become a b3."

    /** What changed going from E to each shape, one line per point, in order. Index 0 is E itself. */
    val beforeAfter = listOf(
        listOf("Every string rings: E, B, E, G#, B, E. Try Em or E7 to see what lifting one finger does."),
        listOf(
            "G string: G# (3) becomes G (b3).",
            "Still three notes, E, G and B. One changed, and that one note makes it minor.",
        ),
        listOf(
            "Open E plays E on three strings: the low E, the D string's 2nd fret and the high e. It only needs one.",
            "Lift the D string finger: that spare E drops 2 frets to D, 10 frets above the root, the b7.",
            "Now there are four kinds of note: E, G#, B and D.",
        ),
    )

    const val TAKEAWAY = "Fewer fingers isn't fewer notes. Every string still rings. Lifting a finger only changes which note it rings."
}
