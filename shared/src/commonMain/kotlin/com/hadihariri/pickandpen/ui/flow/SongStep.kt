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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.hadihariri.pickandpen.audio.Sound
import com.hadihariri.pickandpen.flow.SongSummary
import com.hadihariri.pickandpen.song.OrderEntry
import com.hadihariri.pickandpen.song.Part
import com.hadihariri.pickandpen.song.PartSuggestions
import com.hadihariri.pickandpen.song.Progression
import com.hadihariri.pickandpen.song.SectionType
import com.hadihariri.pickandpen.song.SongDraft
import com.hadihariri.pickandpen.theory.Key
import com.hadihariri.pickandpen.theory.Mode
import com.hadihariri.pickandpen.ui.PickAndPenColours
import com.hadihariri.pickandpen.ui.components.CircleButton
import com.hadihariri.pickandpen.ui.components.GlassPanel
import com.hadihariri.pickandpen.ui.components.OutlineButton
import com.hadihariri.pickandpen.ui.components.PrimaryButton
import com.hadihariri.pickandpen.ui.components.SectionLabel
import kotlin.math.roundToInt

/** Everything the song screen can ask the view model to do. */
class SongActions(
    val addPart: (SectionType, Progression, Int) -> Unit = { _, _, _ -> },
    val setPartBars: (Int, Int) -> Unit = { _, _ -> },
    val removePart: (Int) -> Unit = {},
    val addBlock: (Int) -> Unit = {},
    val removeBlock: (Int) -> Unit = {},
    val moveBlock: (Int, Int) -> Unit = { _, _ -> },
    val setBlockBars: (Int, Int?) -> Unit = { _, _ -> },
    /** Opens the Bars and beats lesson, for "What is a bar?". */
    val openBarsLesson: () -> Unit = {},
)

/**
 * Grow it into a song: the song as a timeline, its parts (each with its own chords and length),
 * and the order they play in. The loop is the verse; every other part is something you add.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SongStep(song: SongDraft, sound: Sound, actions: SongActions) {
    val key = song.key ?: return
    var adding by remember { mutableStateOf(false) }
    var editingBlock by remember { mutableStateOf<OrderEntry?>(null) }
    var addingBlock by remember { mutableStateOf(false) }
    DisposableEffect(Unit) { onDispose { sound.stop() } }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        GlassPanel {
            SectionLabel(timelineTitle(song))
            Spacer(Modifier.height(10.dp))
            SongTimeline(song, playing = null)
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            SectionLabel("Parts", Modifier.weight(1f))
            SmallAction("+ Add a part") { adding = true }
        }
        song.parts.forEach { part ->
            PartRow(
                part = part,
                key = key,
                isLoop = part.id == song.loop?.id,
                onBars = { actions.setPartBars(part.id, it) },
                onRemove = { actions.removePart(part.id) },
                onHear = { sound.loop(song.chordsOf(part), song.tempo, song.rhythm) },
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            SectionLabel("Song order", Modifier.weight(1f))
            SmallAction("+ Add to the order") { addingBlock = true }
        }
        DraggableOrder(
            song = song,
            onRemove = actions.removeBlock,
            onMove = actions.moveBlock,
            onTap = { editingBlock = it },
        )
        Text(
            "Drag to reorder. Tap a block in the order to change just that one, like a longer last chorus.",
            style = MaterialTheme.typography.bodySmall, color = PickAndPenColours.subtleText,
        )
    }

    if (adding) {
        val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(onDismissRequest = { sound.stop(); adding = false }, sheetState = sheet, containerColor = PickAndPenColours.backdropBottom) {
            AddPartSheet(
                song = song,
                key = key,
                sound = sound,
                onAdd = { type, progression, bars ->
                    sound.stop()
                    adding = false
                    actions.addPart(type, progression, bars)
                },
                onWhatIsABar = { sound.stop(); adding = false; actions.openBarsLesson() },
            )
        }
    }

    editingBlock?.let { entry ->
        val part = song.part(entry.partId)
        if (part != null) {
            val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            ModalBottomSheet(onDismissRequest = { editingBlock = null }, sheetState = sheet, containerColor = PickAndPenColours.backdropBottom) {
                BlockLengthSheet(
                    part = part,
                    bars = entry.barsOverride ?: part.bars,
                    onDone = { bars -> editingBlock = null; actions.setBlockBars(entry.key, bars) },
                )
            }
        }
    }

    if (addingBlock) {
        val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(onDismissRequest = { addingBlock = false }, sheetState = sheet, containerColor = PickAndPenColours.backdropBottom) {
            Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp).padding(bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Add to the order", style = MaterialTheme.typography.headlineSmall, color = PickAndPenColours.text)
                Text("It goes at the end. Drag it where you want it.", style = MaterialTheme.typography.bodyMedium, color = PickAndPenColours.subtleText)
                song.parts.forEach { part ->
                    OutlineButton("${part.type.label} · ${SongSummary.plural(part.bars, "bar")}", { addingBlock = false; actions.addBlock(part.id) }, Modifier.fillMaxWidth())
                }
            }
        }
    }
}

/** "The song · 40 bars · about 2:15". */
internal fun timelineTitle(song: SongDraft): String {
    val bars = song.barsPerSection().sum()
    val seconds = bars * 4 * 60 / song.tempo.coerceAtLeast(1)
    return "The song · ${SongSummary.plural(bars, "bar")} · about ${seconds / 60}:${(seconds % 60).toString().padStart(2, '0')}"
}

