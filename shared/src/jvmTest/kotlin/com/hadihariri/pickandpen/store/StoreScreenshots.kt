package com.hadihariri.pickandpen.store

import androidx.compose.runtime.Composable
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.unit.Density
import androidx.compose.ui.use
import com.hadihariri.pickandpen.audio.SilentSound
import com.hadihariri.pickandpen.learn.Learn
import com.hadihariri.pickandpen.learn.LearnLesson
import com.hadihariri.pickandpen.settings.Handedness
import com.hadihariri.pickandpen.ui.*
import com.hadihariri.pickandpen.ui.learn.LessonScreen
import org.jetbrains.skia.EncodedImageFormat
import java.io.File
import kotlin.math.roundToInt
import kotlin.test.Test

/**
 * Renders the store screenshots into docs/store/screenshots, one folder per store size.
 * Only runs when asked: ./gradlew :shared:jvmTest --tests '*StoreScreenshots*' -Pscreenshots
 */
class StoreScreenshots {
    /** A size the stores accept: Google Play phones (9:16) and the App Store's 6.9-inch iPhone. */
    private class Size(val folder: String, val widthDp: Int, val heightDp: Int, val density: Float)

    private val sizes = listOf(
        Size("google-play", 400, 711, 2.7f), // 1080 x 1920
        Size("app-store", 440, 956, 3f), // 1320 x 2868
    )

    /** The eight screens, in store order. Change the list and re-run to make a new set. */
    private val shots: List<Pair<String, @Composable () -> Unit>> = listOf(
        "1-home" to { HomePreview() },
        "2-chords" to { lesson(Learn.chords, 0) },
        "3-intervals" to { lesson(Learn.intervals, 1) },
        "4-keys" to { lesson(Learn.keys, 3) },
        "5-feel" to { Step1PickedPreview() },
        "6-chords-for-your-song" to { Step2ProgressionPreview() },
        "7-your-loop" to { LoopPreview() },
        "8-why" to { WhySadPreview() },
    )

    @Test
    fun render() {
        if (System.getProperty("screenshots") != "true") return
        val root = File(System.getProperty("screenshotsDir") ?: "build/store-screenshots")
        for (size in sizes) {
            val out = File(root, size.folder).apply { mkdirs() }
            for ((name, content) in shots) {
                ImageComposeScene(
                    width = (size.widthDp * size.density).roundToInt(), height = (size.heightDp * size.density).roundToInt(),
                    density = Density(size.density), content = content,
                ).use { scene ->
                    scene.render(0)
                    val image = scene.render(1_000_000_000L)
                    File(out, "$name.png").writeBytes(image.encodeToData(EncodedImageFormat.PNG)!!.bytes)
                }
            }
        }
    }

    @Composable
    private fun lesson(lesson: LearnLesson, page: Int) = PickAndPenTheme {
        LessonScreen(lesson, SilentSound, Handedness.RIGHT, {}, {}, {}, startPage = page)
    }
}
