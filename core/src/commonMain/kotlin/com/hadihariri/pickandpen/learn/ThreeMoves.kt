package com.hadihariri.pickandpen.learn

/**
 * Chords, "Three moves that work on any chord": the rules of thumb behind E to Em and E to E7,
 * each shown on several open shapes so it reads as a rule, not a one-off.
 */
object ThreeMoves {
    /** One before and after: two open shapes and what moved between them. */
    data class Change(val from: String, val to: String, val text: String) {
        val before: ChordShape get() = OpenShapes[from]
        val after: ChordShape get() = OpenShapes[to]
        /** The string whose note changed. */
        val string: Int get() = (0..5).first { before.frets[it] != after.frets[it] }
        val name: String get() = "$from to $to"
    }

    data class Move(val title: String, val rule: String, val changes: List<Change>)

    const val INTRO = "E to Em and E to E7 weren't one-offs. The same moves work on other shapes, because they're about jobs, not fingers."

    val moves = listOf(
        Move(
            "Make it minor",
            "Find the 3 and pull it one fret toward the nut. It becomes the b3.",
            listOf(
                Change("E", "Em", "G string: the 3 (G#) drops to the open G, the b3."),
                Change("A", "Am", "B string: the 3 (C#) moves from the 2nd fret to the 1st, C, the b3."),
                Change("D", "Dm", "High e: the 3 (F#) moves from the 2nd fret to the 1st, F, the b3."),
            ),
        ),
        Move(
            "Add a 7",
            "Most shapes have the root two or three times. Take one you can spare and pull it two frets toward the nut. It becomes the b7.",
            listOf(
                Change("E", "E7", "D string: a spare root (E) drops 2 frets to the open D, the b7."),
                Change("A", "A7", "G string: a spare root (A) drops 2 frets to the open G, the b7."),
                Change("D", "D7", "B string: a spare root (D) moves from the 3rd fret to the 1st, C, the b7."),
                Change("G", "G7", "High e: a spare root (G) moves from the 3rd fret to the 1st, F, the b7."),
            ),
        ),
        Move(
            "Minor to m7",
            "The same move on a minor shape: a spare root, two frets back, becomes the b7.",
            listOf(
                Change("Em", "Em7", "D string: a spare root (E) drops 2 frets to the open D, the b7."),
                Change("Am", "Am7", "G string: a spare root (A) drops 2 frets to the open G, the b7."),
            ),
        ),
    )

    const val KEEP_THE_BASS = "Never move the lowest root. The lowest note is heard as the root, so it anchors the chord's name."
    const val NO_ROOM = "Sometimes there's no room to pull back. In C, the spare root is on the B string's 1st fret, with nowhere to go. So C7 adds a finger instead: a b7 on the G string's 3rd fret."
    val noRoom = Change("C", "C7", NO_ROOM)
    const val LIFT_OR_MOVE = "If the move lands on an open string, you just lift a finger. Otherwise you move it to the new fret. Either way, it's one note changing job."
}
