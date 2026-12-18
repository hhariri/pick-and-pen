package com.hadihariri.sketchpad.storage

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.hadihariri.sketchpad.learn.Lesson
import com.hadihariri.sketchpad.learn.Skill
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Remembers which lessons you've finished, so Home knows what comes next. */
class LearningRepository(private val dataStore: DataStore<Preferences>) {

    val done: Flow<Set<String>> = dataStore.data.map { it[DONE] ?: emptySet() }

    suspend fun markDone(lessonId: String) {
        dataStore.edit { it[DONE] = (it[DONE] ?: emptySet()) + lessonId }
    }

    private companion object {
        val DONE = stringSetPreferencesKey("lessons_done")
    }
}

/** The first lesson in [skill] you haven't done that's ready to open, or null if you've done them all. */
fun Skill.nextLesson(done: Set<String>): Lesson? = lessons.firstOrNull { it.isReady && it.id !in done }

/** How many of [skill]'s lessons you've finished. */
fun Skill.doneCount(done: Set<String>): Int = lessons.count { it.id in done }
