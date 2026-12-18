package com.hadihariri.sketchpad.storage

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.hadihariri.sketchpad.learn.Learn
import com.hadihariri.sketchpad.learn.LearnLesson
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

/** The first lesson on the path you haven't finished, or null if you've done them all. */
fun nextLesson(done: Set<String>): LearnLesson? = Learn.path.firstOrNull { it.id !in done }
