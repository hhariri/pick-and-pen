package com.hadihariri.pickandpen.ui.flow

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hadihariri.pickandpen.audio.Sound
import com.hadihariri.pickandpen.song.PatternEvent
import com.hadihariri.pickandpen.song.PlayStyle
import com.hadihariri.pickandpen.song.RhythmPattern
import com.hadihariri.pickandpen.song.RhythmPatterns
import com.hadihariri.pickandpen.song.SongDraft
import com.hadihariri.pickandpen.ui.PickAndPenColours
import com.hadihariri.pickandpen.ui.components.CircleButton
import com.hadihariri.pickandpen.ui.components.SectionLabel
import com.hadihariri.pickandpen.ui.gradient

/**
 * Step 4: strum or fingerpick, then a pattern. Each pattern is drawn the way a guitar teacher would
 * write it: arrows for strums, a mini tab for picking. Tap one to hear your verse played with it.
 */
@Composable
fun RhythmStep(
    song: SongDraft,
    sound: Sound,
    onStyleChosen: (PlayStyle) -> Unit,
    onPatternChosen: (RhythmPattern) -> Unit,
) {
    val feel = song.feel ?: return
    val key = song.key ?: return
    val verse = song.progression ?: return

    var playing by remember { mutableStateOf<RhythmPattern?>(null) }
    val loop by sound.looping.collectAsStateWithLifecycle()
    if (loop == null && playing != null) playing = null
    DisposableEffect(Unit) { onDispose { sound.stop() } }

    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        for (style in PlayStyle.entries) {
            StyleTile(
                style = style,
                selected = song.style == style,
                colours = feel.gradient,
                onClick = {
                    sound.stop()
                    onStyleChosen(style)
                },
                modifier = Modifier.weight(1f),
            )
        }
    }

    val style = song.style ?: return
    Spacer(Modifier.height(24.dp))
    SectionLabel("${style.title} patterns")
    Spacer(Modifier.height(10.dp))
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        for (pattern in RhythmPatterns.forStyle(style)) {
            val isPlaying = playing == pattern
            PatternCard(
                pattern = pattern,
                selected = song.rhythmId == pattern.id,
                suitsFeel = feel in pattern.suits,
                accent = feel.gradient,
                isPlaying = isPlaying,
                onPick = {
                    onPatternChosen(pattern)
                    playing = pattern
                    sound.loop(verse.chordsIn(key), song.tempo, pattern)
                },
                onStop = { sound.stop() },
            )
        }
    }
}

private val TileShape = RoundedCornerShape(24.dp)

@Composable
private fun StyleTile(style: PlayStyle, selected: Boolean, colours: List<Color>, onClick: () -> Unit, modifier: Modifier) {
    Column(
        modifier
            .height(150.dp)
            .shadow(if (selected) 18.dp else 0.dp, TileShape, ambientColor = colours[0], spotColor = colours[0])
            .clip(TileShape)
            .background(if (selected) Brush.linearGradient(colours) else Brush.linearGradient(listOf(PickAndPenColours.glass, PickAndPenColours.glass)))
            .border(if (selected) 3.dp else 1.dp, if (selected) Color.White else PickAndPenColours.glassBorder, TileShape)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(16.dp),
    ) {
        Canvas(Modifier.size(30.dp)) {
            if (style == PlayStyle.STRUM) {
                drawArrow(Offset(size.width * 0.3f, 0f), size.height, down = true, Color.White)
                drawArrow(Offset(size.width * 0.7f, 0f), size.height, down = false, Color.White)
            } else {
                for (i in 0..3) drawCircle(Color.White, size.width * 0.09f, Offset(size.width * (0.15f + i * 0.23f), size.height * (0.85f - i * 0.22f)))
            }
        }
        Spacer(Modifier.weight(1f))
        Text(style.title, style = MaterialTheme.typography.titleLarge, color = Color.White)
        Text(style.description, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.78f), maxLines = 3)
    }
}

private val CardShape = RoundedCornerShape(24.dp)

