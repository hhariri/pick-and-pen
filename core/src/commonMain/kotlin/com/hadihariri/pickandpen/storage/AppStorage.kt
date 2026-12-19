package com.hadihariri.pickandpen.storage

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import com.hadihariri.pickandpen.settings.SettingsRepository
import okio.Path.Companion.toPath

/**
 * Everything the app saves, in one DataStore file. DataStore insists on exactly one instance per
 * file, so we make it once here and hand it to each repository.
 */
class AppStorage(dataStore: DataStore<Preferences>) {
    val settings = SettingsRepository(dataStore)
    val songs = SongRepository(dataStore)
    val learning = LearningRepository(dataStore)

    companion object {
        /** Each platform says where the file goes (Android: the app's private folder). */
        fun create(filePath: String) = AppStorage(
            PreferenceDataStoreFactory.createWithPath(produceFile = { filePath.toPath() }),
        )

        const val FILE_NAME = "settings.preferences_pb"
    }
}
