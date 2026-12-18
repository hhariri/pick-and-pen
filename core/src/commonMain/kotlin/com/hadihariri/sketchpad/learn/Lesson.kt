package com.hadihariri.sketchpad.learn

import com.hadihariri.sketchpad.theory.Chord

/**
 * A skill is a short path of lessons, such as Chords. Each lesson follows the same arc, which is
 * the app's design principles in order:
 *
 *  1. Listen: hear the idea before any theory ("ears first").
 *  2. Guess: work out what changed before being told ("guess before we tell").
 *  3. Rule: the one thing to remember ("rules over shapes").
 *  4. Build: do it yourself, with labels that fade ("help fades").
 *  5. Use it: in a song straight away ("use it straight away").
 *
 * Not every lesson needs every kind of step, and some have two Build steps: one with help, one without.
 */
data class Skill(val id: String, val title: String, val blurb: String, val lessons: List<Lesson>)

data class Lesson(
    val id: String,
    val title: String,
    val subtitle: String,
    /** Empty means "coming soon": it shows in the path but can't be opened yet. */
    val steps: List<LessonStep> = emptyList(),
) {
    val isReady: Boolean get() = steps.isNotEmpty()
}

/** How much the chord chart tells you while you build. */
enum class Labels {
    /** Every dot shows its job (R, 3, 5...). */
    ALL,
    /** Only the root is labelled. Tap any other dot to check it. */
    ROOT_ONLY,
    /** No labels. You find out when you press Check. */
    NONE,
}

sealed interface LessonStep {
    val title: String

    /** Hear two or more chords, then say in your own words what changed. There's no wrong answer here. */
    data class Listen(
        override val title: String,
        val prompt: String,
        val chords: List<ChordShape>,
        val question: String,
        val options: List<String>,
        /** What most people hear. Shown afterwards, never marked as wrong. */
        val usual: Int,
        val explanation: String,
    ) : LessonStep

    /** Pick one of a few options, each of which you can hear first. */
    data class Guess(
        override val title: String,
        val shape: ChordShape,
        val prompt: String,
        val options: List<GuessOption>,
        val answer: Int,
        val explanation: String,
    ) : LessonStep

    /** The rule, written as recipes plus one line to remember. */
    data class Rule(
        override val title: String,
        val intro: String,
        val recipes: List<Chord>,
        val rule: String,
        val detail: String,
        val outro: String,
    ) : LessonStep

    /** Build [target] on a chord chart, starting from [start]. */
    data class Build(
        override val title: String,
        val prompt: String,
        val target: Chord,
        val start: ChordShape,
        val labels: Labels,
        /** Restates the rule. It never gives the answer away. */
        val hint: String,
    ) : LessonStep

    /** Loop the new chords in a progression, and send them to Compose. */
    data class UseIt(
        override val title: String,
        val prompt: String,
        val loop: List<Chord>,
        val loopNote: String,
        val takeaway: String,
        val takeawayDetail: String,
    ) : LessonStep
}

/** One answer in a Guess step. Tapping it plays [midi] so you can judge by ear. */
data class GuessOption(val label: String, val detail: String, val midi: List<Int>)
