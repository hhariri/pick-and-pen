package com.hadihariri.sketchpad

import android.app.Application
import com.hadihariri.sketchpad.storage.AppStorage

/**
 * Lives as long as the app process. DataStore must only ever have one instance per file,
 * so we create it here once rather than in the Activity, which is recreated on every rotation.
 */
class SketchpadApplication : Application() {
    val storage: AppStorage by lazy {
        AppStorage.create(filesDir.resolve(AppStorage.FILE_NAME).absolutePath)
    }
}
