package com.hadihariri.pickandpen.learn

/**
 * Where you are on the learning path: the lessons you've finished, and the page you were last on in
 * each lesson you've opened. Home uses it to welcome you the first time, and after that to offer a
 * "Continue" and show each lesson's progress on its card.
 */
data class Progress(val done: Set<String> = emptySet(), val pages: Map<String, Int> = emptyMap()) {

    /** Nothing opened or finished yet: Home shows the welcome instead of "Continue". */
    val isFirstLaunch: Boolean get() = done.isEmpty() && pages.isEmpty()

    /** The lesson to carry on with: one you've started and not finished, else the next one on the path. */
    val current: LearnLesson?
        get() = Learn.path.firstOrNull { it.id !in done && (pages[it.id] ?: 0) > 0 }
            ?: Learn.path.firstOrNull { it.id !in done }

    /** The page to open [lesson] at: where you left it, or the start once it's done. */
    fun resumePage(lesson: LearnLesson): Int =
        if (lesson.id in done) 0 else (pages[lesson.id] ?: 0).coerceIn(0, lesson.pages - 1)

    fun isDone(lesson: LearnLesson) = lesson.id in done

    /** How far through [lesson] you are, 0 to 1, for the bar under "Continue". */
    fun fraction(lesson: LearnLesson): Float =
        if (isDone(lesson)) 1f else (resumePage(lesson) + 1f) / lesson.pages

    /** The small line on a lesson's card. */
    fun status(lesson: LearnLesson): String {
        val page = pages[lesson.id] ?: 0
        val index = Learn.path.indexOf(lesson)
        return when {
            isDone(lesson) -> "Done ✓"
            page > 0 -> "Page ${resumePage(lesson) + 1} of ${lesson.pages}"
            isFirstLaunch && index == 0 -> "Start here"
            lesson == current -> "Next up"
            index > 0 -> "After ${Learn.path[index - 1].title}"
            else -> "Not started"
        }
    }

    /** The "Continue" bar's title, e.g. "Continue Chords" or "Start Keys". Null once every lesson's done. */
    val continueTitle: String?
        get() = current?.let { if ((pages[it.id] ?: 0) > 0) "Continue ${it.title}" else "Start ${it.title}" }

    /** The line under it, e.g. "Page 3 of 8" or "Lesson 3 of 3". */
    val continueDetail: String?
        get() = current?.let {
            if ((pages[it.id] ?: 0) > 0) "Page ${resumePage(it) + 1} of ${it.pages}"
            else "Lesson ${Learn.path.indexOf(it) + 1} of ${Learn.path.size} · ${it.subtitle}"
        }

    companion object {
        const val WELCOME = "Learn how music fits together on the guitar, by hearing and playing it. Then use it to write your own songs."
        const val START_HERE = "Start here"
        const val FIRST_LESSON_NOTE = "Chords and Keys build on it, so it comes first."
        const val JUMP_TO_COMPOSE = "Or jump straight to writing a song"
        const val ALL_DONE_TITLE = "Use what you know"
        const val ALL_DONE = "You've done every lesson so far. Put them to work in a song, or go back to any lesson below."
        const val COMPOSE_STATUS = "Any time"
    }
}
