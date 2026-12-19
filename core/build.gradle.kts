// The core module: music theory, songs, sound and saving. No UI at all.
// Every app uses it: the Compose UI in :shared (Android, desktop, web) and the native SwiftUI app in iosApp/.
plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kmp.library)
    alias(libs.plugins.kotlin.serialization)
}

kotlin {
    android {
        namespace = "com.hadihariri.pickandpen.core"
        compileSdk {
            version = release(libs.versions.android.compileSdk.get().toInt()) {
                minorApiLevel = libs.versions.android.compileSdkMinor.get().toInt()
            }
        }
        minSdk = libs.versions.android.minSdk.get().toInt()
    }

    jvm()

    @OptIn(org.jetbrains.kotlin.gradle.ExperimentalWasmDsl::class)
    wasmJs {
        browser {
            // Our tests run on the JVM; skip browser tests (and the Karma/Chrome setup they'd need).
            testTask { enabled = false }
        }
    }

    // iOS: a real iPhone (arm64) and the simulator on an Apple-silicon Mac.
    // Each one is packaged as a framework called "PickAndPenCore" that the Xcode project (iosApp/) links,
    // and that Swift imports with `import PickAndPenCore`.
    listOf(iosArm64(), iosSimulatorArm64()).forEach { target ->
        target.binaries.framework {
            baseName = "PickAndPenCore"
            isStatic = true
        }
    }

    sourceSets {
        commonMain.dependencies {
            api(libs.kotlinx.coroutines.core)
            // ViewModel without Compose: works on every platform, iOS included.
            api(libs.lifecycle.viewmodel)
            implementation(libs.kotlinx.serialization.json)
            // `api` rather than `implementation`: the Android app creates the DataStore, so it needs to see the type.
            api(libs.datastore.preferences)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
        }
        jvmTest.dependencies {
            // The view model tests need a "main" thread dispatcher, which a desktop app gets from Swing.
            implementation(libs.kotlinx.coroutines.swing)
        }
        wasmJsMain.dependencies {
            // Typed access to browser APIs (AudioContext, Float32Array...) from Kotlin/Wasm.
            implementation(libs.kotlinx.browser)
        }
    }
}
