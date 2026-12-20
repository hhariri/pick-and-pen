package com.hadihariri.pickandpen.storage

import kotlin.time.Clock

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.hadihariri.pickandpen.flow.FlowState
import kotlinx.coroutines.flow.first
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/** One saved song: its name, when it last changed, and where you were in it. */
@Serializable
data class SavedSong(
    val id: String,
    val name: String,
    /** Milliseconds since 1970, for "edited 2 hours ago". */
    val updatedAt: Long,
    val state: FlowState,
)

/** Every saved song, newest first is up to the UI, plus which one you have open. */
@Serializable
data class SongLibrary(
    val songs: List<SavedSong> = emptyList(),
    val currentId: String? = null,
) {
    val current: SavedSong? get() = songs.firstOrNull { it.id == currentId }
    fun song(id: String): SavedSong? = songs.firstOrNull { it.id == id }
}

/**
 * Keeps your songs, so they're still there after closing the app.
 *
 * The whole library is turned into JSON text by kotlinx.serialization and stored under one key.
 * Older versions kept just one song under another key; that song moves into the library the first
 * time it loads.
 */
class SongRepository(private val dataStore: DataStore<Preferences>) {

    suspend fun loadLibrary(): SongLibrary {
        val prefs = dataStore.data.first()
        prefs[SONGS]?.let { text -> decode<SongLibrary>(text)?.let { return it } }
        val old = prefs[CURRENT_SONG]?.let { decode<FlowState>(it) } ?: return SongLibrary()
        return migrate(old, Clock.System.now().toEpochMilliseconds())
    }

    suspend fun saveLibrary(library: SongLibrary) {
        dataStore.edit {
            it[SONGS] = json.encodeToString(SongLibrary.serializer(), library)
            it.remove(CURRENT_SONG) // moved into the library: no need to keep the old copy
        }
    }

    /** The song you have open, if any. */
    suspend fun load(): FlowState? = loadLibrary().current?.state

    private inline fun <reified T> decode(text: String): T? = try {
        json.decodeFromString<T>(text)
    } catch (e: SerializationException) {
        null // saved by a version we can't read: start fresh rather than crash
    } catch (e: IllegalArgumentException) {
        null
    }

    companion object {
        private val CURRENT_SONG = stringPreferencesKey("current_song")
        private val SONGS = stringPreferencesKey("songs")
        internal val json = Json { ignoreUnknownKeys = true }

        const val MIGRATED_ID = "migrated"

        /**
         * The one song older versions kept, as a library of one, stamped [now] (when it moved over:
         * older versions didn't keep a time). A song that was never started moves as no song at all.
         */
        fun migrate(old: FlowState, now: Long): SongLibrary {
            if (old.song.feel == null) return SongLibrary()
            val name = old.song.key?.let { "Untitled in ${it.name}" } ?: "Untitled"
            return SongLibrary(listOf(SavedSong(MIGRATED_ID, name, now, old)), MIGRATED_ID)
        }

        /** Only for tests: write a song the way older versions did. */
        internal suspend fun writeOldFormat(dataStore: DataStore<Preferences>, text: String) {
            dataStore.edit { it[CURRENT_SONG] = text }
        }
    }
}