/**
 * The song from start to end, each block as wide as it is long. [playing] lights one block, and
 * [playhead] (0 to 1 through that block) draws a line where the music is now.
 */
@Composable
internal fun SongTimeline(song: SongDraft, playing: Int?, playhead: Float? = null, onTap: ((Int) -> Unit)? = null) {
    val lengths = song.barsPerSection()
    // Short parts still get room for their name.
    val least = (lengths.sum() / 6f).coerceAtLeast(1f)
    Row(Modifier.fillMaxWidth().height(52.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        song.order.forEachIndexed { i, entry ->
            val part = song.part(entry.partId) ?: return@forEachIndexed
            val lit = i == playing
            Box(Modifier.weight(maxOf(lengths[i].toFloat(), least)).fillMaxHeight()) {
            Column(
                Modifier.fillMaxWidth().fillMaxHeight().clip(RoundedCornerShape(10.dp))
                    .background(if (lit) PickAndPenColours.accent else partColour(part.type).copy(alpha = 0.55f))
                    .let { if (onTap != null) it.clickable(role = Role.Button) { onTap(i) } else it }
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                val colour = if (lit) PickAndPenColours.onAccent else PickAndPenColours.text
                Text(part.type.label, style = MaterialTheme.typography.labelSmall, color = colour, maxLines = 1)
                Text("${lengths[i]}", style = MaterialTheme.typography.labelSmall, color = colour.copy(alpha = 0.75f), maxLines = 1)
            }
            if (lit && playhead != null) {
                Box(Modifier.fillMaxWidth(playhead.coerceIn(0.02f, 1f)).fillMaxHeight(), contentAlignment = Alignment.CenterEnd) {
                    Box(Modifier.width(2.dp).fillMaxHeight().background(PickAndPenColours.onAccent))
                }
            }
            }
        }
    }
}

/** Each part type keeps one colour everywhere it shows. */
internal fun partColour(type: SectionType): Color = when (type) {
    SectionType.VERSE -> PickAndPenColours.inKey
    SectionType.CHORUS -> PickAndPenColours.third
    SectionType.INTRO -> PickAndPenColours.fifth
    SectionType.SOLO -> PickAndPenColours.flatSeventh
    SectionType.OUTRO -> PickAndPenColours.root
}

@Composable
private fun SmallAction(text: String, onClick: () -> Unit) {
    Text(
        text,
        Modifier.clip(CircleShape).border(1.dp, PickAndPenColours.glassBorder, CircleShape).clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        style = MaterialTheme.typography.labelLarge, color = PickAndPenColours.text,
    )
}

private val RowShape = RoundedCornerShape(18.dp)

@Composable
private fun PartRow(part: Part, key: Key, isLoop: Boolean, onBars: (Int) -> Unit, onRemove: () -> Unit, onHear: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RowShape).background(PickAndPenColours.glass).border(1.dp, PickAndPenColours.glassBorder, RowShape)
            .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(10.dp).clip(CircleShape).background(partColour(part.type)))
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).clickable(role = Role.Button, onClick = onHear), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(part.type.label, style = MaterialTheme.typography.titleMedium, color = PickAndPenColours.text)
            val chords = part.progression.chordsIn(key).joinToString(" ") { it.shortSymbol }
            Text(if (isLoop) "$chords · your loop" else chords, style = MaterialTheme.typography.bodySmall, color = PickAndPenColours.subtleText, maxLines = 1)
            Text("${SongSummary.plural(part.bars, "bar")} · ${PartSuggestions.lengthText(part.bars, part.roundLength)}", style = MaterialTheme.typography.bodySmall, color = PickAndPenColours.link)
        }
        StepperButton("−", enabled = part.rounds > 1) { onBars(part.bars - part.roundLength) }
        StepperButton("+", enabled = part.bars + part.roundLength <= maxBars(part.roundLength)) { onBars(part.bars + part.roundLength) }
        if (isLoop) Spacer(Modifier.width(36.dp)) else {
            Box(Modifier.size(36.dp).clip(CircleShape).clickable(role = Role.Button, onClick = onRemove).semantics { contentDescription = "Remove ${part.type.label}" }, contentAlignment = Alignment.Center) {
                Text("✕", color = PickAndPenColours.subtleText)
            }
        }
    }
}

