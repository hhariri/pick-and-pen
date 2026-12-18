package com.hadihariri.sketchpad.ui.learn

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hadihariri.sketchpad.audio.Sound
import com.hadihariri.sketchpad.learn.ChordCheck
import com.hadihariri.sketchpad.learn.ChordShape
import com.hadihariri.sketchpad.learn.Interval
import com.hadihariri.sketchpad.learn.Labels
import com.hadihariri.sketchpad.learn.LessonState
import com.hadihariri.sketchpad.learn.LessonStep
import com.hadihariri.sketchpad.learn.LessonViewModel
import com.hadihariri.sketchpad.learn.intervals
import com.hadihariri.sketchpad.learn.message
import com.hadihariri.sketchpad.learn.noteFor
import com.hadihariri.sketchpad.settings.Handedness
import com.hadihariri.sketchpad.ui.SketchpadColours
import com.hadihariri.sketchpad.ui.colour
import com.hadihariri.sketchpad.ui.components.CircleButton
import com.hadihariri.sketchpad.ui.components.CloseIcon
import com.hadihariri.sketchpad.ui.components.GlassPanel
import com.hadihariri.sketchpad.ui.components.OutlineButton
import com.hadihariri.sketchpad.ui.components.PrimaryButton
import com.hadihariri.sketchpad.ui.components.SectionLabel
import com.hadihariri.sketchpad.ui.onColour

/**
 * One lesson, one step at a time: a close button and progress bar on top, the step in the middle,
 * one big button at the bottom. Each kind of step has its own small composable below.
 */
