package com.hadihariri.pickandpen.ui.flow

import androidx.compose.ui.graphics.PathEffect
import androidx.compose.foundation.layout.fillMaxWidth
import com.hadihariri.pickandpen.flow.ChordChange
import com.hadihariri.pickandpen.flow.Ring
import com.hadihariri.pickandpen.audio.LoopInfo
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.runtime.produceState
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.layout.Column

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hadihariri.pickandpen.audio.Sound
import com.hadihariri.pickandpen.settings.Handedness
import com.hadihariri.pickandpen.song.SongDraft
import com.hadihariri.pickandpen.theory.Chord
import com.hadihariri.pickandpen.theory.Fretboard
import com.hadihariri.pickandpen.theory.Key
import com.hadihariri.pickandpen.theory.ScaleChoice
import com.hadihariri.pickandpen.theory.notesFor
import com.hadihariri.pickandpen.ui.PickAndPenColours
import com.hadihariri.pickandpen.ui.components.CircleButton
import com.hadihariri.pickandpen.ui.components.GlassPanel
import com.hadihariri.pickandpen.ui.components.SectionLabel
import kotlin.math.roundToInt

/**
 * Step 5: loop the whole song and show where the good notes are on the neck.
 *
 * The scale is drawn as dots on a fretboard. The root is gold, and the notes of the chord that's
 * playing right now get a white ring, so you can see which notes will sound strongest at this moment.
 * Left-handed players get the neck mirrored, with the nut on the right, exactly as they see their guitar.
 */
@Composable
fun PlayStep(
    song: SongDraft,
    sound: Sound,
    handedness: Handedness,
    showNextChord: Boolean = false,
    onOpenSettings: () -> Unit,
) {
    val key = song.key ?: return
    val chords = remember(song) { song.allChords() }
    if (chords.isEmpty()) return

    var choice by rememberSaveable { mutableStateOf(ScaleChoice.PENTATONIC) }
    var started by remember { mutableStateOf(false) }
    val loop by sound.looping.collectAsStateWithLifecycle()
    val isPlaying = started && loop != null
    val bar = (if (isPlaying) rememberCurrentBar(loop) else null) ?: 0
    // In the last beat of a bar, the next chord's notes show too, so you can aim for them.
    val lastBeat = isPlaying && rememberLastBeat(loop)
    val next = chords[(bar + 1) % chords.size].takeIf { lastBeat }

    DisposableEffect(Unit) { onDispose { sound.stop() } }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        NowPlaying(
            song = song,
            chords = chords,
            bar = bar,
            isPlaying = isPlaying,
            onToggle = {
                if (isPlaying) {
                    started = false
                    sound.stop()
                } else {
                    started = true
                    sound.loop(chords, song.tempo, song.rhythm)
                }
            },
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ScaleChoice.entries.forEach { option ->
                ScaleChip(option.title, selected = option == choice, onClick = { choice = option })
            }
        }
        Text(choice.description, style = MaterialTheme.typography.bodyMedium, color = PickAndPenColours.subtleText)

        GlassPanel {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SectionLabel(scaleTitle(key, choice), Modifier.weight(1f))
                Text(
                    "${handedness.label} ›",
                    style = MaterialTheme.typography.labelMedium,
                    color = PickAndPenColours.subtleText,
                    modifier = Modifier.clip(CircleShape).clickable(role = Role.Button, onClick = onOpenSettings)
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                )
            }
            Spacer(Modifier.height(10.dp))
            FretboardView(
                key = key,
                choice = choice,
                chord = chords[bar],
                next = next,
                leftHanded = handedness == Handedness.LEFT,
                showNext = showNextChord,
                onTap = sound::playNote,
            )
            Spacer(Modifier.height(10.dp))
            Legend(key, chords[bar], chords[(bar + 1) % chords.size], isPlaying, showNextChord)
        }

        GlassPanel {
            SectionLabel("How to start")
            Spacer(Modifier.height(8.dp))
            listOf(
                "Pick two or three notes next to each other and just play with the rhythm. Timing matters more than notes.",
                "Start a phrase anywhere, but try ending it on a gold root. It sounds like coming home.",
                ChordChange.TIP,
            ).forEach { tip ->
                Text("•  $tip", style = MaterialTheme.typography.bodyMedium, color = PickAndPenColours.text,
                    modifier = Modifier.padding(vertical = 3.dp))
            }
        }
    }
}