/** No part longer than 8 rounds, or 32 bars for short ones. */
private fun maxBars(roundLength: Int) = maxOf(roundLength * 8, 32)

@Composable
private fun StepperButton(text: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.size(36.dp).clip(CircleShape).border(1.dp, PickAndPenColours.glassBorder, CircleShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick).alpha(if (enabled) 1f else 0.35f),
        contentAlignment = Alignment.Center,
    ) { Text(text, style = MaterialTheme.typography.titleMedium, color = PickAndPenColours.text) }
}

/** − 8 bars + with "4 chords, round twice" under it. Lengths move a whole round at a time. */
@Composable
private fun LengthStepper(bars: Int, roundLength: Int, onChange: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        CircleButton(onClick = { if (bars > roundLength) onChange(bars - roundLength) }, size = 44.dp) {
            Text("−", style = MaterialTheme.typography.titleLarge, color = PickAndPenColours.text)
        }
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(SongSummary.plural(bars, "bar"), style = MaterialTheme.typography.headlineSmall, color = PickAndPenColours.text)
            Text(PartSuggestions.lengthText(bars, roundLength), style = MaterialTheme.typography.bodySmall, color = PickAndPenColours.subtleText)
        }
        CircleButton(onClick = { if (bars + roundLength <= maxBars(roundLength)) onChange(bars + roundLength) }, size = 44.dp) {
            Text("+", style = MaterialTheme.typography.titleLarge, color = PickAndPenColours.text)
        }
    }
}

