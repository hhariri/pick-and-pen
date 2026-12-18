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
    SettingsContent(Settings(Handedness.LEFT, GuitarSound.WARM), {}, {}, {}, {})
}

@Preview(widthDp = 400, heightDp = 860)
@Composable
fun CircleOfFifthsPreview() = SketchpadTheme {
    CircleOfFifthsScreen(Key.minor("B"), SilentSound) {}
}

// ---- Learning: Home, the Chords skill, and a lesson step by step ----

@Preview(widthDp = 400, heightDp = 860)
@Composable
fun HomePreview() = SketchpadTheme {
    com.hadihariri.sketchpad.ui.learn.HomeScreen(setOf("chords-1", "chords-2"), {}, {}, {}, {})
}

@Preview(widthDp = 400, heightDp = 860)
@Composable
fun ChordsSkillPreview() = SketchpadTheme {
    com.hadihariri.sketchpad.ui.learn.SkillScreen(com.hadihariri.sketchpad.learn.ChordsSkill.skill, setOf("chords-1", "chords-2"), Handedness.RIGHT, {}, {})
}

@Preview(widthDp = 400, heightDp = 860)
@Composable
fun ChordsSkillLeftHandedPreview() = SketchpadTheme {
    com.hadihariri.sketchpad.ui.learn.SkillScreen(com.hadihariri.sketchpad.learn.ChordsSkill.skill, setOf("chords-1", "chords-2"), Handedness.LEFT, {}, {})
}

/** "Add the b7", moved on to step [step] (1 to 6), with each earlier step answered. */
private fun b7LessonAt(step: Int, build: com.hadihariri.sketchpad.learn.LessonViewModel.() -> Unit = {}) =
    com.hadihariri.sketchpad.learn.LessonViewModel(com.hadihariri.sketchpad.learn.ChordsSkill.addTheB7).apply {
        val answers = listOf<com.hadihariri.sketchpad.learn.LessonViewModel.() -> Unit>(
            { choose(1) }, { choose(1) }, {}, { tap(3, 2); check() }, { tap(4, 3); check() },
        )
        answers.take(step - 1).forEach { it(); next() }
        build()
    }

@Composable
private fun LessonPreview(step: Int, handedness: Handedness = Handedness.RIGHT, build: com.hadihariri.sketchpad.learn.LessonViewModel.() -> Unit = {}) = SketchpadTheme {
    com.hadihariri.sketchpad.ui.learn.LessonScreen(remember { b7LessonAt(step, build) }, SilentSound, handedness, {}, {})
}

@Preview(widthDp = 400, heightDp = 860)
@Composable
fun Lesson1ListenPreview() = LessonPreview(1) { choose(1) }

@Preview(widthDp = 400, heightDp = 860)
@Composable
fun Lesson2GuessPreview() = LessonPreview(2) { choose(0); choose(1) }

@Preview(widthDp = 400, heightDp = 860)
@Composable
fun Lesson3RulePreview() = LessonPreview(3)

@Preview(widthDp = 400, heightDp = 860)
@Composable
fun Lesson4BuildPreview() = LessonPreview(4) { check() }

@Preview(widthDp = 400, heightDp = 860)
@Composable
fun Lesson4BuildLeftHandedPreview() = LessonPreview(4, Handedness.LEFT) { tap(3, 2); check() }

@Preview(widthDp = 400, heightDp = 860)
@Composable
fun Lesson5OnYourOwnPreview() = LessonPreview(5) { showHint() }

@Preview(widthDp = 400, heightDp = 860)
@Composable
fun Lesson6UseItPreview() = LessonPreview(6)
