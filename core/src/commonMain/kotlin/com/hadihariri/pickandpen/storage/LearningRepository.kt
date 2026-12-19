package com.hadihariri.pickandpen.storage

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.hadihariri.pickandpen.learn.Learn
import com.hadihariri.pickandpen.learn.LearnLesson
import com.hadihariri.pickandpen.learn.Progress
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Remembers which lessons you've finished and the page you were on in each, so Home knows what comes next. */
class LearningRepository(private val dataStore: DataStore<Preferences>) {

    val done: Flow<Set<String>> = dataStore.data.map { it[DONE] ?: emptySet() }

    val progress: Flow<Progress> = dataStore.data.map { prefs ->
        Progress(prefs[DONE] ?: emptySet(), decode(prefs[PAGES]))
    }

    suspend fun markDone(lessonId: String) {
        dataStore.edit { it[DONE] = (it[DONE] ?: emptySet()) + lessonId }
    }

    /** Remembers you're on [page] of [lessonId], so "Continue" can bring you back to it. */
    suspend fun reachPage(lessonId: String, page: Int) {
        dataStore.edit { prefs ->
            val pages = decode(prefs[PAGES]) + (lessonId to page)
            prefs[PAGES] = pages.map { (id, p) -> "$id:$p" }.toSet()
        }
    }

    private companion object {
        val DONE = stringSetPreferencesKey("lessons_done")
        val PAGES = stringSetPreferencesKey("lesson_pages")

        /** Pages are kept as "chords:2" strings, one per lesson. */
        fun decode(entries: Set<String>?): Map<String, Int> = entries.orEmpty().mapNotNull { entry ->
            val id = entry.substringBefore(':')
            entry.substringAfter(':').toIntOrNull()?.let { id to it }
        }.toMap()
    }
}

/** The first lesson on the path you haven't finished, or null if you've done them all. */
fun nextLesson(done: Set<String>): LearnLesson? = Learn.path.firstOrNull { it.id !in done }
