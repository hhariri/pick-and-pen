package com.hadihariri.pickandpen.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class Handedness(val label: String) {
    LEFT("Left-handed"),
    RIGHT("Right-handed"),
}

/**
 * Which recorded guitar the app plays. All three are free soundfonts, bundled in the app
 * under composeResources/files/guitar/<folder>.
 */
enum class GuitarSound(val label: String, val description: String, val folder: String) {
    WARM("Warm", "Musyng Kite. Round, with plenty of body.", "musyngkite"),
    BRIGHT("Bright", "FluidR3. Crisp and clear, cuts through.", "fluidr3"),
    FULL("Full", "FatBoy. Big, and rings the longest.", "fatboy"),
}

/**
 * How much time the app leaves between chords and notes it plays one after another: in the lessons,
 * and in the chord previews while you compose. [factor] scales the gaps; Relaxed is the original pace.
 * Your song's own tempo, and what you export, never change.
 */
enum class PlaybackSpeed(val label: String, val description: String, val factor: Float) {
    RELAXED("Relaxed", "Plenty of time to hear each chord ring out.", 1f),
    NORMAL("Normal", "A steady pace that keeps things moving.", 0.7f),
    QUICK("Quick", "Chords follow each other closely.", 0.5f);

    /** A gap between two sounds, in milliseconds, at this speed. */
    fun gap(millis: Long): Long = (millis * factor).toLong()

    /** The tempo to preview chords at: faster than [tempo] by this speed, capped at [MAX_PREVIEW_TEMPO]. */
    fun previewTempo(tempo: Int): Int = (tempo / factor).toInt().coerceAtMost(MAX_PREVIEW_TEMPO)

    companion object {
        const val MAX_PREVIEW_TEMPO = 200
    }
}

/** On Your loop's Aim for the next, how early the next chord's notes show up before a change. */
enum class AimWindow(val label: String) {
    LAST_BEAT("last beat"),
    LAST_BAR("last bar"),
}

/** On Your loop's Fill the gap, where the backing drops out to leave room for a fill. */
enum class FillMode(val label: String) {
    BEAT_FOUR("beat 4"),
    FOURTH_BAR("every 4th bar"),
}

/** Every setting in one place. Add a field here when a new setting comes along. */
data class Settings(
    val handedness: Handedness = Handedness.RIGHT,
    val guitarSound: GuitarSound = GuitarSound.WARM,
    val playbackSpeed: PlaybackSpeed = PlaybackSpeed.NORMAL,
    /** On Play, also ring the next chord's notes (dashed) in the last beat before a change. Off by default. */
    val showNextChord: Boolean = false,
    /** Aim for the next: show the next chord in the last beat before a change, or the whole last bar. */
    val aimWindow: AimWindow = AimWindow.LAST_BEAT,
    /** Fill the gap: leave beat 4 of every bar empty, or the whole of every 4th bar. */
    val fillMode: FillMode = FillMode.BEAT_FOUR,
)

/**
 * Reads and saves settings using DataStore, Android's recommended way to store small preferences.
 * It works on desktop and iOS too.
 *
 * DataStore hands back a Flow: a stream that emits the settings now, and again every time they change.
 * Anything showing a setting just collects the Flow and stays up to date on its own.
 */
class SettingsRepository(private val dataStore: DataStore<Preferences>) {

    val settings: Flow<Settings> = dataStore.data.map { prefs ->
        Settings(
            handedness = prefs[HANDEDNESS]?.let { saved -> Handedness.entries.firstOrNull { it.name == saved } }
                ?: Handedness.RIGHT,
            guitarSound = prefs[GUITAR_SOUND]?.let { saved -> GuitarSound.entries.firstOrNull { it.name == saved } }
                ?: GuitarSound.WARM,
            playbackSpeed = prefs[PLAYBACK_SPEED]?.let { saved -> PlaybackSpeed.entries.firstOrNull { it.name == saved } }
                ?: PlaybackSpeed.NORMAL,
            showNextChord = prefs[SHOW_NEXT_CHORD] ?: false,
            fillMode = prefs[FILL_MODE]?.let { saved -> FillMode.entries.firstOrNull { it.name == saved } } ?: FillMode.BEAT_FOUR,
            aimWindow = prefs[AIM_WINDOW]?.let { saved -> AimWindow.entries.firstOrNull { it.name == saved } } ?: AimWindow.LAST_BEAT,
        )
    }

    suspend fun setHandedness(handedness: Handedness) {
        dataStore.edit { it[HANDEDNESS] = handedness.name }
    }

    suspend fun setGuitarSound(sound: GuitarSound) {
        dataStore.edit { it[GUITAR_SOUND] = sound.name }
    }

    suspend fun setPlaybackSpeed(speed: PlaybackSpeed) {
        dataStore.edit { it[PLAYBACK_SPEED] = speed.name }
    }

    suspend fun setShowNextChord(show: Boolean) {
        dataStore.edit { it[SHOW_NEXT_CHORD] = show }
    }

    suspend fun setAimWindow(window: AimWindow) {
        dataStore.edit { it[AIM_WINDOW] = window.name }
    }

    suspend fun setFillMode(mode: FillMode) {
        dataStore.edit { it[FILL_MODE] = mode.name }
    }

    private companion object {
        val FILL_MODE = stringPreferencesKey("fill_mode")
        val AIM_WINDOW = stringPreferencesKey("aim_window")
        val HANDEDNESS = stringPreferencesKey("handedness")
        val GUITAR_SOUND = stringPreferencesKey("guitar_sound")
        val PLAYBACK_SPEED = stringPreferencesKey("playback_speed")
        val SHOW_NEXT_CHORD = booleanPreferencesKey("show_next_chord")
    }
}
