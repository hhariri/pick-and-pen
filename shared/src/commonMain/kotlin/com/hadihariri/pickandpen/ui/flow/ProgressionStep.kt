package com.hadihariri.pickandpen.ui.flow

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hadihariri.pickandpen.audio.Sound
import com.hadihariri.pickandpen.audio.LoopInfo
import com.hadihariri.pickandpen.song.Progression
import com.hadihariri.pickandpen.song.SongDraft
import com.hadihariri.pickandpen.song.StarterProgressions
import com.hadihariri.pickandpen.theory.Chord
import com.hadihariri.pickandpen.theory.Key
import com.hadihariri.pickandpen.theory.RomanNumeral
import com.hadihariri.pickandpen.ui.PickAndPenColours
import com.hadihariri.pickandpen.ui.components.CircleButton
import com.hadihariri.pickandpen.ui.gradient

/**
 * Step 2: starter progressions for the chosen feel. Tap one to pick it and hear it loop;
 * the chord that's sounding lights up as it plays.
 */
@Composable
fun ProgressionStep(
    song: SongDraft,
    sound: Sound,
    onProgressionChosen: (Progression) -> Unit,
    onOpenNumbers: (() -> Unit)? = null,
) {
    val feel = song.feel ?: return
    val key = song.key ?: return

    // Which card started the loop. The loop itself lives in ChordSound.
    var playing by remember { mutableStateOf<Progression?>(null) }
    val loop by sound.looping.collectAsStateWithLifecycle()
    val currentBar = rememberCurrentBar(loop)

    // Leaving this step (Next, Back, or the app closing) stops the music.
    DisposableEffect(Unit) { onDispose { sound.stop() } }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        if (onOpenNumbers != null) {
            Text(
                "What do I, vi and bVII mean?",
                style = MaterialTheme.typography.bodyMedium.copy(textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline),
                color = PickAndPenColours.root,
                modifier = Modifier.clickable(role = androidx.compose.ui.semantics.Role.Button) { sound.stop(); onOpenNumbers() },
            )
        }
        for (progression in StarterProgressions.forFeel(feel)) {
            val isPlaying = playing == progression && loop != null
            ProgressionCard(
                progression = progression,
                key = key,
                selected = song.progression == progression,
                accent = feel.gradient,
                playingBar = if (isPlaying) currentBar else null,
                isPlaying = isPlaying,
                onPick = {
                    onProgressionChosen(progression)
                    playing = progression
                    sound.loop(progression.chordsIn(key), sound.pace.previewTempo(song.tempo))
                },
                onStop = {
                    playing = null
                    sound.stop()
                },
            )
        }
    }
}

/** Re-checks the playing bar on every frame while a loop runs; null when nothing is looping. */
@Composable
internal fun rememberCurrentBar(loop: LoopInfo?): Int? {
    val bar by produceState<Int?>(initialValue = null, loop) {
        if (loop == null) {
            value = null
            return@produceState
        }
        while (true) {
            withFrameMillis { value = loop.currentBar() }
        }
    }
    return bar
}

private val CardShape = RoundedCornerShape(24.dp)

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ProgressionCard(
    progression: Progression,
    key: Key,
    selected: Boolean,
    accent: List<Color>,
    playingBar: Int?,
    isPlaying: Boolean,
    onPick: () -> Unit,
    onStop: () -> Unit,
) {
    val chords = progression.chordsIn(key)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(CardShape)
            .background(if (selected) Brush.linearGradient(accent.map { it.copy(alpha = 0.35f) }) else Brush.linearGradient(listOf(PickAndPenColours.glass, PickAndPenColours.glass)))
            .border(if (selected) 2.dp else 1.dp, if (selected) Brush.linearGradient(accent) else Brush.linearGradient(listOf(PickAndPenColours.glassBorder, PickAndPenColours.glassBorder)), CardShape)
            .clickable(role = Role.RadioButton, onClick = onPick)
            .padding(18.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(progression.name, style = MaterialTheme.typography.titleLarge, color = PickAndPenColours.text)
                Text(
                    "${progression.bars.size} bars",
                    style = MaterialTheme.typography.bodySmall,
                    color = PickAndPenColours.subtleText,
                )
            }
            CircleButton(onClick = if (isPlaying) onStop else onPick, size = 44.dp) {
                if (isPlaying) StopIcon() else PlayIcon()
            }
        }
        Spacer(Modifier.height(14.dp))
        // Four bars to a line, the way chord charts are written, so a 12-bar reads as three lines.
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            maxItemsInEachRow = 4,
        ) {
            chords.forEachIndexed { bar, chord ->
                ChordChip(chord, progression.numerals[bar], lit = bar == playingBar)
            }
        }
        Spacer(Modifier.height(14.dp))
        Text(progression.why, style = MaterialTheme.typography.bodyMedium, color = PickAndPenColours.subtleText)
    }
}

/** One bar: the chord name, with its Roman numeral underneath. White while it's sounding. */
@Composable
private fun ChordChip(chord: Chord, numeral: RomanNumeral, lit: Boolean) {
    Column(
        Modifier
            .widthIn(min = 58.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (lit) PickAndPenColours.accent else PickAndPenColours.faint)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val colour = if (lit) PickAndPenColours.onAccent else PickAndPenColours.text
        Text(chord.shortSymbol, style = MaterialTheme.typography.titleMedium, color = colour, textAlign = TextAlign.Center)
        Text(numeral.text, style = MaterialTheme.typography.bodySmall, color = colour.copy(alpha = 0.7f))
    }
}

@Composable
internal fun PlayIcon() = Canvas(Modifier.size(14.dp)) {
    val w = size.width
    drawPath(Path().apply { moveTo(w * 0.15f, 0f); lineTo(w, w / 2); lineTo(w * 0.15f, w); close() }, PickAndPenColours.text)
}

@Composable
internal fun StopIcon() = Canvas(Modifier.size(12.dp)) {
    drawRect(PickAndPenColours.text, Offset.Zero, Size(size.width, size.height))
}
