package com.hadihariri.sketchpad.learn

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

class LessonViewModelTest {

    @Test
    fun `every ready lesson can be finished, and every Build step starts out wrong`() {
        ChordsSkill.skill.lessons.filter { it.isReady }.forEach { lesson ->
            lesson.steps.filterIsInstance<LessonStep.Build>().forEach { build ->
                val start = ChordCheck.of(build.target, build.start.frets)
                assertTrue(start != ChordCheck.Correct, "${lesson.id} ${build.title} is already solved")
            }
            lesson.steps.filterIsInstance<LessonStep.Guess>().forEach { guess ->
                assertTrue(guess.answer in guess.options.indices)
            }
        }
    }

    @Test
    fun `walk through Add the b7`() {
        val vm = LessonViewModel(ChordsSkill.addTheB7)
        fun s() = vm.state.value

        // Listen: any answer moves you on.
        assertFalse(s().canContinue)
        vm.choose(3)
        assertTrue(s().canContinue)
        vm.next()

        // Guess: only the right one.
        assertIs<LessonStep.Guess>(s().step)
        vm.choose(0)
        assertFalse(s().canContinue)
        vm.choose(1)
        vm.next()

        // Rule.
        assertIs<LessonStep.Rule>(s().step)
        vm.next()

        // Build A7: take the finger off the G string (string 3).
        assertIs<LessonStep.Build>(s().step)
        vm.check()
        assertEquals(ChordCheck.Missing(listOf(Interval.FLAT7)), s().check)
        vm.tap(3, 2)
        assertEquals(null, s().check) // changing the shape clears the old result
        assertEquals(listOf(null, 0, 2, 0, 2, 0), s().frets)
        vm.check()
        assertEquals(ChordCheck.Correct, s().check)
        vm.next()

        // Build E7 on your own: fret the B string at 3 for a D.
        vm.tap(4, 3)
        vm.check()
        assertEquals(ChordCheck.Correct, s().check)
        vm.next()

        // Use it, then done.
        assertIs<LessonStep.UseIt>(s().step)
        assertTrue(s().isLastStep)
        vm.next()
        assertTrue(s().finished)
    }

    @Test
    fun `tapping above the nut mutes and unmutes`() {
        val vm = LessonViewModel(ChordsSkill.addTheB7)
        vm.choose(1); vm.next() // listen
        vm.choose(1); vm.next() // guess
        vm.next() // rule
        assertIs<LessonStep.Build>(vm.state.value.step)
        vm.tap(5, 0)
        assertEquals(null, vm.state.value.frets[5])
        vm.tap(5, 0)
        assertEquals(0, vm.state.value.frets[5])
    }
}
