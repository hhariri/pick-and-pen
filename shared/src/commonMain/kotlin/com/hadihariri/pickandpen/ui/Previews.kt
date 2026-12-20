package com.hadihariri.pickandpen.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.tooling.preview.Preview
import com.hadihariri.pickandpen.audio.SilentSound
import com.hadihariri.pickandpen.song.ChorusSuggestions
import com.hadihariri.pickandpen.song.PartSuggestions
import com.hadihariri.pickandpen.song.SectionType
import com.hadihariri.pickandpen.ui.flow.AddPartSheet
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.hadihariri.pickandpen.settings.GuitarSound
import com.hadihariri.pickandpen.settings.Handedness
import com.hadihariri.pickandpen.settings.Settings
import com.hadihariri.pickandpen.ui.settings.SettingsContent
import com.hadihariri.pickandpen.song.Feel
import com.hadihariri.pickandpen.song.PlayStyle
import com.hadihariri.pickandpen.song.RhythmPatterns
import com.hadihariri.pickandpen.song.StarterProgressions
import com.hadihariri.pickandpen.theory.Key
import com.hadihariri.pickandpen.ui.circle.CircleOfFifthsScreen
import com.hadihariri.pickandpen.ui.circle.WhyScreen
import com.hadihariri.pickandpen.ui.flow.FlowScreen
import com.hadihariri.pickandpen.flow.FlowViewModel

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
fun Step1EmptyPreview() = PickAndPenTheme {
    FlowScreen(remember { flowAt { } }, SilentSound, {}, {})
}

@Preview(widthDp = 400, heightDp = 860)
@Composable
fun Step1PickedPreview() = PickAndPenTheme {
    FlowScreen(remember { flowAt { chooseFeel(Feel.EPIC) } }, SilentSound, {}, {})
}

