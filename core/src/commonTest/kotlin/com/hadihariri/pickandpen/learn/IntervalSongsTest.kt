package com.hadihariri.pickandpen.learn

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class IntervalSongsTest {
    @Test
    fun namesAndSongsBothWays() {
        assertEquals("Minor third", IntervalSongs.title(3))
        assertEquals("Octave", IntervalSongs.title(12))
        assertEquals("Minor third, down", IntervalSongs.heading(-3))
        assertEquals("Same note", IntervalSongs.heading(0))
        assertEquals("3 frets · written b3", IntervalSongs.detail(3))
        assertEquals("Sounds like: Smoke on the Water.", IntervalSongs.soundsLike(3, down = false))
        assertEquals("Sounds like: Hey Jude.", IntervalSongs.soundsLike(3, down = true))
        assertNull(IntervalSongs.soundsLike(0, down = false))
        (1..12).forEach { f ->
            assertNotNull(IntervalSongs.soundsLike(f, down = false), "up $f")
            assertNotNull(IntervalSongs.soundsLike(f, down = true), "down $f")
        }
        assertEquals("b3 · 3 frets above the root", FirstInterval.FLAT_THIRD.aboveRoot)
    }
}
