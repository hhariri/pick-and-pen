package com.hadihariri.pickandpen.learn

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CountAcrossTest {
    private val root = Tuning.midi(CountAcross.ROOT_STRING, CountAcross.ROOT_FRET)

    @Test
    fun `every landing really is the interval above the root`() {
        FirstInterval.entries.forEach { interval ->
            val (string, fret) = CountAcross.landing(interval)
            assertEquals(root + interval.frets, Tuning.midi(string, fret), interval.name)
            assertEquals(Tuning.across(CountAcross.ROOT_STRING, CountAcross.ROOT_FRET, interval.frets, string), fret, interval.name)
        }
    }

    @Test
    fun `the words follow the count`() {
        assertEquals("A 5 is 7 frets along the E string.", CountAcross.countAlong(FirstInterval.FIFTH))
        assertEquals("So go 2 frets toward the body from the root's fret: A string, 7th fret.", CountAcross.whatsLeft(FirstInterval.FIFTH))
        assertEquals("So go 1 fret back toward the nut from the root's fret: A string, 4th fret.", CountAcross.whatsLeft(FirstInterval.THIRD))
        assertEquals("So stay on the root's fret: D string, 5th fret.", CountAcross.whatsLeft(FirstInterval.FLAT_SEVENTH))
        assertEquals("An octave is 12 frets along the E string.", CountAcross.countAlong(FirstInterval.OCTAVE))
    }

    @Test
    fun `both G to B examples are a 5 above A`() {
        GToB.examples.forEach {
            val r = Tuning.midi(it.rootString, it.rootFret)
            assertEquals(9, r.mod(12), it.name) // A
            assertEquals(7, Tuning.midi(it.fiveString, it.fiveFret) - r, it.name)
        }
    }

    @Test
    fun `ordinals`() {
        assertEquals(listOf("1st", "2nd", "3rd", "4th", "11th", "12th", "21st"), listOf(1, 2, 3, 4, 11, 12, 21).map(::ordinal))
    }
}

class OpenEFromRootTest {
    private val e = OpenShapes["E"]

    @Test
    fun `the rows match the open E shape and its jobs`() {
        assertEquals(e.sounding.size, OpenEFromRoot.rows.size)
        OpenEFromRoot.rows.zip(e.sounding).forEach { (row, note) ->
            assertEquals(note.string, row.string)
            assertEquals(note.fret, row.fret)
            assertEquals(note.interval?.label, row.label)
            assertEquals(Distance.noteName(note.midi).replace("Ab", "G#"), row.note)
        }
    }

    @Test
    fun `the counts land on G sharp and B`() {
        OpenEFromRoot.counts.forEach { count ->
            assertEquals(count.label, Interval.of(e.chord, (Tuning.midi(0, 0) + count.frets).mod(12))?.label)
        }
    }
}

class GuidedBuildTest {
    @Test
    fun `the suggested notes are open A minor`() {
        val am = OpenShapes["Am"]
        GuidedBuild.suggested.forEach { (string, fret) -> assertEquals(fret, am.frets[string]) }
        assertEquals(null, am.frets[0])
    }
}

class ThreeMovesTest {
    @Test
    fun `each change moves one string and never the lowest root`() {
        (ThreeMoves.moves.flatMap { it.changes } + ThreeMoves.noRoom).forEach { c ->
            val differing = (0..5).filter { c.before.frets[it] != c.after.frets[it] }
            assertEquals(listOf(c.string), differing, c.name)
            val lowest = c.before.sounding.first()
            assertEquals("R", lowest.interval?.label, c.name)
            assertTrue(c.string != lowest.string, c.name)
        }
    }

    @Test
    fun `minor moves turn the 3 into a b3 one fret back`() {
        ThreeMoves.moves[0].changes.forEach { c ->
            assertEquals("3", c.before.sounding.first { it.string == c.string }.interval?.label)
            assertEquals("b3", c.after.sounding.first { it.string == c.string }.interval?.label)
            assertEquals(1, c.before.frets[c.string]!! - c.after.frets[c.string]!!)
        }
    }

    @Test
    fun `seventh moves turn a spare root into a b7 two frets back`() {
        (ThreeMoves.moves[1].changes + ThreeMoves.moves[2].changes).forEach { c ->
            assertEquals("R", c.before.sounding.first { it.string == c.string }.interval?.label, c.name)
            assertEquals("b7", c.after.sounding.first { it.string == c.string }.interval?.label, c.name)
            assertEquals(2, c.before.frets[c.string]!! - c.after.frets[c.string]!!, c.name)
        }
    }
}
