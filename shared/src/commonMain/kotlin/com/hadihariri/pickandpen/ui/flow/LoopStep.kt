package com.hadihariri.pickandpen.ui.flow

import androidx.compose.ui.text.font.FontWeight

import androidx.compose.ui.text.SpanStyle

import androidx.compose.ui.text.withStyle

import androidx.compose.ui.text.buildAnnotatedString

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
import com.hadihariri.pickandpen.flow.ChordChange
import com.hadihariri.pickandpen.audio.LoopInfo
import com.hadihariri.pickandpen.settings.AimWindow
import com.hadihariri.pickandpen.settings.FillMode
import com.hadihariri.pickandpen.song.Fills
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.produceState
import androidx.compose.runtime.withFrameMillis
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
    aimWindow: AimWindow = AimWindow.LAST_BEAT,
    onAimWindow: (AimWindow) -> Unit = {},
    fillMode: FillMode = FillMode.BEAT_FOUR,
    onFillMode: (FillMode) -> Unit = {},
) {
    val key = song.key ?: return
    val loop = remember(song) { song.loopOnly() }
    val chords = remember(loop) { loop.allChords() }
    if (chords.isEmpty()) return

    var started by remember { mutableStateOf(false) }
    val looping by sound.looping.collectAsStateWithLifecycle()
    val isPlaying = started && looping != null
    val bar = (if (isPlaying) rememberCurrentBar(looping) else null) ?: 0
    val beat = if (isPlaying) rememberCurrentBeat(looping) else null
    KeepScreenOn(isPlaying)
    DisposableEffect(Unit) { onDispose { sound.stop() } }

    val idea = song.practice
    val aimingAt = ChordChange.aimingAt(chords, bar, inLastBeat = beat == 3, window = aimWindow, playing = isPlaying)
    // Fill the gap leaves room in the backing; the other ideas play every beat.
    val gap = fillMode.takeIf { idea == PracticeIdea.FILL }
    val play = { sound.loopWithGap(chords, song.tempo, song.rhythm, gap) }
    // Switching idea or fill mode while it plays: start again with the new backing.
    LaunchedEffect(gap) { if (started) play() }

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
            beats = when (idea) {
                PracticeIdea.AIM -> { { BeatStrip(beat, labels = listOf("1", "2", "3", "4"), trailing = chords[(bar + 1) % chords.size].shortSymbol + " next", emphasise = 3.takeIf { aimWindow == AimWindow.LAST_BEAT }) } }
                PracticeIdea.FILL -> { { FillStrip(fillMode, bar, beat) } }
                PracticeIdea.LAND -> null
            },
        )

        SectionLabel("Try this")
        PracticeTabs(idea, onSelect = onPractice)
        PracticeNeck(
            idea = idea,
            key = key,
            chords = chords,
            bar = bar,
            aimingAt = aimingAt,
            isPlaying = isPlaying,
            handedness = handedness,
            sound = sound,
            onOpenSettings = onOpenSettings,
            aimWindow = aimWindow,
            onAimWindow = onAimWindow,
            fillMode = fillMode,
            onFillMode = onFillMode,
        )

        idea.next?.let { next ->
            OutlineButton("Comfortable? Try ${next.doing}", { onPractice(next) }, Modifier.fillMaxWidth())
        }
    }
}

/** The loop's chords as a strip, the bar playing now lit, with the play button underneath. */
@Composable
internal fun LoopPlayer(
    chords: List<Chord>,
    bar: Int,
    isPlaying: Boolean,
    status: String,
    onToggle: () -> Unit,
    beats: (@Composable () -> Unit)? = null,
) {
    GlassPanel {
        ChordStrip(chords, if (isPlaying) bar else null)
        if (beats != null) {
            Spacer(Modifier.height(8.dp))
            beats()
        }
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            CircleButton(onClick = onToggle, size = 52.dp) { if (isPlaying) StopIcon() else PlayIcon() }
            Spacer(Modifier.width(12.dp))
            Text(status, style = MaterialTheme.typography.bodyMedium, color = PickAndPenColours.text.copy(alpha = 0.85f))
        }
    }
}

/**
 * One cell per bar, each chord's notes under its name, so you learn what each chord is made of.
 * While it plays, the next chord's notes that it shares with this one turn teal. Long loops wrap
 * onto more rows of four.
 */
