package com.hadihariri.pickandpen.learn

/**
 * Intervals, "Counting onto the next string": how far an interval reaches once it carries on onto the
 * next string, worked out in three stages the page steps through. The root is A, low E string, 5th fret.
 *
 * The rule underneath: stepping up a string covers 5 frets (the A string starts where the E string's
 * 5th fret is), so count the interval's frets, take 5 off per string crossed, and move by what's left.
 * From this root the crossings are E to A and A to D, so the G to B exception never comes into it.
 */
object CountAcross {
    const val ROOT_STRING = 0
    const val ROOT_FRET = 5

    enum class Stage(val title: String) { COUNT_ALONG("Count along"), CROSS("Cross a string"), WHATS_LEFT("Use what's left") }

    /** One string for the 3, b3 and 5; two for the b7 and octave, which would land behind the nut otherwise. */
    fun stringsCrossed(interval: FirstInterval): Int = if (interval.frets >= 10) 2 else 1

    /** Frets left over after the crossing: positive is toward the body, negative back toward the nut. */
    fun leftOver(interval: FirstInterval): Int = interval.frets - 5 * stringsCrossed(interval)

    /** Where the interval lands: (string, fret). */
    fun landing(interval: FirstInterval): Pair<Int, Int> = stringsCrossed(interval) to ROOT_FRET + leftOver(interval)
    fun landingString(interval: FirstInterval): Int = stringsCrossed(interval)
    fun landingFret(interval: FirstInterval): Int = ROOT_FRET + leftOver(interval)

    /**
     * The count along the low E drawn in pieces for the Cross stage: (from fret, to fret, label).
     * One piece per string crossed ("5 = next string"), then whatever is left over, if any.
     */
    fun crossPieces(interval: FirstInterval): List<Triple<Int, Int, String>> {
        val crossed = stringsCrossed(interval)
        val pieces = (0 until crossed).map { i ->
            Triple(ROOT_FRET + 5 * i, ROOT_FRET + 5 * (i + 1), if (i == 0) "5 = next string" else "5 more")
        }
        val left = leftOver(interval)
        val end = ROOT_FRET + 5 * crossed
        return if (left > 0) pieces + Triple(end, end + left, "$left left") else pieces
    }

    fun crossPieceFrom(interval: FirstInterval, index: Int): Int = crossPieces(interval)[index].first
    fun crossPieceTo(interval: FirstInterval, index: Int): Int = crossPieces(interval)[index].second
    fun crossPieceLabel(interval: FirstInterval, index: Int): String = crossPieces(interval)[index].third
    fun crossPieceCount(interval: FirstInterval): Int = crossPieces(interval).size

    fun countAlong(interval: FirstInterval): String =
        "${name(interval).replaceFirstChar { it.uppercase() }} is ${interval.frets} frets along the E string."

    fun cross(interval: FirstInterval): String {
        val n = interval.frets
        val left = leftOver(interval)
        return if (stringsCrossed(interval) == 1) {
            if (left >= 0) "Moving to the A string covers 5 of those $n frets. That leaves $left."
            else "Moving to the A string covers 5 frets, but ${name(interval)} is only $n. That's ${-left} too many."
        } else {
            "Moving up two strings, to the D string, covers 5 + 5 = 10 of those $n frets. " +
                if (left == 0) "That leaves nothing over." else "That leaves $left."
        }
    }

    fun whatsLeft(interval: FirstInterval): String {
        val (string, fret) = landing(interval)
        val left = leftOver(interval)
        val where = "${Tuning.NAMES[string]} string, ${ordinal(fret)} fret"
        return when {
            left > 0 -> "So go $left ${frets(left)} toward the body from the root's fret: $where."
            left < 0 -> "So go ${-left} ${frets(-left)} back toward the nut from the root's fret: $where."
            else -> "So stay on the root's fret: $where."
        }
    }

    private fun name(interval: FirstInterval) = if (interval == FirstInterval.OCTAVE) "an octave" else "a ${interval.label}"
    private fun frets(n: Int) = if (n == 1) "fret" else "frets"
}

/**
 * Intervals, "The one exception: G to B". Every neighbouring pair of strings is 5 frets apart except
 * G to B, which is 4, so a move that crosses it lands one fret further toward the body. Two examples
 * of the same interval, a 5 above A, one either side of the exception.
 */
object GToB {
    data class Example(
        val name: String,
        val rootString: Int,
        val rootFret: Int,
        val fiveString: Int,
        val fiveFret: Int,
        val text: String,
    )

    val examples = listOf(
        Example(
            "D to G", 2, 7, 3, 9,
            "Root A on the D string, 7th fret. Crossing from D to G takes off 5, so the 5 is 2 frets toward the body: G string, 9th fret.",
        ),
        Example(
            "G to B", 3, 2, 4, 5,
            "Root A on the G string, 2nd fret. Crossing from G to B takes off only 4, so the 5 is 3 frets toward the body: B string, 5th fret.",
        ),
    )
}

/** 1st, 2nd, 3rd, 4th ... 11th, 12th, 13th ... 21st. */
fun ordinal(n: Int): String {
    val suffix = if (n % 100 in 11..13) "th" else when (n % 10) { 1 -> "st"; 2 -> "nd"; 3 -> "rd"; else -> "th" }
    return "$n$suffix"
}
