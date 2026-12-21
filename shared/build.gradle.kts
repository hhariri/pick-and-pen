// The Compose UI, shared by Android, desktop and the web. The music logic underneath it lives in :core,
// which the native iOS app (iosApp/, SwiftUI) uses too.
plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kmp.library)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.compose.multiplatform)
}

kotlin {
    android {
        namespace = "com.hadihariri.pickandpen.shared"
        compileSdk {
            version = release(libs.versions.android.compileSdk.get().toInt()) {
                minorApiLevel = libs.versions.android.compileSdkMinor.get().toInt()
            }
        }
        minSdk = libs.versions.android.minSdk.get().toInt()
        // Needed so the guitar samples in composeResources end up inside the Android app.
        androidResources { enable = true }
    }

    // Desktop target: handy for running the app on the Mac without starting the emulator.
    jvm()

    // Web: Kotlin compiled to WebAssembly, with the same Compose UI drawn on a canvas.
    @OptIn(org.jetbrains.kotlin.gradle.ExperimentalWasmDsl::class)
    wasmJs {
        outputModuleName = "pickandpen"
        browser {
            commonWebpackConfig { outputFileName = "pickandpen.js" }
            // Our tests run on the JVM; skip browser tests (and the Karma/Chrome setup they'd need).
            testTask { enabled = false }
        }
        binaries.executable()
    }

    sourceSets {
        commonMain.dependencies {
            // Theory, songs, sound, saving. `api` so the Android app sees AppStorage and friends too.
            api(project(":core"))
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.ui)
            implementation(libs.compose.material3)
            implementation(libs.compose.resources)
            // @Preview, usable right in shared code. Android Studio renders these in the split/design view.
            implementation(libs.compose.ui.tooling.preview)
            implementation(libs.navigation.compose)
            implementation(libs.lifecycle.viewmodel.compose)
            implementation(libs.kotlinx.serialization.json)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
        }
        wasmJsMain.dependencies {
            // Typed access to browser APIs (document, Blob, Float32Array...) from Kotlin/Wasm.
            implementation(libs.kotlinx.browser)
        }
        androidMain.dependencies {
            // For the system "save as" picker used by the MIDI export.
            implementation(libs.androidx.activity.compose)
        }
        jvmMain.dependencies {
            implementation(compose.desktop.currentOs)
            // Gives desktop a "main" (UI) thread dispatcher. Android gets its own from the lifecycle libraries.
            implementation(libs.kotlinx.coroutines.swing)
        }
    }
}

dependencies {
    // The preview renderer itself. Only needed when Android Studio draws previews, so runtime-only.
    "androidRuntimeClasspath"(libs.compose.ui.tooling)
}

compose.resources {
    // Where the generated `Res` class (our door to files in composeResources) lives.
    packageOfResClass = "com.hadihariri.pickandpen.resources"
}

compose.desktop {
    application {
        mainClass = "com.hadihariri.pickandpen.MainKt"
    }
}

// Store screenshots: ./gradlew :shared:jvmTest --tests '*StoreScreenshots*' -Pscreenshots
tasks.named<Test>("jvmTest") {
    if (project.hasProperty("screenshots")) {
        systemProperty("screenshots", "true")
        systemProperty("screenshotsDir", rootProject.file("docs/store/screenshots").path)
        outputs.upToDateWhen { false }
    }
}