@Preview(widthDp = 400, heightDp = 860)
@Composable
fun Step2ProgressionPreview() = PickAndPenTheme {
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

@Preview(widthDp = 400, heightDp = 1500)
@Composable
fun Step3StrumPreview() = PickAndPenTheme {
    FlowScreen(remember { songAtRhythm(Feel.BLUESY, PlayStyle.STRUM) }, SilentSound, {}, {})
}

@Preview(widthDp = 400, heightDp = 1500)
@Composable
fun Step3FingerpickPreview() = PickAndPenTheme {
    FlowScreen(remember { songAtRhythm(Feel.SAD, PlayStyle.FINGERPICK) }, SilentSound, {}, {})
}

/** A song filled in up to step 4, with the first pattern of [style] picked. */
private fun songAtRhythm(feel: Feel, style: PlayStyle) = flowAt {
    chooseFeel(feel)
    val verse = StarterProgressions.forFeel(feel).first()
    chooseProgression(verse)
    next(); next()
    chooseRhythm(RhythmPatterns.forStyle(style)[1])
}

@Preview(widthDp = 400, heightDp = 1150)
@Composable
fun PlaySongRightHandedPreview() = PickAndPenTheme {
    FlowScreen(remember { songAtPlay(Feel.SAD) }, SilentSound, {}, {}, Handedness.RIGHT)
}

@Preview(widthDp = 400, heightDp = 1150)
@Composable
fun PlaySongLeftHandedPreview() = PickAndPenTheme {
    FlowScreen(remember { songAtPlay(Feel.BLUESY) }, SilentSound, {}, {}, Handedness.LEFT)
}

/** The timeline while the song plays: the chorus lit, the playhead partway through it. */
@Preview(widthDp = 400, heightDp = 160)
@Composable
fun TimelinePlayingPreview() = PickAndPenTheme {
    val song = remember { grownSong().state.value.song }
    Box(Modifier.background(PickAndPenColours.backdropBottom).padding(20.dp)) {
        com.hadihariri.pickandpen.ui.flow.SongTimeline(song, playing = 2, playhead = 0.4f)
    }
}

@Preview(widthDp = 400, heightDp = 1200)
@Composable
fun Step6ExportPreview() = PickAndPenTheme {
    FlowScreen(remember { songAtPlay(Feel.SAD).apply { next() } }, SilentSound, {}, {})
}

/** A loop with a chorus added, sitting on Play the song. */
private fun songAtPlay(feel: Feel) = songAtRhythm(feel, PlayStyle.STRUM).apply {
    chooseChorus(ChorusSuggestions.forVerse(state.value.song.progression!!, feel).first())
    goTo(com.hadihariri.pickandpen.flow.Step.PLAY_SONG)
}

@Preview(widthDp = 400, heightDp = 1150)
@Composable
fun LoopPreview() = PickAndPenTheme {
    FlowScreen(remember { songAtRhythm(Feel.SAD, PlayStyle.STRUM).apply { next() } }, SilentSound, {}, {})
}

@Preview(widthDp = 400, heightDp = 1150)
@Composable
fun LoopLeftHandedPreview() = PickAndPenTheme {
    FlowScreen(remember { songAtRhythm(Feel.BLUESY, PlayStyle.STRUM).apply { next() } }, SilentSound, {}, {}, Handedness.LEFT)
}

@Preview(widthDp = 400, heightDp = 1250)
@Composable
fun LoopAimPreview() = PickAndPenTheme {
    FlowScreen(remember { songAtRhythm(Feel.SAD, PlayStyle.STRUM).apply { next(); choosePractice(com.hadihariri.pickandpen.song.PracticeIdea.AIM) } }, SilentSound, {}, {})
}

@Preview(widthDp = 400, heightDp = 1300)
@Composable
fun LoopFillPreview() = PickAndPenTheme {
    FlowScreen(remember { songAtRhythm(Feel.SAD, PlayStyle.STRUM).apply { next(); choosePractice(com.hadihariri.pickandpen.song.PracticeIdea.FILL) } }, SilentSound, {}, {})
}

// ---- Grow it into a song ----

private fun grownSong() = songAtRhythm(Feel.SAD, PlayStyle.STRUM).apply {
    next() // Your loop
    next() // Grow it into a song
    val verse = state.value.song.progression!!
    val chorus = PartSuggestions.forPart(SectionType.CHORUS, verse, Feel.SAD, true).first()
    addPart(SectionType.CHORUS, chorus, chorus.bars.size * 2)
    val intro = PartSuggestions.forPart(SectionType.INTRO, verse, Feel.SAD, true).first()
    addPart(SectionType.INTRO, intro, intro.bars.size)
    moveSection(state.value.song.order.lastIndex, 0)
    val lastChorus = state.value.song.order.last()
    setBlockBars(lastChorus.key, state.value.song.barsOf(lastChorus) + chorus.bars.size)
}

@Preview(widthDp = 400, heightDp = 900)
@Composable
fun SongLoopOnlyPreview() = PickAndPenTheme {
    FlowScreen(remember { songAtRhythm(Feel.SAD, PlayStyle.STRUM).apply { next(); next() } }, SilentSound, {}, {})
}

@Preview(widthDp = 400, heightDp = 1300)
@Composable
fun SongGrownPreview() = PickAndPenTheme {
    FlowScreen(remember { grownSong() }, SilentSound, {}, {})
}

@Preview(widthDp = 400, heightDp = 1100)
@Composable
fun AddPartSheetPreview() = PickAndPenTheme {
    val flow = remember { songAtRhythm(Feel.SAD, PlayStyle.STRUM) }
    val song = flow.state.value.song
    Box(Modifier.background(PickAndPenColours.backdropBottom).padding(top = 20.dp)) {
        AddPartSheet(song, song.key!!, SilentSound, { _, _, _ -> }, {})
    }
}

// ---- Your songs ----

private fun songsLibrary() = flowAt {
    chooseFeel(Feel.SAD); chooseProgression(StarterProgressions.forFeel(Feel.SAD).first())
    createSong(); chooseFeel(Feel.UPLIFTING); chooseProgression(StarterProgressions.forFeel(Feel.UPLIFTING).first())
    chooseChorus(ChorusSuggestions.forVerse(StarterProgressions.forFeel(Feel.UPLIFTING).first(), Feel.UPLIFTING).first())
    renameSong(library.value.currentId!!, "Rainy morning")
    createSong(); chooseFeel(Feel.BLUESY); chooseProgression(StarterProgressions.forFeel(Feel.BLUESY).first())
    renameSong(library.value.currentId!!, "Slow blues idea")
}

@Preview(widthDp = 400, heightDp = 860)
@Composable
fun SongsPreview() = PickAndPenTheme {
    val vm = remember { songsLibrary() }
    com.hadihariri.pickandpen.ui.songs.SongsScreen(vm.library.value.songs, 0, null, {}, {}, {}, { _, _ -> }, {}, {}, {}, {})
}

@Preview(widthDp = 400, heightDp = 860)
@Composable
fun SongsDeletedPreview() = PickAndPenTheme {
    val vm = remember { songsLibrary().apply { deleteSong(library.value.songs.last().id) } }
    com.hadihariri.pickandpen.ui.songs.SongsScreen(vm.library.value.songs, 0, vm.lastDeleted.value, {}, {}, {}, { _, _ -> }, {}, {}, {}, {})
}

@Preview(widthDp = 400, heightDp = 860)
@Composable
fun SongsEmptyPreview() = PickAndPenTheme {
    com.hadihariri.pickandpen.ui.songs.SongsScreen(emptyList(), 0, null, {}, {}, {}, { _, _ -> }, {}, {}, {}, {})
}

@Preview(widthDp = 400, heightDp = 1900)
@Composable
fun WhySadPreview() = PickAndPenTheme {
    WhyScreen(remember { songAtPlay(Feel.SAD).state.value.song }, SilentSound, {}, {})
}

@Preview(widthDp = 400, heightDp = 1900)
@Composable
fun WhyBluesPreview() = PickAndPenTheme {
    WhyScreen(remember { songAtPlay(Feel.BLUESY).state.value.song }, SilentSound, {}, {})
}

@Preview(widthDp = 400, heightDp = 860)
@Composable
fun SettingsPreview() = PickAndPenTheme {
    SettingsContent(Settings(Handedness.LEFT, GuitarSound.WARM), {}, {}, {}, onHear = {}, onBack = {})
}

@Preview(widthDp = 400, heightDp = 860)
@Composable
fun CircleOfFifthsPreview() = PickAndPenTheme {
    CircleOfFifthsScreen(Key.minor("B"), SilentSound) {}
}

// ---- Learning: Home and the two lessons, page by page ----

@Preview(widthDp = 400, heightDp = 860)
@Composable
fun HomePreview() = PickAndPenTheme {
    com.hadihariri.pickandpen.ui.learn.HomeScreen(com.hadihariri.pickandpen.learn.Progress(setOf("intervals"), mapOf("chords" to 2)), {}, {}, {}, songCount = 3, carryOn = "Untitled in A minor")
}

@Composable
private fun LessonPagePreview(lesson: com.hadihariri.pickandpen.learn.LearnLesson, page: Int, handedness: Handedness = Handedness.LEFT) = PickAndPenTheme {
    com.hadihariri.pickandpen.ui.learn.LessonScreen(lesson, SilentSound, handedness, {}, {}, {}, startPage = page)
}

@Preview(widthDp = 400, heightDp = 860) @Composable fun Intervals1Preview() = LessonPagePreview(com.hadihariri.pickandpen.learn.Learn.intervals, 0)
@Preview(widthDp = 400, heightDp = 860) @Composable fun Intervals2Preview() = LessonPagePreview(com.hadihariri.pickandpen.learn.Learn.intervals, 1)
@Preview(widthDp = 400, heightDp = 860) @Composable fun Intervals3Preview() = LessonPagePreview(com.hadihariri.pickandpen.learn.Learn.intervals, 2)
@Preview(widthDp = 400, heightDp = 860) @Composable fun Intervals4Preview() = LessonPagePreview(com.hadihariri.pickandpen.learn.Learn.intervals, 3)
@Preview(widthDp = 400, heightDp = 860) @Composable fun Intervals5Preview() = LessonPagePreview(com.hadihariri.pickandpen.learn.Learn.intervals, 4)
@Preview(widthDp = 400, heightDp = 860) @Composable fun Intervals6Preview() = LessonPagePreview(com.hadihariri.pickandpen.learn.Learn.intervals, 5)
@Preview(widthDp = 400, heightDp = 860) @Composable fun Intervals6RightHandedPreview() = LessonPagePreview(com.hadihariri.pickandpen.learn.Learn.intervals, 5, Handedness.RIGHT)
@Preview(widthDp = 400, heightDp = 860) @Composable fun Chords1Preview() = LessonPagePreview(com.hadihariri.pickandpen.learn.Learn.chords, 0)
@Preview(widthDp = 400, heightDp = 860) @Composable fun Chords1RightHandedPreview() = LessonPagePreview(com.hadihariri.pickandpen.learn.Learn.chords, 0, Handedness.RIGHT)
@Preview(widthDp = 400, heightDp = 860) @Composable fun Chords2Preview() = LessonPagePreview(com.hadihariri.pickandpen.learn.Learn.chords, 1)
@Preview(widthDp = 400, heightDp = 860) @Composable fun Chords3Preview() = LessonPagePreview(com.hadihariri.pickandpen.learn.Learn.chords, 2)
@Preview(widthDp = 400, heightDp = 860) @Composable fun Chords4Preview() = LessonPagePreview(com.hadihariri.pickandpen.learn.Learn.chords, 3)
@Preview(widthDp = 400, heightDp = 860) @Composable fun Chords5Preview() = LessonPagePreview(com.hadihariri.pickandpen.learn.Learn.chords, 4)
@Preview(widthDp = 400, heightDp = 860) @Composable fun Chords6Preview() = LessonPagePreview(com.hadihariri.pickandpen.learn.Learn.chords, 5)
