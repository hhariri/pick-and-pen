package com.hadihariri.pickandpen.ui.flow

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hadihariri.pickandpen.audio.Sound
import com.hadihariri.pickandpen.audio.LoopRenderer
import com.hadihariri.pickandpen.song.ChorusSuggestions
import com.hadihariri.pickandpen.song.Progression
import com.hadihariri.pickandpen.song.Section
import com.hadihariri.pickandpen.song.SectionType
import com.hadihariri.pickandpen.song.SongDraft
import com.hadihariri.pickandpen.ui.PickAndPenColours
import com.hadihariri.pickandpen.ui.components.CircleButton
import com.hadihariri.pickandpen.ui.components.GlassPanel
import com.hadihariri.pickandpen.ui.components.SectionLabel
import com.hadihariri.pickandpen.ui.gradient
import kotlin.math.roundToInt

/** What's looping right now: one chorus suggestion, or the whole song. */
private sealed interface Playing {
    data class Chorus(val progression: Progression) : Playing
    data object WholeSong : Playing
}

/**
 * Step 3: pick chorus chords (suggested to contrast with your verse), then lay the song out.
 */
@Composable
fun StructureStep(
    song: SongDraft,
    sound: Sound,
    onChorusChosen: (Progression) -> Unit,
    onAddSection: (SectionType) -> Unit,
    onRemoveSection: (Int) -> Unit,
    onMoveSection: (from: Int, to: Int) -> Unit,
) {
    val feel = song.feel ?: return
    val key = song.key ?: return
    val verse = song.progression ?: return

    var playing by remember { mutableStateOf<Playing?>(null) }
    val loop by sound.looping.collectAsStateWithLifecycle()
    val currentBar = rememberCurrentBar(loop)
    if (loop == null && playing != null) playing = null

    DisposableEffect(Unit) { onDispose { sound.stop() } }

    // --- Chorus ---
    SectionLabel("Chorus chords")
    Spacer(Modifier.height(10.dp))
    val suggestions = remember(verse, feel) { ChorusSuggestions.forVerse(verse, feel) }
    ChorusSuggestions.intro(verse, feel)?.let { intro ->
        Text(intro, style = MaterialTheme.typography.bodyMedium, color = PickAndPenColours.subtleText)
        Spacer(Modifier.height(12.dp))
    }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        for (suggestion in suggestions) {
            val isPlaying = playing == Playing.Chorus(suggestion)
            ProgressionCard(
                progression = suggestion,
                key = key,
                selected = song.chorus == suggestion,
                accent = feel.gradient,
                playingBar = if (isPlaying) currentBar else null,
                isPlaying = isPlaying,
                onPick = {
                    onChorusChosen(suggestion)
                    playing = Playing.Chorus(suggestion)
                    sound.loop(suggestion.chordsIn(key), sound.pace.previewTempo(song.tempo), song.rhythm)
                },
                onStop = { sound.stop() },
            )
        }
    }

    // --- Layout ---
    Spacer(Modifier.height(28.dp))
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            SectionLabel("Song layout")
            val bars = song.barsPerSection().sum()
            val seconds = bars * LoopRenderer.barMillis(song.tempo) / 1000
            Text(
                "$bars bars · ${seconds / 60}:${(seconds % 60).toString().padStart(2, '0')}",
                style = MaterialTheme.typography.bodySmall,
                color = PickAndPenColours.subtleText,
            )
        }
        val songPlaying = playing == Playing.WholeSong
        CircleButton(
            onClick = {
                if (songPlaying) {
                    sound.stop()
                } else if (song.layout.isNotEmpty()) {
                    playing = Playing.WholeSong
                    sound.loop(song.allChords(), song.tempo, song.rhythm)
                }
            },
            size = 44.dp,
        ) { if (songPlaying) StopIcon() else PlayIcon() }
    }
    Spacer(Modifier.height(4.dp))
    Text(
        "Reorder with the arrows, or grab the dotted handle on the left and drag.",
        style = MaterialTheme.typography.bodySmall,
        color = PickAndPenColours.subtleText,
    )
    Spacer(Modifier.height(10.dp))

    val playingSection = if (playing == Playing.WholeSong && currentBar != null) sectionAt(currentBar, song.barsPerSection()) else null
    DraggableLayout(
        song = song,
        playingSection = playingSection,
        onRemove = onRemoveSection,
        onMove = onMoveSection,
    )

    Spacer(Modifier.height(14.dp))
    AddSectionChips(onAddSection)
}

/** Which section a bar number falls in, given each section's length. */
private fun sectionAt(bar: Int, barsPerSection: List<Int>): Int? {
    var remaining = bar
    barsPerSection.forEachIndexed { i, n ->
        if (remaining < n) return i
        remaining -= n
    }
    return null
}

private val RowHeight = 64.dp
private val RowGap = 8.dp

/**
 * The song's sections as a list you can rearrange: tap the arrows, or grab the dotted handle and drag.
 *
 * How the drag works: while you hold the handle we move its row with your finger (graphicsLayer translation).
 * Every row is the same height, so the distance dragged divided by the row height tells us how many
 * places it moved. When you let go we tell the ViewModel, and the list redraws in the new order.
 */