@Composable
internal fun ChordStrip(chords: List<Chord>, current: Int?) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        chords.withIndex().chunked(4).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                row.forEach { (i, chord) ->
                    val lit = i == current
                    val sharedWithNow = if (current != null && i == current + 1) ChordChange.shared(chord, chords[current]) else emptySet()
                    val colour = if (lit) PickAndPenColours.onAccent else PickAndPenColours.text.copy(alpha = 0.85f)
                    Column(
                        Modifier.weight(1f).height(64.dp).clip(RoundedCornerShape(12.dp))
                            .background(if (lit) PickAndPenColours.accent else PickAndPenColours.faint),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text(chord.shortSymbol, style = MaterialTheme.typography.titleLarge, color = colour)
                        Text(
                            buildAnnotatedString {
                                ChordChange.names(chord).forEachIndexed { n, name ->
                                    if (n > 0) append(" ")
                                    if (name in sharedWithNow) withStyle(SpanStyle(color = PickAndPenColours.third, fontWeight = FontWeight.Bold)) { append(name) }
                                    else append(name)
                                }
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (lit) PickAndPenColours.onAccent.copy(alpha = 0.75f) else PickAndPenColours.subtleText,
                            maxLines = 1,
                        )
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
 * What to try, and the neck to try it on. Land on the chord rings the chord playing now; Aim for the
 * next also shows the next chord's notes just before a change.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PracticeNeck(
    idea: PracticeIdea,
    key: Key,
    chords: List<Chord>,
    bar: Int,
    aimingAt: Chord?,
    isPlaying: Boolean,
    handedness: Handedness,
    sound: Sound,
    onOpenSettings: () -> Unit,
    aimWindow: AimWindow,
    onAimWindow: (AimWindow) -> Unit,
    fillMode: FillMode = FillMode.BEAT_FOUR,
    onFillMode: (FillMode) -> Unit = {},
) {
    var choice by rememberSaveable { mutableStateOf(ScaleChoice.PENTATONIC) }
    val chord = chords[bar]
    val upcoming = chords[(bar + 1) % chords.size]
    val aiming = idea == PracticeIdea.AIM
    val filling = idea == PracticeIdea.FILL
    // The change the fill leads into: from this bar, or from the quiet 4th bar.
    val fillFrom = if (fillMode == FillMode.FOURTH_BAR) bar / 4 * 4 + 3 else bar
    val fillInto = chords[(fillFrom + 1) % chords.size]
    val fill = remember(key, choice, fillInto, filling) {
        if (filling) Fills.example(key, choice, fillInto).withIndex().associate { (i, spot) -> (spot.string to spot.fret) to i + 1 } else emptyMap()
    }

    Text(
        when (idea) {
            PracticeIdea.LAND -> "Play only the ringed notes. They are the notes of the chord playing now, so they always fit. When the chord changes, the rings move. Follow them."
            PracticeIdea.AIM -> "In the ${aimWindow.label} before a change, the next chord's notes appear. Teal notes are in both chords, so they're the smoothest place to cross over. Hold one through the change and hear it fit both."
            PracticeIdea.FILL -> if (fillMode == FillMode.BEAT_FOUR)
                "Strum the chord for three beats. On beat 4 the backing drops out: play two or three notes, and end on a note of the next chord. Here's one to start with, then make up your own."
            else
                "Strum along for three bars. In the 4th bar the backing drops out: play a short riff, and end on a note of the chord that comes back in. Here's one to start with, then make up your own."
        },
        style = MaterialTheme.typography.bodyMedium, color = PickAndPenColours.text.copy(alpha = 0.85f),
    )
    GlassPanel {
        NeckHeader(key, choice, handedness, onOpenSettings)
        Spacer(Modifier.height(10.dp))
        FretboardView(
            key = key, choice = choice, chord = chord,
            next = if (aiming) aimingAt else null,
            leftHanded = handedness == Handedness.LEFT,
            showNext = aiming,
            onTap = sound::playNote,
            extraNotes = if (aiming) aimingAt?.notes.orEmpty() else emptyList(),
            numbered = fill,
        )
        Spacer(Modifier.height(10.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp), itemVerticalAlignment = Alignment.CenterVertically) {
            if (filling) {
                LegendItem(PickAndPenColours.tonic, Ring.NONE, "Root (${key.tonic.name})")
                NumberedLegend("A fill to try, in order, into ${fillInto.shortSymbol}")
            } else if (aiming && upcoming.symbol != chord.symbol) {
                LegendItem(NoteColour, Ring.BOTH, "In ${chord.shortSymbol} and ${upcoming.shortSymbol}")
                LegendItem(NoteColour, Ring.NOW, "${chord.shortSymbol} only")
                LegendItem(NoteColour, Ring.NEXT, "${upcoming.shortSymbol} only")
            } else {
                LegendItem(PickAndPenColours.tonic, Ring.NONE, "Root (${key.tonic.name})")
                LegendItem(NoteColour, Ring.NOW, if (isPlaying) "In ${chord.shortSymbol}, playing now" else "In ${chord.shortSymbol}, the first chord")
                LegendItem(NoteColour, Ring.NONE, "Rest of the scale")
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ScaleChoice.entries.forEach { option -> ScaleChip(option.title, option == choice) { choice = option } }
        }
    }
    if (filling) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Fill on", style = MaterialTheme.typography.bodyMedium, color = PickAndPenColours.text, modifier = Modifier.weight(1f))
            FillMode.entries.forEach { mode ->
                Spacer(Modifier.width(6.dp))
                ScaleChip(mode.label, mode == fillMode) { onFillMode(mode) }
            }
        }
    }
    if (aiming) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Show the next chord for", style = MaterialTheme.typography.bodyMedium, color = PickAndPenColours.text, modifier = Modifier.weight(1f))
            AimWindow.entries.forEach { window ->
                Spacer(Modifier.width(6.dp))
                ScaleChip(window.label, window == aimWindow) { onAimWindow(window) }
            }
        }
    }
}

