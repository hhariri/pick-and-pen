package com.hadihariri.pickandpen.ui.flow

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hadihariri.pickandpen.audio.Sound
import com.hadihariri.pickandpen.flow.FlowViewModel
import com.hadihariri.pickandpen.flow.Step
import com.hadihariri.pickandpen.settings.AimWindow
import com.hadihariri.pickandpen.settings.FillMode
import com.hadihariri.pickandpen.flow.displayName
import com.hadihariri.pickandpen.settings.Handedness
import com.hadihariri.pickandpen.theory.diatonicChords
import com.hadihariri.pickandpen.ui.PickAndPenColours
import com.hadihariri.pickandpen.ui.components.ConfirmDialog
import com.hadihariri.pickandpen.ui.components.GlassPanel
import com.hadihariri.pickandpen.ui.components.SectionLabel
import com.hadihariri.pickandpen.ui.components.StepScaffold

/** The guided flow: the shared step template, with the current step's content inside. */
@Composable
fun FlowScreen(
    viewModel: FlowViewModel,
    sound: Sound,
    onOpenSettings: () -> Unit,
    onOpenCircle: () -> Unit,
    handedness: Handedness = Handedness.RIGHT,
    aimWindow: AimWindow = AimWindow.LAST_BEAT,
    onAimWindow: (AimWindow) -> Unit = {},
    fillMode: FillMode = FillMode.BEAT_FOUR,
    onFillMode: (FillMode) -> Unit = {},
    onHome: (() -> Unit)? = null,
    /** Opens the Keys page that explains I, vi and bVII. Null hides the link. */
    onOpenNumbers: (() -> Unit)? = null,
    /** Opens the Bars and beats lesson, for "What is a bar?". */
    onOpenBars: (() -> Unit)? = null,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val library by viewModel.library.collectAsStateWithLifecycle()
    val songName = library.current?.displayName ?: "New song"
    val isLoop = state.step == Step.LOOP

    StepScaffold(
        stepNumber = state.stepNumber.takeIf { state.step.ordinal < Step.LOOP.ordinal },
        totalSteps = state.totalSteps,
        title = state.step.title,
        subtitle = state.step.subtitle,
        nextLabel = if (isLoop) "Grow it into a song" else state.nextLabel,
        nextEnabled = state.canGoNext,
        onNext = { sound.stop(); viewModel.next() },
        backEnabled = state.canGoBack,
        onBack = { sound.stop(); viewModel.back() },
        onWhy = onOpenCircle,
        onSettings = onOpenSettings,
        onHome = onHome?.let { home -> { sound.stop(); home() } },
        songName = songName,
    ) {
        when (state.step) {
            Step.FEEL -> FeelStep(
                song = state.song,
                onFeelChosen = { feel ->
                    viewModel.chooseFeel(feel)
                    sound.play(feel.key.diatonicChords().first().chord)
                },
                onKeyChanged = { key ->
                    viewModel.changeKey(key)
                    sound.play(key.diatonicChords().first().chord)
                },
                onTempoChanged = viewModel::changeTempo,
            )
            Step.PROGRESSION -> ProgressionStep(
                song = state.song,
                sound = sound,
                onProgressionChosen = viewModel::chooseProgression,
                onOpenNumbers = onOpenNumbers,
            )
            Step.LOOP -> LoopStep(
                song = state.song,
                sound = sound,
                handedness = handedness,
                onPractice = viewModel::choosePractice,
                onOpenSettings = onOpenSettings,
                aimWindow = aimWindow,
                onAimWindow = onAimWindow,
                fillMode = fillMode,
                onFillMode = onFillMode,
            )
            Step.SONG -> SongStep(
                song = state.song,
                sound = sound,
                actions = SongActions(
                    addPart = viewModel::addPart,
                    setPartBars = viewModel::setPartBars,
                    removePart = viewModel::removePart,
                    addBlock = viewModel::addBlock,
                    removeBlock = viewModel::removeSection,
                    moveBlock = viewModel::moveSection,
                    setBlockBars = viewModel::setBlockBars,
                    openBarsLesson = { sound.stop(); onOpenBars?.invoke() },
                ),
            )
            Step.RHYTHM -> RhythmStep(
                song = state.song,
                sound = sound,
                onStyleChosen = viewModel::chooseStyle,
                onPatternChosen = viewModel::chooseRhythm,
            )
            Step.PLAY_SONG -> PlaySongStep(
                song = state.song,
                sound = sound,
                handedness = handedness,
                onPractice = viewModel::choosePractice,
                onOpenSettings = onOpenSettings,
                aimWindow = aimWindow,
                onAimWindow = onAimWindow,
                fillMode = fillMode,
                onFillMode = onFillMode,
            )
            Step.EXPORT -> ExportStep(song = state.song)
        }
    }
}

