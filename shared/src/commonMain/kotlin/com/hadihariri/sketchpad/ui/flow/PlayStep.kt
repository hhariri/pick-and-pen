package com.hadihariri.sketchpad.ui.flow

import androidx.compose.foundation.layout.fillMaxWidth
import com.hadihariri.sketchpad.flow.ChordChange
import com.hadihariri.sketchpad.flow.Ring
import com.hadihariri.sketchpad.audio.LoopInfo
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
import com.hadihariri.sketchpad.audio.Sound
import com.hadihariri.sketchpad.settings.Handedness
import com.hadihariri.sketchpad.song.SongDraft
import com.hadihariri.sketchpad.theory.Chord
import com.hadihariri.sketchpad.theory.Fretboard
import com.hadihariri.sketchpad.theory.Key
import com.hadihariri.sketchpad.theory.ScaleChoice
import com.hadihariri.sketchpad.theory.notesFor
import com.hadihariri.sketchpad.ui.SketchpadColours
import com.hadihariri.sketchpad.ui.components.CircleButton
import com.hadihariri.sketchpad.ui.components.GlassPanel
import com.hadihariri.sketchpad.ui.components.SectionLabel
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
        Text(choice.description, style = MaterialTheme.typography.bodyMedium, color = SketchpadColours.subtleText)

        GlassPanel {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SectionLabel(scaleTitle(key, choice), Modifier.weight(1f))
                Text(
                    "${handedness.label} ›",
                    style = MaterialTheme.typography.labelMedium,
                    color = SketchpadColours.subtleText,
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
                onTap = sound::playNote,
            )
            Spacer(Modifier.height(10.dp))
            Legend(key, chords[bar], chords[(bar + 1) % chords.size], isPlaying)
        }

        GlassPanel {
            SectionLabel("How to start")
            Spacer(Modifier.height(8.dp))
            listOf(
                "Pick two or three notes next to each other and just play with the rhythm. Timing matters more than notes.",
                "Start a phrase anywhere, but try ending it on a gold root. It sounds like coming home.",
                ChordChange.TIP,
            ).forEach { tip ->
                Text("•  $tip", style = MaterialTheme.typography.bodyMedium, color = SketchpadColours.text,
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
                Text(chords[bar].symbol, style = MaterialTheme.typography.displaySmall, color = SketchpadColours.text)
                Text(
                    if (isPlaying) "${section?.type?.label ?: ""} · bar ${bar - start + 1} of ${lengths.getOrElse(sectionIndex) { 0 }} · next ${next.symbol}"
                    else "Press play to loop your whole song with your ${song.rhythm.name.lowercase()} rhythm.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SketchpadColours.subtleText,
                )
            }
            Spacer(Modifier.width(12.dp))
            CircleButton(onClick = onToggle, size = 56.dp) { if (isPlaying) StopIcon() else PlayIcon() }
        }
        // The notes of this chord and the next, so you get used to what each chord is made of.
        Spacer(Modifier.height(12.dp))
        Box(Modifier.fillMaxWidth().height(1.dp).background(SketchpadColours.glassBorder))
        Spacer(Modifier.height(12.dp))
        val now = chords[bar]
        val shared = ChordChange.shared(now, next)
        ChordNotes(ChordChange.nowLabel(now), ChordChange.names(now), shared, song.key?.tonic?.name)
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            ChordNotes(ChordChange.nextLabel(next), ChordChange.names(next), shared, song.key?.tonic?.name)
            ChordChange.sharedText(now, next)?.let {
                Spacer(Modifier.width(10.dp))
                Text(it, style = MaterialTheme.typography.labelMedium, color = SketchpadColours.subtleText)
            }
        }
    }
}

/** "Notes in G" then a dot per note: the key's root gold, a note shared with the other chord ringed teal. */
@Composable
private fun ChordNotes(label: String, names: List<String>, shared: Set<String>, tonic: String?) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = SketchpadColours.subtleText, modifier = Modifier.width(96.dp))
        names.forEach { name ->
            val root = name == tonic
            Box(
                Modifier.padding(end = 6.dp).size(30.dp).clip(CircleShape)
                    .background(if (root) SketchpadColours.tonic else NoteColour)
                    .then(if (name in shared) Modifier.border(2.5.dp, SketchpadColours.third, CircleShape) else Modifier),
                contentAlignment = Alignment.Center,
            ) {
                Text(name, style = MaterialTheme.typography.labelMedium,
                    color = if (root) SketchpadColours.onTonic else SketchpadColours.onInKey)
            }
        }
    }
}