/** Which chord is sounding, where we are in the song, and the play/stop button. */
@Composable
private fun NowPlaying(song: SongDraft, chords: List<Chord>, bar: Int, isPlaying: Boolean, onToggle: () -> Unit) {
    // Work out which section this bar belongs to, by walking through the section lengths.
    val lengths = song.barsPerSection()
    var start = 0
    var sectionIndex = 0
    while (sectionIndex < lengths.lastIndex && bar >= start + lengths[sectionIndex]) {
        start += lengths[sectionIndex]
        sectionIndex++
    }
    val section = song.layout.getOrNull(sectionIndex)
    val next = chords[(bar + 1) % chords.size]

    GlassPanel {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                SectionLabel(if (isPlaying) "Now playing" else "Ready when you are")
                // The chord's notes sit right next to its name, so you learn what each chord is made of.
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(chords[bar].symbol, style = MaterialTheme.typography.displaySmall, color = PickAndPenColours.text)
                    Spacer(Modifier.width(10.dp))
                    Text(ChordChange.notesText(chords[bar]), style = MaterialTheme.typography.titleMedium,
                        color = PickAndPenColours.subtleText, modifier = Modifier.padding(bottom = 6.dp))
                }
                Text(
                    if (isPlaying) "${section?.type?.label ?: ""} · bar ${bar - start + 1} of ${lengths.getOrElse(sectionIndex) { 0 }}"
                    else "Press play to loop your whole song with your ${song.rhythm.name.lowercase()} rhythm.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = PickAndPenColours.subtleText,
                )
                if (isPlaying) {
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(ChordChange.nextLabel(next), style = MaterialTheme.typography.titleSmall, color = PickAndPenColours.text)
                        Spacer(Modifier.width(8.dp))
                        Text(ChordChange.notesText(next), style = MaterialTheme.typography.labelMedium, color = PickAndPenColours.subtleText)
                    }
                }
            }
            Spacer(Modifier.width(12.dp))
            CircleButton(onClick = onToggle, size = 56.dp) { if (isPlaying) StopIcon() else PlayIcon() }
        }
    }
}

@Composable
internal fun ScaleChip(text: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .clip(CircleShape)
            .background(if (selected) PickAndPenColours.accent else Color.Transparent)
            .border(1.dp, if (selected) PickAndPenColours.accent else PickAndPenColours.glassBorder, CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge,
            color = if (selected) PickAndPenColours.onAccent else PickAndPenColours.text)
    }
}

@Composable
private fun Legend(key: Key, chord: Chord, next: Chord, isPlaying: Boolean, showNext: Boolean) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            LegendDot(PickAndPenColours.tonic, ring = Ring.NONE)
            Text("Root (${key.tonic.name})", style = MaterialTheme.typography.labelMedium, color = PickAndPenColours.subtleText)
            LegendDot(NoteColour, ring = Ring.NOW)
            Text(if (isPlaying) "In ${chord.symbol}, playing now" else "In ${chord.symbol}, the first chord",
                style = MaterialTheme.typography.labelMedium, color = PickAndPenColours.subtleText)
        }
        if (isPlaying && (showNext && next.symbol != chord.symbol || ChordChange.sharedText(chord, next) != null)) {
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                if (showNext && next.symbol != chord.symbol) {
                    LegendDot(NoteColour, ring = Ring.NEXT)
                    Text(ChordChange.nextLegend(next), style = MaterialTheme.typography.labelMedium, color = PickAndPenColours.subtleText)
                }
                LegendDot(NoteColour, ring = Ring.BOTH)
                Text(ChordChange.BOTH_LEGEND, style = MaterialTheme.typography.labelMedium, color = PickAndPenColours.subtleText)
            }
        }
    }
}

