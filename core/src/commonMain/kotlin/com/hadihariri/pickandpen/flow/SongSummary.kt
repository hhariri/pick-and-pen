package com.hadihariri.pickandpen.flow

import com.hadihariri.pickandpen.storage.SavedSong

/** The words the songs list shows for each song. */
object SongSummary {
    private const val DAY = 24 * 60 * 60 * 1000L

    /** "Sad · Am F C G · 70 BPM": the feel, the loop's chords (each once) and the tempo. */
    fun detail(song: SavedSong): String {
        val draft = song.state.song
        val key = draft.key
        val chords = if (key == null) emptyList() else draft.progression?.chordsIn(key)?.map { it.shortSymbol }?.distinct().orEmpty()
        return listOfNotNull(
            draft.feel?.title,
            chords.takeIf { it.isNotEmpty() }?.joinToString(" "),
            "${draft.tempo} BPM",
        ).joinToString(" · ")
    }

    /** "Loop · aiming for the next chord · today" or "Song · 4 parts · 40 bars · yesterday". */
    fun status(song: SavedSong, now: Long): String {
        val draft = song.state.song
        val shape = when {
            draft.progression == null -> "Just started"
            draft.isSong -> "Song · ${plural(draft.parts.size, "part")} · ${plural(draft.barsPerSection().sum(), "bar")}"
            else -> "Loop · ${draft.practice.doing}"
        }
        return "$shape · ${whenEdited(song.updatedAt, now)}"
    }

    /** "today", "yesterday", "3 days ago", "2 weeks ago". "earlier" when there's no time kept. */
    fun whenEdited(then: Long, now: Long): String {
        // Songs moved over from older versions by an early build of the list were stamped 0 (1970).
        if (then <= 0) return "earlier"
        val days = ((now - then).coerceAtLeast(0) / DAY).toInt()
        return when {
            days == 0 -> "today"
            days == 1 -> "yesterday"
            days < 14 -> "$days days ago"
            days < 60 -> "${days / 7} weeks ago"
            else -> "${days / 30} months ago"
        }
    }

    fun plural(n: Int, word: String) = if (n == 1) "1 $word" else "$n ${word}s"
}