@Composable
private fun ScaleChip(text: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .clip(CircleShape)
            .background(if (selected) SketchpadColours.accent else Color.Transparent)
            .border(1.dp, if (selected) SketchpadColours.accent else SketchpadColours.glassBorder, CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge,
            color = if (selected) SketchpadColours.onAccent else SketchpadColours.text)
    }
}

@Composable
private fun Legend(key: Key, chord: Chord, next: Chord, isPlaying: Boolean) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            LegendDot(SketchpadColours.tonic, ring = Ring.NONE)
            Text("Root (${key.tonic.name})", style = MaterialTheme.typography.labelMedium, color = SketchpadColours.subtleText)
            LegendDot(NoteColour, ring = Ring.NOW)
            Text(if (isPlaying) "In ${chord.symbol}, playing now" else "In ${chord.symbol}, the first chord",
                style = MaterialTheme.typography.labelMedium, color = SketchpadColours.subtleText)
        }
        if (isPlaying && ChordChange.sharedText(chord, next) != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                LegendDot(NoteColour, ring = Ring.BOTH)
                Text(ChordChange.BOTH_LEGEND, style = MaterialTheme.typography.labelMedium, color = SketchpadColours.subtleText)
            }
        }
    }
}

@Composable
private fun LegendDot(colour: Color, ring: Ring) = Canvas(Modifier.size(14.dp)) {
    drawCircle(colour, radius = size.minDimension / 2 - 2.dp.toPx())
    drawRing(ring, center, size.minDimension / 2 - 1.dp.toPx(), 1.5.dp.toPx())
}

/** The ring around a note: white for the chord playing now, teal for a note it shares with the next one. */
private fun DrawScope.drawRing(ring: Ring, centre: Offset, radius: Float, width: Float) {
    when (ring) {
        Ring.NONE -> {}
        Ring.NOW -> drawCircle(Color.White, radius, centre, style = Stroke(width))
        Ring.BOTH -> drawCircle(SketchpadColours.third, radius, centre, style = Stroke(width * 1.4f))
    }
}

/** True while the loop is in the last beat of a bar. */
@Composable
private fun rememberLastBeat(loop: LoopInfo?): Boolean {
    val last by produceState(initialValue = false, loop) {
        if (loop == null) { value = false; return@produceState }
        while (true) { withFrameMillis { value = loop.inLastBeat() } }
    }
    return last
}

/** "A minor pentatonic", "A blues", "A minor scale". */
private fun scaleTitle(key: Key, choice: ScaleChoice): String {
    val mode = key.mode.name.lowercase()
    return when (choice) {
        ScaleChoice.PENTATONIC -> "${key.tonic.name} $mode pentatonic"
        ScaleChoice.BLUES -> "${key.tonic.name} blues"
        ScaleChoice.FULL -> "${key.tonic.name} $mode scale"
    }
}

private val NoteColour = SketchpadColours.inKey

// Fretboard measurements. The open-string column is narrower than a fret.
private val OpenWidth = 34.dp
private val FretWidth = 50.dp
private val StringGap = 28.dp
private val TopPad = 16.dp
private val BottomPad = 34.dp
private val DotRadius = 12.dp

/**
 * The neck, drawn on a Canvas and scrolled sideways. Every position is worked out as if
 * right-handed, then flipped for left-handers with `x = width - x`. One flip, in one place.
 */
