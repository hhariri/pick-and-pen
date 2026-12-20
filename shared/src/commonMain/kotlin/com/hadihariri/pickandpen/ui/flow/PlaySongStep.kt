package com.hadihariri.pickandpen.ui.flow

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hadihariri.pickandpen.audio.Sound
import com.hadihariri.pickandpen.flow.ChordChange
import com.hadihariri.pickandpen.settings.AimWindow
import com.hadihariri.pickandpen.settings.FillMode
import com.hadihariri.pickandpen.settings.Handedness
import com.hadihariri.pickandpen.song.PracticeIdea
import com.hadihariri.pickandpen.song.SongDraft
import com.hadihariri.pickandpen.ui.PickAndPenColours
import com.hadihariri.pickandpen.ui.components.CircleButton
import com.hadihariri.pickandpen.ui.components.GlassPanel
import com.hadihariri.pickandpen.ui.components.KeepScreenOn
import com.hadihariri.pickandpen.ui.components.SectionLabel

/** Where a bar of the whole song falls: which block of the order, and which bar inside it. */
internal data class SongPosition(val section: Int, val barInSection: Int)

internal fun positionOf(bar: Int, barsPerSection: List<Int>): SongPosition {
    var start = 0
    barsPerSection.forEachIndexed { i, bars ->
        if (bar < start + bars) return SongPosition(i, bar - start)
        start += bars
    }
    return SongPosition(0, 0)
}

/**
 * Play the song: the whole song going round (or one part of it on a loop), with the same three
 * things to try as Your loop. The timeline shows where you are.
 */
@Composable
fun PlaySongStep(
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
    val lengths = remember(song) { song.barsPerSection() }
    if (song.order.isEmpty() || lengths.sum() == 0) return

    var wholeSong by remember { mutableStateOf(true) }
    var looped by remember { mutableIntStateOf(0) }
    val loopedSection = looped.coerceIn(0, song.order.lastIndex)
    val chords = remember(song, wholeSong, loopedSection) {
        if (wholeSong) song.allChords() else song.chordsOf(song.order[loopedSection])
    }
    if (chords.isEmpty()) return

    var started by remember { mutableStateOf(false) }
    val looping by sound.looping.collectAsStateWithLifecycle()
    val isPlaying = started && looping != null
    val bar = ((if (isPlaying) rememberCurrentBar(looping) else null) ?: 0).coerceIn(0, chords.lastIndex)
    val beat = if (isPlaying) rememberCurrentBeat(looping) else null
    KeepScreenOn(isPlaying)
    DisposableEffect(Unit) { onDispose { sound.stop() } }

    val position = if (wholeSong) positionOf(bar, lengths) else SongPosition(loopedSection, bar)
    val section = position.section
    val partName = song.part(song.order[section].partId)?.type?.label ?: ""
    val idea = song.practice
    val aimingAt = ChordChange.aimingAt(chords, bar, inLastBeat = beat == 3, window = aimWindow, playing = isPlaying)
    val gap = fillMode.takeIf { idea == PracticeIdea.FILL }
    val play = { sound.loopWithGap(chords, song.tempo, song.rhythm, gap) }
    // A new backing (another part, whole song, fill mode): start again with it.
    LaunchedEffect(gap, chords) { if (started) play() }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        GlassPanel {
            SectionLabel(timelineTitle(song))
            Spacer(Modifier.height(10.dp))
            SongTimeline(
                song = song,
                playing = section.takeIf { isPlaying || !wholeSong },
                playhead = if (isPlaying) (position.barInSection + (beat ?: 0) / 4f) / lengths[section].coerceAtLeast(1) else null,
                onTap = { i -> looped = i; wholeSong = false },
            )
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ScaleChip("Whole song", wholeSong) { wholeSong = true }
                ScaleChip("Loop this part", !wholeSong) { looped = section; wholeSong = false }
            }
            Spacer(Modifier.height(12.dp))
            SectionLabel(if (wholeSong) "Now: $partName" else "Looping: $partName")
            Spacer(Modifier.height(8.dp))
            ChordStrip(song.chordsOf(song.order[section]), if (isPlaying) position.barInSection else null)
            when (idea) {
                PracticeIdea.AIM -> { Spacer(Modifier.height(8.dp)); BeatStrip(beat, listOf("1", "2", "3", "4"), chords[(bar + 1) % chords.size].shortSymbol + " next", 3.takeIf { aimWindow == AimWindow.LAST_BEAT }) }
                PracticeIdea.FILL -> { Spacer(Modifier.height(8.dp)); FillStrip(fillMode, bar, beat) }
                PracticeIdea.LAND -> {}
            }
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircleButton(onClick = { if (isPlaying) { started = false; sound.stop() } else { started = true; play() } }, size = 52.dp) {
                    if (isPlaying) StopIcon() else PlayIcon()
                }
                Spacer(Modifier.width(12.dp))
                Text(
                    when {
                        !isPlaying && wholeSong -> "Press play to hear the whole song at ${song.tempo} BPM. It goes round when it ends."
                        !isPlaying -> "Press play to loop the ${partName.lowercase()}. Tap another part in the timeline to loop that one."
                        wholeSong -> "$partName, bar ${position.barInSection + 1} of ${lengths[section]}. Bar ${bar + 1} of ${chords.size} in the song."
                        else -> "Looping the ${partName.lowercase()}, bar ${bar + 1} of ${chords.size}."
                    },
                    style = MaterialTheme.typography.bodyMedium, color = PickAndPenColours.text.copy(alpha = 0.85f),
                )
            }
        }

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
