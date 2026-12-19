package com.hadihariri.pickandpen.learn

/**
 * The learning path, in order. Each lesson is a handful of pages you explore at your own pace:
 * nothing to pass or fail. Intervals comes first because chords are built from intervals.
 */
data class LearnLesson(val id: String, val title: String, val subtitle: String, val pages: Int)

object Learn {
    val intervals = LearnLesson("intervals", "Intervals", "The distances every chord and scale is built from", 8)
    val chords = LearnLesson("chords", "Chords", "Take chords apart, then build your own", 8)

    val keys = LearnLesson("keys", "Keys", "How a key picks its notes and chords", 6)

    val bars = LearnLesson("bars", "Bars and beats", "Count beats and bars, the way songs are measured", 5)

    val path = listOf(intervals, chords, keys, bars)

    fun lesson(id: String): LearnLesson = path.first { it.id == id }
}