/** The beats of the bar, the one sounding now lit, with a note on the right such as "F next". */
@Composable
internal fun BeatStrip(beat: Int?, labels: List<String>, trailing: String? = null, emphasise: Int? = null) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        labels.forEachIndexed { i, label ->
            val lit = i == beat
            val marked = i == emphasise
            Box(
                Modifier.weight(1f).height(30.dp).clip(RoundedCornerShape(8.dp))
                    .background(
                        when {
                            lit -> PickAndPenColours.accent
                            marked -> PickAndPenColours.third.copy(alpha = 0.5f)
                            else -> PickAndPenColours.faint
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(label, style = MaterialTheme.typography.labelMedium,
                    color = if (lit) PickAndPenColours.onAccent else PickAndPenColours.text.copy(alpha = 0.85f))
            }
        }
        if (trailing != null) {
            Text(trailing, style = MaterialTheme.typography.labelMedium, color = PickAndPenColours.third, modifier = Modifier.padding(start = 4.dp))
        }
    }
}

/** Strum, strum, strum, fill: where the gap is, with the beat (or bar) sounding now lit. */
@Composable
internal fun FillStrip(mode: FillMode, bar: Int, beat: Int?) {
    when (mode) {
        FillMode.BEAT_FOUR -> BeatStrip(beat, listOf("1 strum", "2 strum", "3 strum", "4 fill"), emphasise = 3)
        FillMode.FOURTH_BAR -> BeatStrip(if (beat == null) null else bar % 4, listOf("Bar 1", "Bar 2", "Bar 3", "Bar 4 fill"), emphasise = 3)
    }
}

/** A small "1 2 3" and what the numbers mean. */
@Composable
internal fun NumberedLegend(text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        (1..Fills.LENGTH).forEach { n ->
            Box(Modifier.size(16.dp).clip(CircleShape).background(PickAndPenColours.accent), contentAlignment = Alignment.Center) {
                Text("$n", style = MaterialTheme.typography.labelSmall, color = PickAndPenColours.onAccent)
            }
        }
        Spacer(Modifier.width(2.dp))
        LegendText(text)
    }
}

/** Which beat of the bar is sounding, 0 to 3, updated every frame. */
@Composable
internal fun rememberCurrentBeat(loop: LoopInfo?): Int? {
    val beat by produceState<Int?>(initialValue = null, loop) {
        if (loop == null) { value = null; return@produceState }
        while (true) { withFrameMillis { value = loop.currentBeat() } }
    }
    return beat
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
