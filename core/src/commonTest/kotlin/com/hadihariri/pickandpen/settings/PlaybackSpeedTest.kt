package com.hadihariri.pickandpen.settings

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PlaybackSpeedTest {
    @Test
    fun `relaxed keeps the original pace`() {
        assertEquals(1400L, PlaybackSpeed.RELAXED.gap(1400))
        assertEquals(84, PlaybackSpeed.RELAXED.previewTempo(84))
    }

    @Test
    fun `the default is faster than before`() {
        val default = Settings().playbackSpeed
        assertTrue(default.gap(1400) < 1400)
        assertTrue(default.previewTempo(84) > 84)
    }

    @Test
    fun `previews never go past the cap`() {
        assertEquals(PlaybackSpeed.MAX_PREVIEW_TEMPO, PlaybackSpeed.QUICK.previewTempo(180))
    }
}