/** Pick a part type, chords for it (each with why), and how long it lasts. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AddPartSheet(
    song: SongDraft,
    key: Key,
    sound: Sound,
    onAdd: (SectionType, Progression, Int) -> Unit,
    onWhatIsABar: () -> Unit,
) {
    val verse = song.progression ?: return
    val feel = song.feel ?: return
    val taken = song.parts.map { it.type }.toSet()
    val types = PartSuggestions.ADDABLE
    var type by remember { mutableStateOf(types.firstOrNull { it !in taken } ?: types.first()) }
    val ideas = remember(type, verse) { PartSuggestions.forPart(type, verse, feel, key.mode == Mode.MINOR) }
    var picked by remember(type) { mutableStateOf(ideas.first()) }
    var bars by remember(picked) { mutableStateOf(picked.bars.size * if (picked.bars.size <= 2) 4 else 2) }

    Column(
        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(horizontal = 20.dp).padding(bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Add a part", style = MaterialTheme.typography.headlineSmall, color = PickAndPenColours.text)
        Text("What should come next? Each part gets its own chords and its own length.", style = MaterialTheme.typography.bodyMedium, color = PickAndPenColours.subtleText)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            types.forEach { t -> ScaleChip(t.label, t == type) { sound.stop(); type = t } }
        }
        SectionLabel("Chords for your ${type.label.lowercase()}")
        ideas.forEach { idea ->
            SuggestionCard(
                chords = idea.chordsIn(key).joinToString("  ") { it.shortSymbol },
                why = idea.why,
                selected = idea == picked,
                onClick = {
                    picked = idea
                    sound.loop(idea.chordsIn(key), song.tempo, song.rhythm)
                },
            )
        }
        SuggestionCard(chords = "Build my own", why = "Pick chords from your key, one bar at a time.", selected = false, onClick = null, badge = "Soon")
        SectionLabel("How long")
        LengthStepper(bars, picked.bars.size) { bars = it }
        Text(
            "The chords repeat to fill it. Lengths go up a whole round at a time, so the part always ends where it started.",
            style = MaterialTheme.typography.bodySmall, color = PickAndPenColours.subtleText,
        )
        Text(
            "What is a bar?",
            Modifier.clip(CircleShape).clickable(role = Role.Button, onClick = onWhatIsABar).padding(vertical = 4.dp),
            style = MaterialTheme.typography.bodyMedium.copy(textDecoration = TextDecoration.Underline), color = PickAndPenColours.link,
        )
        PrimaryButton("Add ${type.label.lowercase()}", { onAdd(type, picked, bars) }, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun SuggestionCard(chords: String, why: String, selected: Boolean, onClick: (() -> Unit)?, badge: String? = null) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        Modifier.fillMaxWidth().clip(shape)
            .background(if (selected) PickAndPenColours.glassBorder else PickAndPenColours.glass)
            .border(if (selected) 2.dp else 1.dp, if (selected) PickAndPenColours.accent else PickAndPenColours.glassBorder, shape)
            .clickable(enabled = onClick != null, role = Role.Button) { onClick?.invoke() }
            .alpha(if (onClick == null) 0.55f else 1f)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(chords, style = MaterialTheme.typography.titleMedium, color = PickAndPenColours.text, modifier = Modifier.weight(1f))
            if (badge != null) Text(badge, style = MaterialTheme.typography.labelMedium, color = PickAndPenColours.subtleText)
        }
        Text(why, style = MaterialTheme.typography.bodySmall, color = PickAndPenColours.subtleText)
    }
}

/** Give one block of the order its own length, like a longer last chorus. */
@Composable
private fun BlockLengthSheet(part: Part, bars: Int, onDone: (Int?) -> Unit) {
    var length by remember { mutableStateOf(bars) }
    Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp).padding(bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("Just this ${part.type.label.lowercase()}", style = MaterialTheme.typography.headlineSmall, color = PickAndPenColours.text)
        Text(
            "Make this one block longer or shorter. The ${part.type.label.lowercase()} everywhere else stays ${SongSummary.plural(part.bars, "bar")}.",
            style = MaterialTheme.typography.bodyMedium, color = PickAndPenColours.subtleText,
        )
        LengthStepper(length, part.roundLength) { length = it }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlineButton("Same as the part", { onDone(null) }, Modifier.weight(1f))
            PrimaryButton("Done", { onDone(length) }, modifier = Modifier.weight(1f))
        }
    }
}

