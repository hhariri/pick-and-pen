package com.hadihariri.pickandpen.learn

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ProgressTest {
    @Test
    fun firstLaunchPointsAtIntervals() {
        val p = Progress()
        assertTrue(p.isFirstLaunch)
        assertEquals(Learn.intervals, p.current)
        assertEquals("Start here", p.status(Learn.intervals))
        assertEquals("After Intervals", p.status(Learn.chords))
        assertEquals("After Chords", p.status(Learn.keys))
    }

    @Test
    fun aLessonInProgressIsWhatYouContinue() {
        val p = Progress(done = setOf("intervals"), pages = mapOf("intervals" to 6, "chords" to 2))
        assertEquals(Learn.chords, p.current)
        assertEquals("Continue Chords", p.continueTitle)
        assertEquals("Page 3 of 8", p.continueDetail)
        assertEquals(2, p.resumePage(Learn.chords))
        assertEquals(0, p.resumePage(Learn.intervals))
        assertEquals("Done ✓", p.status(Learn.intervals))
        assertEquals("Page 3 of 8", p.status(Learn.chords))
        assertEquals("After Chords", p.status(Learn.keys))
    }

    @Test
    fun afterFinishingOneTheNextIsStarted() {
        val p = Progress(done = setOf("intervals", "chords"))
        assertEquals("Start Keys", p.continueTitle)
        assertEquals("Next up", p.status(Learn.keys))
        assertNull(Progress(done = Learn.path.map { it.id }.toSet()).continueTitle)
    }
}