@Composable
private fun FretboardView(key: Key, choice: ScaleChoice, chord: Chord, next: Chord?, leftHanded: Boolean, onTap: (Int) -> Unit) {
    val frets = Fretboard.FRETS
    val width = OpenWidth + FretWidth * frets
    val height = TopPad + StringGap * (Fretboard.TUNING.size - 1) + BottomPad
    val spots = remember(key, choice) { Fretboard.spots(key.notesFor(choice), key.tonic) }
    val chordPitches = remember(chord) { chord.notes.map { it.pitchClass }.toSet() }
    val textMeasurer = rememberTextMeasurer()
    val scroll = rememberScrollState()
    val density = LocalDensity.current

    // Start scrolled so the root on the low E string (where most scale shapes begin) has a fret of room before it.
    LaunchedEffect(key.tonic, leftHanded, scroll.maxValue) {
        val fromNut = with(density) { (OpenWidth + FretWidth * (Fretboard.rootFretOnLowE(key.tonic) - 2).coerceAtLeast(0)).toPx() }.roundToInt()
        scroll.scrollTo(if (leftHanded) scroll.maxValue - fromNut else fromNut)
    }

    Box(Modifier.horizontalScroll(scroll)) {
        Canvas(
            Modifier
                .size(width, height)
                .pointerInput(leftHanded) {
                    detectTapGestures { tap ->
                        val x = if (leftHanded) size.width - tap.x else tap.x
                        val string = ((tap.y - TopPad.toPx()) / StringGap.toPx()).roundToInt()
                            .coerceIn(0, Fretboard.TUNING.lastIndex)
                        val fret = if (x < OpenWidth.toPx()) 0
                        else ((x - OpenWidth.toPx()) / FretWidth.toPx()).toInt() + 1
                        onTap(Fretboard.TUNING[string] + fret.coerceAtMost(frets))
                    }
                },
        ) {
            fun flip(x: Float) = if (leftHanded) size.width - x else x
            fun xForFret(fret: Int): Float =
                if (fret == 0) OpenWidth.toPx() / 2 else OpenWidth.toPx() + (fret - 0.5f) * FretWidth.toPx()
            fun yForString(string: Int) = TopPad.toPx() + string * StringGap.toPx()
            val bottomString = yForString(Fretboard.TUNING.lastIndex)

            // Inlay dots, between the middle strings.
            for (fret in Fretboard.INLAYS) {
                val x = flip(xForFret(fret))
                if (fret == 12) {
                    drawCircle(SketchpadColours.faint, 5.dp.toPx(), Offset(x, (yForString(1) + yForString(2)) / 2))
                    drawCircle(SketchpadColours.faint, 5.dp.toPx(), Offset(x, (yForString(3) + yForString(4)) / 2))
                } else {
                    drawCircle(SketchpadColours.faint, 5.dp.toPx(), Offset(x, (yForString(2) + yForString(3)) / 2))
                }
            }
            // Nut (thick) and frets.
            for (fret in 0..frets) {
                val x = flip(OpenWidth.toPx() + fret * FretWidth.toPx())
                drawLine(
                    if (fret == 0) SketchpadColours.text else SketchpadColours.glassBorder,
                    Offset(x, yForString(0)), Offset(x, bottomString),
                    strokeWidth = if (fret == 0) 4.dp.toPx() else 1.5.dp.toPx(),
                )
            }
            // Strings: thicker as they get lower.
            Fretboard.TUNING.indices.forEach { string ->
                val y = yForString(string)
                drawLine(SketchpadColours.subtleText, Offset(0f, y), Offset(size.width, y), strokeWidth = (0.8f + string * 0.35f).dp.toPx())
            }
            // Fret numbers along the bottom.
            val numberStyle = TextStyle(fontSize = 11.sp, color = SketchpadColours.subtleText)
            for (fret in 1..frets) {
                val label = textMeasurer.measure(fret.toString(), numberStyle)
                drawText(label, topLeft = Offset(flip(xForFret(fret)) - label.size.width / 2,
                    bottomString + 12.dp.toPx()))
            }
            // The notes.
            val noteStyle = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Bold)
            for (spot in spots) {
                val centre = Offset(flip(xForFret(spot.fret)), yForString(spot.string))
                val fill = if (spot.isRoot) SketchpadColours.tonic else NoteColour
                drawCircle(fill, DotRadius.toPx(), centre)
                drawRing(ChordChange.ring(spot.note.pitchClass, chord, next), centre, DotRadius.toPx() + 3.dp.toPx(), 2.dp.toPx())
                val label = textMeasurer.measure(spot.note.name,
                    noteStyle.copy(color = if (spot.isRoot) SketchpadColours.onTonic else SketchpadColours.onInKey))
                drawText(label, topLeft = centre - Offset(label.size.width / 2f, label.size.height / 2f))
            }
        }
    }
}
