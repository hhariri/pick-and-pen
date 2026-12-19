package com.hadihariri.sketchpad.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.tooling.preview.Preview
import com.hadihariri.sketchpad.audio.SilentSound
import com.hadihariri.sketchpad.song.ChorusSuggestions
import com.hadihariri.sketchpad.settings.GuitarSound
import com.hadihariri.sketchpad.settings.Handedness
import com.hadihariri.sketchpad.settings.Settings
import com.hadihariri.sketchpad.ui.settings.SettingsContent
import com.hadihariri.sketchpad.song.Feel
import com.hadihariri.sketchpad.song.PlayStyle
import com.hadihariri.sketchpad.song.RhythmPatterns
import com.hadihariri.sketchpad.song.StarterProgressions
import com.hadihariri.sketchpad.theory.Key
import com.hadihariri.sketchpad.ui.circle.CircleOfFifthsScreen
import com.hadihariri.sketchpad.ui.circle.WhyScreen
import com.hadihariri.sketchpad.ui.flow.FlowScreen
import com.hadihariri.sketchpad.flow.FlowViewModel

/*
 * Previews: open this file in Android Studio and switch to Split or Design (top right of the editor)
 * to see every screen without running the app. Edit a screen and the preview redraws.
 *
 * Each preview builds a ViewModel with no saved-song storage, drives it to the step we want,
 * and uses SilentSound, so nothing tries to play audio inside the IDE.
 */

private fun flowAt(build: FlowViewModel.() -> Unit) = FlowViewModel().apply(build)

@Preview(widthDp = 400, heightDp = 860)
@Composable
fun Step1EmptyPreview() = SketchpadTheme {
    FlowScreen(remember { flowAt { } }, SilentSound, {}, {})
}

@Preview(widthDp = 400, heightDp = 860)
@Composable
fun Step1PickedPreview() = SketchpadTheme {
    FlowScreen(remember { flowAt { chooseFeel(Feel.EPIC) } }, SilentSound, {}, {})
}

@Preview(widthDp = 400, heightDp = 860)
@Composable
fun Step2ProgressionPreview() = SketchpadTheme {
    FlowScreen(
        remember {
            flowAt {
                chooseFeel(Feel.BLUESY)
                next()
                chooseProgression(StarterProgressions.forFeel(Feel.BLUESY).first())
            }
        },
        SilentSound, {}, {},
    )
}

@Preview(widthDp = 400, heightDp = 1400)
@Composable
fun Step3StructurePreview() = SketchpadTheme {
    FlowScreen(
        remember {
            flowAt {
                chooseFeel(Feel.SAD)
                val verse = StarterProgressions.forFeel(Feel.SAD).first()
                chooseProgression(verse)
                next(); next()
                chooseChorus(ChorusSuggestions.forVerse(verse, Feel.SAD).first())
            }
        },
        SilentSound, {}, {},
    )
}

@Preview(widthDp = 400, heightDp = 1500)
@Composable
fun Step4StrumPreview() = SketchpadTheme {
    FlowScreen(remember { songAtRhythm(Feel.BLUESY, PlayStyle.STRUM) }, SilentSound, {}, {})
}

@Preview(widthDp = 400, heightDp = 1500)
@Composable
fun Step4FingerpickPreview() = SketchpadTheme {
    FlowScreen(remember { songAtRhythm(Feel.SAD, PlayStyle.FINGERPICK) }, SilentSound, {}, {})
}

/** A song filled in up to step 4, with the first pattern of [style] picked. */
private fun songAtRhythm(feel: Feel, style: PlayStyle) = flowAt {
    chooseFeel(feel)
    val verse = StarterProgressions.forFeel(feel).first()
    chooseProgression(verse)
    chooseChorus(ChorusSuggestions.forVerse(verse, feel).first())
    next(); next(); next()
    chooseRhythm(RhythmPatterns.forStyle(style)[1])
}

@Preview(widthDp = 400, heightDp = 1150)
@Composable
fun Step5RightHandedPreview() = SketchpadTheme {
    FlowScreen(remember { songAtPlay(Feel.SAD) }, SilentSound, {}, {}, Handedness.RIGHT)
}

@Preview(widthDp = 400, heightDp = 1150)
@Composable
fun Step5LeftHandedPreview() = SketchpadTheme {
    FlowScreen(remember { songAtPlay(Feel.BLUESY) }, SilentSound, {}, {}, Handedness.LEFT)
}

@Preview(widthDp = 400, heightDp = 1200)
@Composable
fun Step6ExportPreview() = SketchpadTheme {
    FlowScreen(remember { songAtPlay(Feel.SAD).apply { next() } }, SilentSound, {}, {})
}

