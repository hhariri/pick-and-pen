package com.hadihariri.sketchpad.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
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

/** Every setting in one place. Add a field here when a new setting comes along. */
data class Settings(
    val handedness: Handedness = Handedness.RIGHT,
    val guitarSound: GuitarSound = GuitarSound.WARM,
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
        )
    }

    suspend fun setHandedness(handedness: Handedness) {
        dataStore.edit { it[HANDEDNESS] = handedness.name }
    }

    suspend fun setGuitarSound(sound: GuitarSound) {
        dataStore.edit { it[GUITAR_SOUND] = sound.name }
    }

    private companion object {
        val HANDEDNESS = stringPreferencesKey("handedness")
        val GUITAR_SOUND = stringPreferencesKey("guitar_sound")
    }
}
