package com.hadihariri.pickandpen.ui.learn

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hadihariri.pickandpen.audio.Sound
import com.hadihariri.pickandpen.ui.PickAndPenColours
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// Small pieces the lesson pages share.

/** The colour (and text colour on top of it) for a distance label such as "R", "3", "b3", "5", "b7" or "8". */
fun labelColours(label: String): Pair<Color, Color> = when (label) {
    "R", "8" -> PickAndPenColours.root to PickAndPenColours.onRoot
    "3" -> PickAndPenColours.third to Color.White
    "b3" -> PickAndPenColours.flatThird to Color.White
    "5" -> PickAndPenColours.fifth to Color.White
    "b7" -> PickAndPenColours.flatSeventh to Color.White
    else -> PickAndPenColours.wrongNote to Color.White
}

/** A neck dot coloured by its label. */
fun labelledDot(string: Int, fret: Int, label: String, shown: String = label): NeckDot {
    val (bg, fg) = labelColours(label)
    return NeckDot(string, fret, shown, bg, fg)
}

/** A plain note dot (no job yet), e.g. the note names on the first page. */
fun noteDot(string: Int, fret: Int, name: String) = NeckDot(string, fret, name, PickAndPenColours.hiddenNote, PickAndPenColours.onAccent)

/**
 * Plays things in the background so pages stay simple. A new request cancels the last one,
 * so tapping quickly never stacks up sounds.
 */
class LessonPlayer(private val sound: Sound, private val scope: CoroutineScope) {
    private var job: Job? = null

    fun note(midi: Int) { job?.cancel(); sound.playNote(midi) }

    /** A metronome tick. Doesn't cancel anything, so it can sit under a chord. */
    fun click(accent: Boolean = false) = sound.click(accent)

    /** One note after another. */
    fun sequence(midi: List<Int>, gapMillis: Long = 420) {
        job?.cancel()
        job = scope.launch { midi.forEach { sound.playNote(it); delay(sound.pace.gap(gapMillis)) } }
    }

    /** Strummed together. */
    fun together(midi: List<Int>) { job?.cancel(); sound.strum(midi.sorted()) }

    /** Several chords, strummed one after another. */
    fun strums(chords: List<List<Int>>, gapMillis: Long = 1400) {
        job?.cancel()
        job = scope.launch { chords.forEach { sound.strum(it.sorted()); delay(sound.pace.gap(gapMillis)) } }
    }

    /** [first] on its own, then [second] on its own, then both together. */
    fun thenTogether(first: Int, second: Int) {
        job?.cancel()
        job = scope.launch {
            sound.playNote(first); delay(sound.pace.gap(600))
            sound.playNote(second); delay(sound.pace.gap(800))
            sound.strum(listOf(first, second).sorted())
        }
    }
}

@Composable
fun rememberLessonPlayer(sound: Sound): LessonPlayer {
    val scope = rememberCoroutineScope()
    return remember(sound) { LessonPlayer(sound, scope) }
}

@Composable
fun Body(text: String) = Text(text, style = MaterialTheme.typography.bodyMedium, color = PickAndPenColours.text.copy(alpha = 0.9f))

@Composable
fun Body(text: AnnotatedString) = Text(text, style = MaterialTheme.typography.bodyMedium, color = PickAndPenColours.text.copy(alpha = 0.9f))

@Composable
fun Small(text: String) = Text(text, style = MaterialTheme.typography.bodySmall, color = PickAndPenColours.subtleText)

/** A see-through panel, tighter than GlassPanel so necks get more width. */
@Composable
fun Panel(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier.fillMaxWidth().clip(shape).background(PickAndPenColours.glass).border(1.dp, PickAndPenColours.glassBorder, shape).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        content = content,
    )
}

/** A play button. [highlighted] gives it the gold border, for the one most worth pressing. */
@Composable
fun PlayButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, highlighted: Boolean = false) {
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier.heightIn(min = 46.dp).clip(shape).background(PickAndPenColours.glass)
            .border(if (highlighted) 2.dp else 1.dp, if (highlighted) PickAndPenColours.root else PickAndPenColours.glassBorder, shape)
            .clickable(role = Role.Button, onClick = onClick).padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Canvas(Modifier.size(10.dp)) {
            drawPath(Path().apply { moveTo(0f, 0f); lineTo(size.width, size.height / 2); lineTo(0f, size.height); close() }, Color.White)
        }
        Spacer(Modifier.width(8.dp))
        Text(text, style = MaterialTheme.typography.labelLarge, color = PickAndPenColours.text)
    }
}

/** A row of choices; the selected one is solid white. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun <T> Chips(options: List<T>, selected: T, label: (T) -> String, onSelect: (T) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        options.forEach { option ->
            val on = option == selected
            Text(
                label(option),
                Modifier.clip(CircleShape)
                    .background(if (on) PickAndPenColours.accent else Color.Transparent)
                    .border(1.dp, if (on) Color.Transparent else PickAndPenColours.glassBorder, CircleShape)
                    .clickable(role = Role.Button) { onSelect(option) }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                style = MaterialTheme.typography.labelLarge,
                color = if (on) PickAndPenColours.onAccent else PickAndPenColours.text,
            )
        }
    }
}

/** A coloured round badge with a short label, e.g. "b3". */
@Composable
fun LabelBadge(label: String, size: Int = 28, shown: String = label) {
    val (bg, fg) = labelColours(label)
    Box(Modifier.size(size.dp).clip(CircleShape).background(bg), contentAlignment = Alignment.Center) {
        Text(shown, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = fg)
    }
}

/** A badge followed by a line of text. */
@Composable
fun KeyLine(label: String, text: String, shown: String = label) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        LabelBadge(label, shown = shown)
        Text(text, style = MaterialTheme.typography.bodySmall, color = PickAndPenColours.text)
    }
}

@Composable
fun Heading(text: String) = Text(text, style = MaterialTheme.typography.titleLarge, color = PickAndPenColours.text)
