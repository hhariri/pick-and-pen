package com.hadihariri.sketchpad.ui.flow

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hadihariri.sketchpad.audio.Sound
import com.hadihariri.sketchpad.flow.FlowViewModel
import com.hadihariri.sketchpad.flow.Step
import com.hadihariri.sketchpad.settings.Handedness
import com.hadihariri.sketchpad.theory.diatonicChords
import com.hadihariri.sketchpad.ui.SketchpadColours
import com.hadihariri.sketchpad.ui.components.GlassPanel
import com.hadihariri.sketchpad.ui.components.SectionLabel
import com.hadihariri.sketchpad.ui.components.StepScaffold

/** The guided flow: the shared step template, with the current step's content inside. */
@Composable
fun FlowScreen(
    viewModel: FlowViewModel,
    sound: Sound,
    onOpenSettings: () -> Unit,
    onOpenCircle: () -> Unit,
    handedness: Handedness = Handedness.RIGHT,
    onHome: (() -> Unit)? = null,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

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
                onStartOver = viewModel::startOver,
            )
            Step.PROGRESSION -> ProgressionStep(
                song = state.song,
                sound = sound,
                onProgressionChosen = viewModel::chooseProgression,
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
                onOpenSettings = onOpenSettings,
            )
            Step.EXPORT -> ExportStep(song = state.song)
        }
    }
}