@Composable
private fun PatternCard(
    pattern: RhythmPattern,
    selected: Boolean,
    suitsFeel: Boolean,
    accent: List<Color>,
    isPlaying: Boolean,
    onPick: () -> Unit,
    onStop: () -> Unit,
) {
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
                Text(pattern.name, style = MaterialTheme.typography.titleLarge, color = PickAndPenColours.text)
                if (suitsFeel) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Suits your feel",
                        Modifier.clip(CircleShape).background(PickAndPenColours.faint).padding(horizontal = 10.dp, vertical = 3.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = PickAndPenColours.text,
                    )
                }
            }
            CircleButton(onClick = if (isPlaying) onStop else onPick, size = 44.dp) {
                if (isPlaying) StopIcon() else PlayIcon()
            }
        }
        Spacer(Modifier.height(14.dp))
        PatternDiagram(pattern)
        Spacer(Modifier.height(12.dp))
        Text(pattern.description, style = MaterialTheme.typography.bodyMedium, color = PickAndPenColours.subtleText)
    }
}

/**
 * The pattern drawn across one bar, with the beat counted underneath ("1 & 2 & ..." or "1 trip-let 2 ...").
 * Strums are arrows. Picking is a mini tab: five lines for the five strings (bass at the bottom), a dot per note.
 */
@Composable
private fun PatternDiagram(pattern: RhythmPattern) {
    val height = if (pattern.style == PlayStyle.STRUM) 44.dp else 64.dp
    Canvas(Modifier.fillMaxWidth().height(height)) {
        val slotWidth = size.width / pattern.slots
        fun slotCentre(tick: Int) = (tick / pattern.ticksPerSlot + 0.5f) * slotWidth

        // Faint marks on each beat.
        for (beat in 0 until 4) {
            val x = beat * size.width / 4
            drawLine(PickAndPenColours.faint, Offset(x, 0f), Offset(x, size.height), 1.dp.toPx())
        }

        when (pattern.style) {
            PlayStyle.STRUM -> for (event in pattern.events.filterIsInstance<PatternEvent.Strum>()) {
                drawArrow(Offset(slotCentre(event.tick), 0f), size.height, event.down, PickAndPenColours.text.copy(alpha = if (event.down) 1f else 0.75f))
            }
            PlayStyle.FINGERPICK -> {
                val gap = size.height / 5
                fun stringY(s: Int) = size.height - gap * (s + 0.5f) // string 0 (bass) at the bottom
                for (s in 0 until 5) drawLine(PickAndPenColours.glassBorder, Offset(0f, stringY(s)), Offset(size.width, stringY(s)), 1.dp.toPx())
                for (event in pattern.events.filterIsInstance<PatternEvent.Pick>()) {
                    for (s in event.strings) drawCircle(PickAndPenColours.text, gap * 0.38f, Offset(slotCentre(event.tick), stringY(s)))
                }
            }
        }
    }
    Spacer(Modifier.height(4.dp))
    Row(Modifier.fillMaxWidth()) {
        val perBeat = pattern.slots / 4
        for (slot in 0 until pattern.slots) {
            val label = when {
                slot % perBeat == 0 -> "${slot / perBeat + 1}"
                perBeat == 2 -> "&"
                else -> "·"
            }
            Text(
                label,
                Modifier.weight(1f),
                style = MaterialTheme.typography.bodySmall,
                color = if (slot % perBeat == 0) PickAndPenColours.text else PickAndPenColours.subtleText,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/** A vertical arrow centred on [top].x: pointing down for a down strum, up for an up strum. */
private fun DrawScope.drawArrow(top: Offset, length: Float, down: Boolean, colour: Color) {
    val stroke = length * 0.09f
    val y0 = top.y + stroke
    val y1 = top.y + length - stroke
    drawLine(colour, Offset(top.x, y0), Offset(top.x, y1), stroke, StrokeCap.Round)
    val tipY = if (down) y1 else y0
    val dir = if (down) -1 else 1
    val head = length * 0.28f
    drawLine(colour, Offset(top.x, tipY), Offset(top.x - head * 0.7f, tipY + dir * head), stroke, StrokeCap.Round)
    drawLine(colour, Offset(top.x, tipY), Offset(top.x + head * 0.7f, tipY + dir * head), stroke, StrokeCap.Round)
}