@Composable
private fun DraggableLayout(
    song: SongDraft,
    playingSection: Int?,
    onRemove: (Int) -> Unit,
    onMove: (Int, Int) -> Unit,
) {
    val rowPx = with(LocalDensity.current) { (RowHeight + RowGap).toPx() }
    var dragging by remember { mutableStateOf<Int?>(null) }
    var dragOffset by remember { mutableFloatStateOf(0f) }
    val layout by rememberUpdatedState(song.layout)

    Column(verticalArrangement = Arrangement.spacedBy(RowGap)) {
        song.layout.forEachIndexed { index, section ->
            // key(): Compose follows each section by its id, not its position, as they move.
            key(section.id) {
                val isDragged = dragging == index
                SectionRow(
                    section = section,
                    chords = song.progressionFor(section.type)?.chordsIn(song.key!!)?.joinToString("  ") { it.shortSymbol }.orEmpty(),
                    lit = playingSection == index,
                    lifted = isDragged,
                    canMoveUp = index > 0,
                    canMoveDown = index < song.layout.lastIndex,
                    onMoveUp = { onMove(index, index - 1) },
                    onMoveDown = { onMove(index, index + 1) },
                    onRemove = { onRemove(section.id) },
                    modifier = Modifier
                        .zIndex(if (isDragged) 1f else 0f)
                        .graphicsLayer { translationY = if (isDragged) dragOffset else 0f },
                    // The handle starts a drag as soon as you move your finger on it. No long-press needed.
                    handleModifier = Modifier
                        .pointerInput(section.id) {
                            detectDragGestures(
                                onDragStart = {
                                    dragging = layout.indexOfFirst { it.id == section.id }
                                    dragOffset = 0f
                                },
                                onDrag = { change, amount ->
                                    change.consume()
                                    dragOffset += amount.y
                                },
                                onDragEnd = {
                                    val from = dragging
                                    if (from != null) {
                                        val to = (from + (dragOffset / rowPx).roundToInt()).coerceIn(0, layout.lastIndex)
                                        onMove(from, to)
                                    }
                                    dragging = null
                                    dragOffset = 0f
                                },
                                onDragCancel = {
                                    dragging = null
                                    dragOffset = 0f
                                },
                            )
                        },
                )
            }
        }
    }
}

private val RowShape = RoundedCornerShape(18.dp)

@Composable
private fun SectionRow(
    section: Section,
    chords: String,
    lit: Boolean,
    lifted: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier,
    handleModifier: Modifier,
) {
    Row(
        modifier
            .fillMaxWidth()
            .height(RowHeight)
            .clip(RowShape)
            .background(
                when {
                    lit -> PickAndPenColours.accent
                    lifted -> PickAndPenColours.glassBorder
                    else -> PickAndPenColours.glass
                },
            )
            .border(1.dp, if (lifted) PickAndPenColours.accent else PickAndPenColours.glassBorder, RowShape)
            .padding(end = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val textColour = if (lit) PickAndPenColours.onAccent else PickAndPenColours.text
        // A generous touch area around the dots, so the handle is easy to grab.
        Box(handleModifier.fillMaxHeight().width(40.dp), contentAlignment = Alignment.Center) {
            DragHandle(textColour.copy(alpha = 0.6f))
        }
        Column(Modifier.weight(1f)) {
            Text(section.type.label, style = MaterialTheme.typography.titleMedium, color = textColour)
            Text(chords, style = MaterialTheme.typography.bodySmall, color = textColour.copy(alpha = 0.7f), maxLines = 1)
        }
        RowAction(enabled = canMoveUp, onClick = onMoveUp) { Chevron(up = true, colour = textColour.copy(alpha = if (canMoveUp) 0.9f else 0.25f)) }
        RowAction(enabled = canMoveDown, onClick = onMoveDown) { Chevron(up = false, colour = textColour.copy(alpha = if (canMoveDown) 0.9f else 0.25f)) }
        RowAction(enabled = true, onClick = onRemove) { Text("✕", color = textColour.copy(alpha = 0.6f)) }
    }
}

@Composable
private fun RowAction(enabled: Boolean, onClick: () -> Unit, content: @Composable () -> Unit) {
    Box(
        Modifier.size(36.dp).clip(CircleShape).clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { content() }
}

/** A small up or down arrowhead. */
@Composable
private fun Chevron(up: Boolean, colour: Color) = Canvas(Modifier.size(14.dp)) {
    val w = size.width
    val tipY = if (up) w * 0.3f else w * 0.7f
    val baseY = if (up) w * 0.7f else w * 0.3f
    drawLine(colour, Offset(w * 0.15f, baseY), Offset(w * 0.5f, tipY), w * 0.14f, StrokeCap.Round)
    drawLine(colour, Offset(w * 0.5f, tipY), Offset(w * 0.85f, baseY), w * 0.14f, StrokeCap.Round)
}

/** Six dots: the usual "you can drag this" sign. */
@Composable
private fun DragHandle(colour: Color) = Canvas(Modifier.size(width = 14.dp, height = 22.dp)) {
    for (x in 0..1) for (y in 0..2) {
        drawCircle(colour, radius = size.width * 0.12f, center = Offset(size.width * (0.3f + x * 0.4f), size.height * (0.2f + y * 0.3f)))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddSectionChips(onAdd: (SectionType) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for (type in SectionType.entries) {
            Text(
                "+ ${type.label}",
                Modifier
                    .clip(CircleShape)
                    .border(1.dp, PickAndPenColours.glassBorder, CircleShape)
                    .clickable(role = Role.Button) { onAdd(type) }
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                style = MaterialTheme.typography.titleMedium,
                color = PickAndPenColours.text,
            )
        }
    }
}
