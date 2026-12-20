package com.hadihariri.pickandpen.ui.flow

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hadihariri.pickandpen.audio.Sound
import com.hadihariri.pickandpen.flow.Ring
import com.hadihariri.pickandpen.settings.Handedness
import com.hadihariri.pickandpen.song.PracticeIdea
import com.hadihariri.pickandpen.song.SongDraft
import com.hadihariri.pickandpen.theory.Chord
import com.hadihariri.pickandpen.theory.Key
import com.hadihariri.pickandpen.theory.ScaleChoice
import com.hadihariri.pickandpen.ui.PickAndPenColours
import com.hadihariri.pickandpen.ui.components.CircleButton
import com.hadihariri.pickandpen.ui.components.GlassPanel
import com.hadihariri.pickandpen.ui.components.KeepScreenOn
import com.hadihariri.pickandpen.ui.components.OutlineButton
import com.hadihariri.pickandpen.ui.components.SectionLabel

/**
 * Your loop: one part going round, and three things to try over it, in order. Nothing is locked
 * and nothing is scored; a soft button suggests the next idea once you're comfortable.
 */
@Composable
fun LoopStep(
    song: SongDraft,
    sound: Sound,
    handedness: Handedness,
    onPractice: (PracticeIdea) -> Unit,
    onOpenSettings: () -> Unit,
) {
    val key = song.key ?: return
    val loop = remember(song) { song.loopOnly() }
    val chords = remember(loop) { loop.allChords() }
    if (chords.isEmpty()) return

    var started by remember { mutableStateOf(false) }
    val looping by sound.looping.collectAsStateWithLifecycle()
    val isPlaying = started && looping != null
    val bar = (if (isPlaying) rememberCurrentBar(looping) else null) ?: 0
    KeepScreenOn(isPlaying)
    DisposableEffect(Unit) { onDispose { sound.stop() } }

    val idea = song.practice
    val play = { sound.loop(chords, song.tempo, song.rhythm) }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        LoopPlayer(
            chords = chords,
            bar = bar,
            isPlaying = isPlaying,
            status = if (isPlaying) "Looping at ${song.tempo} BPM, ${song.rhythm.name.lowercase()}. Bar ${bar + 1} of ${chords.size}."
            else "Press play to loop your chords at ${song.tempo} BPM.",
            onToggle = {
                if (isPlaying) { started = false; sound.stop() } else { started = true; play() }
            },
        )

        SectionLabel("Try this")
        PracticeTabs(idea, onSelect = onPractice)
        PracticeNeck(
            idea = idea,
            key = key,
            chords = chords,
            bar = bar,
            isPlaying = isPlaying,
            handedness = handedness,
            sound = sound,
            onOpenSettings = onOpenSettings,
        )

        idea.next?.let { next ->
            OutlineButton("Comfortable? Try ${next.doing}", { onPractice(next) }, Modifier.fillMaxWidth())
        }
    }
}

/** The loop's chords as a strip, the bar playing now lit, with the play button underneath. */
@Composable
internal fun LoopPlayer(chords: List<Chord>, bar: Int, isPlaying: Boolean, status: String, onToggle: () -> Unit) {
    GlassPanel {
        ChordStrip(chords, if (isPlaying) bar else null)
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            CircleButton(onClick = onToggle, size = 52.dp) { if (isPlaying) StopIcon() else PlayIcon() }
            Spacer(Modifier.width(12.dp))
            Text(status, style = MaterialTheme.typography.bodyMedium, color = PickAndPenColours.text.copy(alpha = 0.85f))
        }
    }
}

/** One cell per bar. Long loops wrap onto more rows of four. */
@Composable
internal fun ChordStrip(chords: List<Chord>, current: Int?) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        chords.withIndex().chunked(4).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                row.forEach { (i, chord) ->
                    val lit = i == current
                    Box(
                        Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(12.dp))
                            .background(if (lit) PickAndPenColours.accent else PickAndPenColours.faint),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(chord.shortSymbol, style = MaterialTheme.typography.titleLarge,
                            color = if (lit) PickAndPenColours.onAccent else PickAndPenColours.text.copy(alpha = 0.85f))
                    }
                }
                repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

/** Land on the chord, Aim for the next, Fill the gap: all open, in the order they're suggested. */
@Composable
internal fun PracticeTabs(selected: PracticeIdea, onSelect: (PracticeIdea) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(PickAndPenColours.faint).padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        PracticeIdea.entries.forEach { idea ->
            val on = idea == selected
            Box(
                Modifier.weight(1f).heightIn(min = 44.dp).clip(RoundedCornerShape(12.dp))
                    .background(if (on) PickAndPenColours.accent else Color.Transparent)
                    .clickable(role = Role.Tab) { onSelect(idea) }.padding(4.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(idea.label, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center,
                    color = if (on) PickAndPenColours.onAccent else PickAndPenColours.text.copy(alpha = 0.85f))
            }
        }
    }
}

/**
 * What to try, and the neck to try it on. Land on the chord rings the chord playing now.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PracticeNeck(
    idea: PracticeIdea,
    key: Key,
    chords: List<Chord>,
    bar: Int,
    isPlaying: Boolean,
    handedness: Handedness,
    sound: Sound,
    onOpenSettings: () -> Unit,
) {
    var choice by rememberSaveable { mutableStateOf(ScaleChoice.PENTATONIC) }
    val chord = chords[bar]

    Text(
        "Play only the ringed notes. They are the notes of the chord playing now, so they always fit. When the chord changes, the rings move. Follow them.",
        style = MaterialTheme.typography.bodyMedium, color = PickAndPenColours.text.copy(alpha = 0.85f),
    )
    GlassPanel {
        NeckHeader(key, choice, handedness, onOpenSettings)
        Spacer(Modifier.height(10.dp))
        FretboardView(
            key = key, choice = choice, chord = chord, next = null,
            leftHanded = handedness == Handedness.LEFT, showNext = false, onTap = sound::playNote,
        )
        Spacer(Modifier.height(10.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp), itemVerticalAlignment = Alignment.CenterVertically) {
            LegendItem(PickAndPenColours.tonic, Ring.NONE, "Root (${key.tonic.name})")
            LegendItem(NoteColour, Ring.NOW, if (isPlaying) "In ${chord.shortSymbol}, playing now" else "In ${chord.shortSymbol}, the first chord")
            LegendItem(NoteColour, Ring.NONE, "Rest of the scale")
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ScaleChoice.entries.forEach { option -> ScaleChip(option.title, option == choice) { choice = option } }
        }
    }
}

@Composable
internal fun NeckHeader(key: Key, choice: ScaleChoice, handedness: Handedness, onOpenSettings: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        SectionLabel(scaleTitle(key, choice), Modifier.weight(1f))
        Text(
            "${handedness.label} ›",
            style = MaterialTheme.typography.labelMedium,
            color = PickAndPenColours.subtleText,
            modifier = Modifier.clip(CircleShape).clickable(role = Role.Button, onClick = onOpenSettings).padding(horizontal = 6.dp, vertical = 4.dp),
        )
    }
}

@Composable
internal fun LegendText(text: String) =
    Text(text, style = MaterialTheme.typography.labelMedium, color = PickAndPenColours.subtleText)

/** A dot and what it means, kept together when the legend wraps. */
@Composable
internal fun LegendItem(colour: Color, ring: Ring, text: String, dashed: Boolean = false) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        LegendDot(colour, ring)
        Spacer(Modifier.width(6.dp))
        LegendText(text)
    }
}
