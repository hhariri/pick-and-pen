package com.hadihariri.pickandpen.storage

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.hadihariri.pickandpen.flow.FlowState
import kotlinx.coroutines.flow.first
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/**
 * Keeps the song you're working on, so it's still there after closing the app.
 *
 * The whole FlowState (step + song) is turned into JSON text by kotlinx.serialization and stored
 * under one key. Simple, and easy to read if you ever want to peek at the file.
 */
class SongRepository(private val dataStore: DataStore<Preferences>) {

    suspend fun load(): FlowState? {
        val text = dataStore.data.first()[CURRENT_SONG] ?: return null
        return try {
            json.decodeFromString<FlowState>(text)
        } catch (e: SerializationException) {
            null // saved by an older version we can't read: start fresh rather than crash
        } catch (e: IllegalArgumentException) {
            null
        }
    }

    suspend fun save(state: FlowState) {
        dataStore.edit { it[CURRENT_SONG] = json.encodeToString(FlowState.serializer(), state) }
    }

    private companion object {
        val CURRENT_SONG = stringPreferencesKey("current_song")
        val json = Json { ignoreUnknownKeys = true }
    }
}
