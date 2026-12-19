package com.hadihariri.pickandpen.song

import com.hadihariri.pickandpen.theory.Key

/**
 * The mood you want the song to have. Picking one sets a sensible starting key and tempo,
 * which you can still change.
 */
enum class Feel(
    val title: String,
    val description: String,
    val key: Key,
    val tempo: Int,
) {
    SAD(
        title = "Sad",
        description = "A minor key, played slowly, with room to breathe.",
        key = Key.minor("A"),
        tempo = 68,
    ),
    BLUESY(
        title = "Bluesy",
        description = "A swinging shuffle. The blues is built on dominant 7th chords, which you'll pick next.",
        key = Key.major("A"),
        tempo = 92,
    ),
    UPLIFTING(
        title = "Uplifting",
        description = "A major key at a brisk pace. G is bright and open on guitar.",
        key = Key.major("G"),
        tempo = 112,
    ),
    EPIC(
        title = "Epic",
        description = "A minor key, slow and wide, with big chords that ring out.",
        key = Key.minor("D"),
        tempo = 76,
    ),
}
