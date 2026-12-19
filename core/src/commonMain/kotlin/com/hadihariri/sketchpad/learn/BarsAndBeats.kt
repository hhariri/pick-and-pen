package com.hadihariri.sketchpad.learn

import kotlin.math.roundToInt

/**
 * The Bars and beats lesson: the pulse, how beats group into bars, a chord per bar, how long a song
 * is, and counting in three. The words and the arithmetic live here so both apps say the same thing.
 */
object BarsAndBeats {
    // 1. A beat is the pulse.
    const val PULSE = "Most music has a steady pulse underneath, the thing you tap your foot to. Each tap is a beat. Tempo is how fast the beats come, counted in beats per minute: BPM."
    val tempos = listOf(60, 80, 100, 120, 140)
    const val TAP_ALONG = "Tap along"
    const val TAP_HINT = "Start the click, then tap the button with it. It lights up gold when your tap lands on a beat."

    /** The click: a higher note on the 1 so the start of each bar stands out. */
    const val CLICK = 76
    const val CLICK_ONE = 81
    const val START = "Start the click"
    const val STOP = "Stop"

    fun beatMillis(bpm: Int): Long = 60_000L / bpm

    /** Whether a tap [sinceBeat] milliseconds after the last click is close enough to a beat to count. */
    fun onTheBeat(sinceBeat: Long, bpm: Int): Boolean {
        val gap = beatMillis(bpm)
        val off = minOf(sinceBeat % gap, gap - sinceBeat % gap)
        return off <= 90
    }

    fun tempoText(bpm: Int): String = when (bpm) {
        60 -> "60 BPM: one beat a second."
        else -> "$bpm BPM: a beat every ${formatSeconds(60.0 / bpm)} seconds."
    }

    // 2. Beats come in groups.
    const val GROUPS = "Count along and you'll find the beats fall into groups, usually of four: 1 2 3 4, 1 2 3 4. The 1 feels strongest, as if the group starts there. One group is a bar. When music is in 4/4, the top 4 means four beats to a bar."
    const val FOUR_FOUR = "4/4: four beats, each one a quarter note. For now, the top number is the one that matters."

    // 3. One chord per bar.
    const val CHORD_PER_BAR = "Chords usually change on the 1. Play C, Am, F and G, one per bar, and count 4 on each. That's a 4-bar progression, the same 4 bars you see on the Compose cards."
    const val TWO_PER_BAR = "Two chords per bar"
    const val TWO_PER_BAR_TEXT = "Now the chord changes on the 1 and on the 3. Two chords share each bar, so the same four chords fit in 2 bars."
    val loop = listOf("C", "Am", "F", "G")
    const val LOOP_TEMPO = 90

    /** The loop's chords as notes to strum, low to high. */
    fun loopNotes(): List<List<Int>> = loop.map { InAKey.chord(it).voicing }

    /** Which chord of [loop] sounds on [beat] of [bar], with [perBar] chords to a bar of [beats]. */
    fun chordAt(bar: Int, beat: Int, beats: Int, perBar: Int): Int = (bar * perBar + beat / (beats / perBar)) % loop.size

    // 4. How long is a song?
    const val HOW_LONG = "Count bars, not seconds. A verse is often 8 bars: a 4-bar progression played twice. Songs come in 4s and 8s because ears expect phrases to come round in even groups."
    val barCounts = listOf(4, 8, 16)
    val speeds = listOf("Slow" to 70, "Medium" to 100, "Fast" to 130)

    fun lengthText(bars: Int, bpm: Int, beats: Int = 4): String {
        val barSeconds = beats * 60.0 / bpm
        val total = (bars * barSeconds).roundToInt()
        return "At $bpm BPM, one bar of $beats lasts ${formatSeconds(barSeconds)} seconds, so $bars bars is about $total seconds."
    }

    // 5. Not everything is in 4.
    const val THREES = "Some music counts in threes: 1 2 3, 1 2 3. That's 3/4, the feel of a waltz. Same chords, different sway."
    val meters = listOf(4, 3)
    fun meterName(beats: Int) = "$beats/4"

    /** 1.5, 0.75, 2.4: one or two decimals, no trailing zeros. */
    private fun formatSeconds(seconds: Double): String {
        val hundredths = (seconds * 100).roundToInt()
        val whole = hundredths / 100
        val frac = hundredths % 100
        return when {
            frac == 0 -> "$whole"
            frac % 10 == 0 -> "$whole.${frac / 10}"
            else -> "$whole.${frac.toString().padStart(2, '0')}"
        }
    }
}