@Composable
fun LessonScreen(
    viewModel: LessonViewModel,
    sound: Sound,
    handedness: Handedness,
    onClose: () -> Unit,
    onOpenCompose: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val leftHanded = handedness == Handedness.LEFT

    LaunchedEffect(state.finished) { if (state.finished) onClose() }
    // Never leave a loop playing when you leave the lesson.
    DisposableEffect(Unit) { onDispose { sound.stop() } }

    Column(
        Modifier.fillMaxSize().background(SketchpadColours.backdrop).safeDrawingPadding().padding(horizontal = 20.dp),
    ) {
        Row(Modifier.padding(top = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            CircleButton(onClick = onClose, size = 36.dp) { CloseIcon() }
            Spacer(Modifier.width(14.dp))
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                repeat(state.totalSteps) { i ->
                    Box(
                        Modifier.weight(1f).height(4.dp).clip(CircleShape)
                            .background(if (i < state.stepNumber) SketchpadColours.root else SketchpadColours.faint),
                    )
                }
            }
        }
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(top = 20.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            SectionLabel("${state.lesson.title} · ${state.stepNumber} of ${state.totalSteps}")
            Text(state.step.title, style = MaterialTheme.typography.headlineSmall, color = SketchpadColours.text)
            when (val step = state.step) {
                is LessonStep.Listen -> ListenStep(step, state.choice, sound, viewModel::choose)
                is LessonStep.Guess -> GuessStep(step, state.choice, sound, leftHanded, viewModel::choose)
                is LessonStep.Rule -> RuleStep(step)
                is LessonStep.Build -> BuildStep(step, state, sound, leftHanded, viewModel)
                is LessonStep.UseIt -> UseItStep(step, sound, onOpenCompose)
            }
        }
        Row(Modifier.padding(bottom = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            if (state.stepIndex > 0) {
                Text(
                    "Back",
                    Modifier.clip(CircleShape).clickable(role = Role.Button, onClick = viewModel::back)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    style = MaterialTheme.typography.labelLarge,
                    color = SketchpadColours.subtleText,
                )
                Spacer(Modifier.width(8.dp))
            }
            val build = state.step is LessonStep.Build && state.check != ChordCheck.Correct
            PrimaryButton(
                text = when {
                    build -> "Check"
                    state.isLastStep -> "Finish lesson"
                    else -> "Next  →"
                },
                onClick = if (build) viewModel::check else viewModel::next,
                enabled = build || state.canContinue,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun Body(text: String) =
    Text(text, style = MaterialTheme.typography.bodyMedium, color = SketchpadColours.text.copy(alpha = 0.88f))

/** A big play button for one chord. */
@Composable
private fun PlayTile(label: String, highlighted: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(18.dp)
    Row(
        modifier.height(64.dp).clip(shape).background(SketchpadColours.glass)
            .border(if (highlighted) 2.dp else 1.dp, if (highlighted) SketchpadColours.root else SketchpadColours.glassBorder, shape)
            .clickable(role = Role.Button, onClick = onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Canvas(Modifier.size(14.dp)) {
            drawPath(Path().apply { moveTo(0f, 0f); lineTo(size.width, size.height / 2); lineTo(0f, size.height); close() }, Color.White)
        }
        Spacer(Modifier.width(10.dp))
        Text(label, style = MaterialTheme.typography.titleLarge, color = SketchpadColours.text)
    }
}

/** An answer button. Green when it's right, faded when it's a wrong guess, outlined while unpicked. */
@Composable
private fun Option(text: String, detail: String, state: OptionState, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(14.dp)
    val (bg, border, fg) = when (state) {
        OptionState.RIGHT -> Triple(SketchpadColours.success, Color.Transparent, SketchpadColours.text)
        OptionState.PICKED -> Triple(SketchpadColours.faint, SketchpadColours.text, SketchpadColours.text)
        OptionState.WRONG -> Triple(Color.Transparent, SketchpadColours.faint, SketchpadColours.disabledText)
        OptionState.IDLE -> Triple(Color.Transparent, SketchpadColours.glassBorder, SketchpadColours.text)
    }
    Column(
        modifier.heightIn(min = 52.dp).clip(shape).background(bg).border(if (state == OptionState.PICKED) 2.dp else 1.dp, border, shape)
            .clickable(role = Role.Button, onClick = onClick).padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(text + if (state == OptionState.RIGHT) "  ✓" else "", style = MaterialTheme.typography.labelLarge, color = fg)
        if (detail.isNotEmpty()) Text(detail, style = MaterialTheme.typography.bodySmall, color = fg.copy(alpha = 0.8f))
    }
}

private enum class OptionState { IDLE, PICKED, RIGHT, WRONG }

@Composable
private fun ListenStep(step: LessonStep.Listen, choice: Int?, sound: Sound, onChoose: (Int) -> Unit) {
    var lastPlayed by remember(step) { mutableStateOf<Int?>(null) }
    Body(step.prompt)
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        step.chords.forEachIndexed { i, shape ->
            PlayTile(shape.chord.symbol, lastPlayed == i, onClick = { lastPlayed = i; sound.strum(shape.midi) }, Modifier.weight(1f))
        }
    }
    SectionLabel(step.question)
    step.options.chunked(2).forEachIndexed { row, pair ->
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            pair.forEachIndexed { col, option ->
                val i = row * 2 + col
                Option(option, "", if (choice == i) OptionState.PICKED else OptionState.IDLE, { onChoose(i) }, Modifier.weight(1f))
            }
            if (pair.size == 1) Spacer(Modifier.weight(1f))
        }
    }
    if (choice != null) GlassPanel { Body(step.explanation) }
}

@Composable
private fun GuessStep(step: LessonStep.Guess, choice: Int?, sound: Sound, leftHanded: Boolean, onChoose: (Int) -> Unit) {
    // Every option you've tried stays visible, so a wrong guess isn't hidden away.
    var tried by remember(step) { mutableStateOf(emptySet<Int>()) }
    GlassPanel {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            ChordChart(step.shape, leftHanded, width = 140.dp)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { Legend(step.shape) }
        }
    }
    Body(step.prompt)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        step.options.forEachIndexed { i, option ->
            val state = when {
                choice == i && i == step.answer -> OptionState.RIGHT
                i in tried && i != step.answer -> OptionState.WRONG
                else -> OptionState.IDLE
            }
            Option(option.label, option.detail.ifEmpty { "tap to hear" }, state, {
                tried = tried + i
                sound.strum(option.midi)
                onChoose(i)
            }, Modifier.weight(1f))
        }
    }
    if (choice == step.answer) GlassPanel { Body(step.explanation) }
    else if (choice != null) Body("Not quite. Listen to it against the others and try again.")
}

/** The notes of a shape's chord, each with its job: "R  A", "3  C#"… */
@Composable
private fun Legend(shape: ChordShape) {
    shape.chord.intervals.forEach { interval ->
        val note = shape.chord.noteFor(interval) ?: return@forEach
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Badge(interval)
            Text(note.name, style = MaterialTheme.typography.titleMedium, color = SketchpadColours.text)
        }
    }
}

@Composable
private fun Badge(interval: Interval) {
    Box(Modifier.size(30.dp).clip(CircleShape).background(interval.colour), contentAlignment = Alignment.Center) {
        Text(interval.label, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = interval.onColour)
    }
}

@Composable
private fun RuleStep(step: LessonStep.Rule) {
    Body(step.intro)
    GlassPanel {
        step.recipes.forEachIndexed { i, chord ->
            if (i > 0) Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(chord.symbol, style = MaterialTheme.typography.titleLarge, color = SketchpadColours.text, modifier = Modifier.width(64.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { chord.intervals.forEach { Badge(it) } }
                Spacer(Modifier.weight(1f))
                Text(chord.notes.joinToString(" "), style = MaterialTheme.typography.titleMedium, color = SketchpadColours.subtleText)
            }
        }
    }
    val shape = RoundedCornerShape(24.dp)
    Column(
        Modifier.fillMaxWidth().clip(shape).background(SketchpadColours.glass).border(1.dp, SketchpadColours.flatSeventh, shape).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        SectionLabel("The one thing to remember")
        Text(step.rule, style = MaterialTheme.typography.titleLarge, color = SketchpadColours.text)
        Text(step.detail, style = MaterialTheme.typography.bodyMedium, color = SketchpadColours.subtleText)
    }
    Body(step.outro)
}

@Composable
private fun BuildStep(step: LessonStep.Build, state: LessonState, sound: Sound, leftHanded: Boolean, viewModel: LessonViewModel) {
    val shape = state.shape ?: return
    // "Peek" shows every label until you change the shape. Help is there, but you have to ask for it.
    var peeking by remember(state.stepIndex, state.frets) { mutableStateOf(false) }
    val solved = state.check == ChordCheck.Correct
    val showAll = solved || peeking || step.labels == Labels.ALL
    val flagged = (state.check as? ChordCheck.WrongNotes)?.strings?.toSet().orEmpty()

    Body(step.prompt)
    GlassPanel {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ChordChart(
                shape = shape,
                leftHanded = leftHanded,
                width = 190.dp,
                label = { note ->
                    when {
                        showAll -> note.interval?.label ?: "?"
                        step.labels == Labels.ROOT_ONLY && note.interval == Interval.ROOT -> "R"
                        else -> null
                    }
                },
                flagged = flagged,
                onTap = if (solved) null else viewModel::tap,
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(step.target.symbol, style = MaterialTheme.typography.headlineSmall, color = SketchpadColours.text)
                Text(
                    when (step.labels) {
                        Labels.ALL -> "Every dot shows its job."
                        Labels.ROOT_ONLY -> "Only the root is labelled."
                        Labels.NONE -> "No labels this time."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = SketchpadColours.subtleText,
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            "Tap a fret to place a finger, tap it again to lift it. Tap above the nut to mute or open a string.",
            style = MaterialTheme.typography.bodySmall,
            color = SketchpadColours.subtleText,
        )
    }
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(SketchpadColours.glass).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("Your shape: ${shape.spaced}", style = MaterialTheme.typography.titleMedium, color = SketchpadColours.text, modifier = Modifier.weight(1f))
        Text(
            "Hear it",
            Modifier.clip(CircleShape).clickable(role = Role.Button) { sound.strum(shape.midi) }.padding(6.dp),
            style = MaterialTheme.typography.labelLarge,
            color = SketchpadColours.root,
        )
    }
    state.check?.let { check ->
        Text(
            check.message(step.target) + if (check == ChordCheck.Correct) " Your shape: ${shape.spaced}." else "",
            style = MaterialTheme.typography.titleMedium,
            color = if (check == ChordCheck.Correct) SketchpadColours.success else SketchpadColours.text,
        )
    }
    if (!solved) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlineButton(if (state.hintShown) "Hint shown" else "Hint", viewModel::showHint, Modifier.weight(1f), enabled = !state.hintShown)
            if (step.labels != Labels.ALL) OutlineButton(if (peeking) "Peeking" else "Peek", { peeking = true }, Modifier.weight(1f), enabled = !peeking)
            OutlineButton("Start over", viewModel::reset, Modifier.weight(1f))
        }
    }
    if (state.hintShown && !solved) GlassPanel { Body(step.hint) }
}

@Composable
private fun UseItStep(step: LessonStep.UseIt, sound: Sound, onOpenCompose: () -> Unit) {
    val looping by sound.looping.collectAsStateWithLifecycle()
    Body(step.prompt)
    GlassPanel {
        SectionLabel("Loop")
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            step.loop.forEachIndexed { i, chord ->
                val playing = looping?.let { (it.currentBar() == i) } == true
                Box(
                    Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(12.dp))
                        .background(if (playing) SketchpadColours.root else SketchpadColours.accent),
                    contentAlignment = Alignment.Center,
                ) { Text(chord.symbol, style = MaterialTheme.typography.labelLarge, color = SketchpadColours.onAccent) }
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(step.loopNote, style = MaterialTheme.typography.bodySmall, color = SketchpadColours.subtleText)
        Spacer(Modifier.height(12.dp))
        OutlineButton(if (looping != null) "Stop" else "Play the loop", {
            if (looping != null) sound.stop() else sound.loop(step.loop, tempo = 90)
        }, Modifier.fillMaxWidth())
    }
    val shape = RoundedCornerShape(24.dp)
    Column(
        Modifier.fillMaxWidth().clip(shape).background(SketchpadColours.glass).border(1.dp, SketchpadColours.success, shape).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(step.takeaway, style = MaterialTheme.typography.titleLarge, color = SketchpadColours.text)
        Text(step.takeawayDetail, style = MaterialTheme.typography.bodyMedium, color = SketchpadColours.subtleText)
    }
    OutlineButton("Write a song in Compose", { sound.stop(); onOpenCompose() }, Modifier.fillMaxWidth())
}