private val OrderRowHeight = 56.dp
private val OrderRowGap = 8.dp

/** The song order: drag a block by its handle to move it, × to take it out, tap it to change its length. */
@Composable
private fun DraggableOrder(song: SongDraft, onRemove: (Int) -> Unit, onMove: (Int, Int) -> Unit, onTap: (OrderEntry) -> Unit) {
    val rowPx = with(LocalDensity.current) { (OrderRowHeight + OrderRowGap).toPx() }
    var dragging by remember { mutableStateOf<Int?>(null) }
    var dragOffset by remember { mutableFloatStateOf(0f) }
    val order by rememberUpdatedState(song.order)

    Column(verticalArrangement = Arrangement.spacedBy(OrderRowGap)) {
        song.order.forEachIndexed { index, entry ->
            val part = song.part(entry.partId) ?: return@forEachIndexed
            // key(): Compose follows each block by its key, not its position, as they move.
            key(entry.key) {
                val lifted = dragging == index
                Row(
                    Modifier.fillMaxWidth().height(OrderRowHeight)
                        .zIndex(if (lifted) 1f else 0f)
                        .graphicsLayer { translationY = if (lifted) dragOffset else 0f }
                        .clip(RowShape)
                        .background(if (lifted) PickAndPenColours.glassBorder else PickAndPenColours.glass)
                        .border(1.dp, if (lifted) PickAndPenColours.accent else PickAndPenColours.glassBorder, RowShape)
                        .padding(end = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier.fillMaxHeight().width(40.dp).semantics { contentDescription = "Drag to move" }
                            .pointerInput(entry.key) {
                                detectDragGestures(
                                    onDragStart = { dragging = order.indexOfFirst { it.key == entry.key }; dragOffset = 0f },
                                    onDrag = { change, amount -> change.consume(); dragOffset += amount.y },
                                    onDragEnd = {
                                        val from = dragging
                                        if (from != null) onMove(from, (from + (dragOffset / rowPx).roundToInt()).coerceIn(0, order.lastIndex))
                                        dragging = null; dragOffset = 0f
                                    },
                                    onDragCancel = { dragging = null; dragOffset = 0f },
                                )
                            },
                        contentAlignment = Alignment.Center,
                    ) { DragDots(PickAndPenColours.subtleText) }
                    Box(Modifier.size(10.dp).clip(CircleShape).background(partColour(part.type)))
                    Spacer(Modifier.width(10.dp))
                    Row(
                        Modifier.weight(1f).fillMaxHeight().clickable(role = Role.Button) { onTap(entry) },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(part.type.label, style = MaterialTheme.typography.titleMedium, color = PickAndPenColours.text, modifier = Modifier.weight(1f))
                        val bars = song.barsOf(entry)
                        Text(if (entry.barsOverride != null) "$bars (${if (bars > part.bars) "longer" else "shorter"})" else "$bars",
                            style = MaterialTheme.typography.bodyMedium, color = if (entry.barsOverride != null) PickAndPenColours.link else PickAndPenColours.subtleText)
                        Spacer(Modifier.width(8.dp))
                    }
                    Box(
                        Modifier.size(36.dp).clip(CircleShape).clickable(role = Role.Button) { onRemove(entry.key) }
                            .semantics { contentDescription = "Remove this ${part.type.label}" },
                        contentAlignment = Alignment.Center,
                    ) { Text("✕", color = PickAndPenColours.subtleText) }
                }
            }
        }
    }
}

/** Six dots: the usual "you can drag this" sign. */
@Composable
private fun DragDots(colour: Color) = Canvas(Modifier.size(width = 14.dp, height = 22.dp)) {
    for (x in 0..1) for (y in 0..2) {
        drawCircle(colour, radius = size.width * 0.12f, center = Offset(size.width * (0.3f + x * 0.4f), size.height * (0.2f + y * 0.3f)))
    }
}