/** A finished song, sitting on step 5. */
private fun songAtPlay(feel: Feel) = songAtRhythm(feel, PlayStyle.STRUM).apply { next() }

@Preview(widthDp = 400, heightDp = 1900)
@Composable
fun WhySadPreview() = SketchpadTheme {
    WhyScreen(remember { songAtPlay(Feel.SAD).state.value.song }, SilentSound, {}, {})
}

@Preview(widthDp = 400, heightDp = 1900)
@Composable
fun WhyBluesPreview() = SketchpadTheme {
    WhyScreen(remember { songAtPlay(Feel.BLUESY).state.value.song }, SilentSound, {}, {})
}

@Preview(widthDp = 400, heightDp = 860)
@Composable
fun SettingsPreview() = SketchpadTheme {
    SettingsContent(Settings(Handedness.LEFT, GuitarSound.WARM), {}, {}, {}, onHear = {}, onBack = {})
}

@Preview(widthDp = 400, heightDp = 860)
@Composable
fun CircleOfFifthsPreview() = SketchpadTheme {
    CircleOfFifthsScreen(Key.minor("B"), SilentSound) {}
}

// ---- Learning: Home and the two lessons, page by page ----

@Preview(widthDp = 400, heightDp = 860)
@Composable
fun HomePreview() = SketchpadTheme {
    com.hadihariri.sketchpad.ui.learn.HomeScreen(com.hadihariri.sketchpad.learn.Progress(setOf("intervals"), mapOf("chords" to 2)), {}, {}, {})
}

@Composable
private fun LessonPagePreview(lesson: com.hadihariri.sketchpad.learn.LearnLesson, page: Int, handedness: Handedness = Handedness.LEFT) = SketchpadTheme {
    com.hadihariri.sketchpad.ui.learn.LessonScreen(lesson, SilentSound, handedness, {}, {}, {}, startPage = page)
}

@Preview(widthDp = 400, heightDp = 860) @Composable fun Intervals1Preview() = LessonPagePreview(com.hadihariri.sketchpad.learn.Learn.intervals, 0)
@Preview(widthDp = 400, heightDp = 860) @Composable fun Intervals2Preview() = LessonPagePreview(com.hadihariri.sketchpad.learn.Learn.intervals, 1)
@Preview(widthDp = 400, heightDp = 860) @Composable fun Intervals3Preview() = LessonPagePreview(com.hadihariri.sketchpad.learn.Learn.intervals, 2)
@Preview(widthDp = 400, heightDp = 860) @Composable fun Intervals4Preview() = LessonPagePreview(com.hadihariri.sketchpad.learn.Learn.intervals, 3)
@Preview(widthDp = 400, heightDp = 860) @Composable fun Intervals5Preview() = LessonPagePreview(com.hadihariri.sketchpad.learn.Learn.intervals, 4)
@Preview(widthDp = 400, heightDp = 860) @Composable fun Intervals6Preview() = LessonPagePreview(com.hadihariri.sketchpad.learn.Learn.intervals, 5)
@Preview(widthDp = 400, heightDp = 860) @Composable fun Intervals6RightHandedPreview() = LessonPagePreview(com.hadihariri.sketchpad.learn.Learn.intervals, 5, Handedness.RIGHT)
@Preview(widthDp = 400, heightDp = 860) @Composable fun Chords1Preview() = LessonPagePreview(com.hadihariri.sketchpad.learn.Learn.chords, 0)
@Preview(widthDp = 400, heightDp = 860) @Composable fun Chords1RightHandedPreview() = LessonPagePreview(com.hadihariri.sketchpad.learn.Learn.chords, 0, Handedness.RIGHT)
@Preview(widthDp = 400, heightDp = 860) @Composable fun Chords2Preview() = LessonPagePreview(com.hadihariri.sketchpad.learn.Learn.chords, 1)
@Preview(widthDp = 400, heightDp = 860) @Composable fun Chords3Preview() = LessonPagePreview(com.hadihariri.sketchpad.learn.Learn.chords, 2)
@Preview(widthDp = 400, heightDp = 860) @Composable fun Chords4Preview() = LessonPagePreview(com.hadihariri.sketchpad.learn.Learn.chords, 3)
@Preview(widthDp = 400, heightDp = 860) @Composable fun Chords5Preview() = LessonPagePreview(com.hadihariri.sketchpad.learn.Learn.chords, 4)
@Preview(widthDp = 400, heightDp = 860) @Composable fun Chords6Preview() = LessonPagePreview(com.hadihariri.sketchpad.learn.Learn.chords, 5)
