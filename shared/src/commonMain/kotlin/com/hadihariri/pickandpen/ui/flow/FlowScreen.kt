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
    showNextChord: Boolean = false,
    onHome: (() -> Unit)? = null,
    /** Opens the Keys page that explains I, vi and bVII. Null hides the link. */
    onOpenNumbers: (() -> Unit)? = null,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var confirmingStartOver by remember { mutableStateOf(false) }
    if (confirmingStartOver) {
        ConfirmDialog(
            title = "Start a new song?",
            text = "This clears the song you're working on and goes back to step 1.",
            confirmLabel = "Start over",
            keepLabel = "Keep my song",
            onConfirm = { confirmingStartOver = false; sound.stop(); viewModel.startOver() },
            onDismiss = { confirmingStartOver = false },
        )
    }

    StepScaffold(
        stepNumber = state.stepNumber,
        totalSteps = state.totalSteps,
        title = state.step.title,
        subtitle = state.step.subtitle,
        nextLabel = state.nextLabel,
        nextEnabled = state.canGoNext,
        onNext = viewModel::next,
        backEnabled = state.canGoBack,
        onBack = viewModel::back,
        onWhy = onOpenCircle,
        onSettings = onOpenSettings,
        onHome = onHome,
        onStartOver = { confirmingStartOver = true },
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
                onStartOver = { confirmingStartOver = true },
            )
            Step.PROGRESSION -> ProgressionStep(
                song = state.song,
                sound = sound,
                onProgressionChosen = viewModel::chooseProgression,
                onOpenNumbers = onOpenNumbers,
            )
            Step.STRUCTURE -> StructureStep(
                song = state.song,
                sound = sound,
                onChorusChosen = viewModel::chooseChorus,
                onAddSection = viewModel::addSection,
                onRemoveSection = viewModel::removeSection,
                onMoveSection = viewModel::moveSection,
            )
            Step.RHYTHM -> RhythmStep(
                song = state.song,
                sound = sound,
                onStyleChosen = viewModel::chooseStyle,
                onPatternChosen = viewModel::chooseRhythm,
            )
            Step.PLAY -> PlayStep(
                song = state.song,
                sound = sound,
                handedness = handedness,
                showNextChord = showNextChord,
                onOpenSettings = onOpenSettings,
            )
            Step.EXPORT -> ExportStep(song = state.song)
        }
    }
}

