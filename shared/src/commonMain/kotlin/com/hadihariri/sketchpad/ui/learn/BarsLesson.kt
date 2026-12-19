package com.hadihariri.sketchpad.ui.learn

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import kotlin.math.abs
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.hadihariri.sketchpad.learn.BarsAndBeats
import com.hadihariri.sketchpad.ui.SketchpadColours
import kotlinx.coroutines.delay
import kotlin.time.TimeMark
import kotlin.time.TimeSource

/*
 * The Bars and beats lesson: the pulse, bars, a chord per bar, how long a song is, and counting in
 * three. Everything is heard against a click you start and stop.
 */

val barsTitles = listOf(
    "A beat is the pulse",
    "Beats come in groups",
    "One chord per bar",
    "How long is a song?",
    "Not everything is in 4",
)

@Composable
fun BarsPage(page: Int, player: LessonPlayer) {
    when (page) {
        0 -> Pulse(player)
        1 -> Groups(player)
        2 -> ChordPerBar(player)
        3 -> HowLong()
        else -> Threes(player)
    }
}

/**
 * Counts beats while [running]: returns how many have gone by (null when stopped) and calls [onBeat]
 * on each one. Timed from the start, so the click doesn't drift. Leaving the page stops it.
 */
@Composable
private fun rememberTicks(running: Boolean, bpm: Int, onBeat: (Int) -> Unit): Int? {
    var tick by remember { mutableStateOf<Int?>(null) }
    val latest by rememberUpdatedState(onBeat)
    LaunchedEffect(running, bpm) {
        tick = null
        if (!running) return@LaunchedEffect
        val start = TimeSource.Monotonic.markNow()
        var n = 0
        while (true) {
            tick = n
            latest(n)
            n++
            delay(n * BarsAndBeats.beatMillis(bpm) - start.elapsedNow().inWholeMilliseconds)
        }
    }
    return tick
}

@Composable
private fun StartStop(running: Boolean, onToggle: () -> Unit) =
    PlayButton(if (running) BarsAndBeats.STOP else BarsAndBeats.START, onToggle, Modifier.fillMaxWidth(), highlighted = !running)

/** One box per beat, the current one lit; the 1 is gold so the start of the bar stands out. */
@Composable
private fun BeatBoxes(beats: Int, current: Int?) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        repeat(beats) { i ->
            val lit = current == i
            val bg = when {
                lit && i == 0 -> SketchpadColours.root
                lit -> SketchpadColours.accent
                else -> SketchpadColours.faint
            }
            val fg = if (lit) SketchpadColours.onAccent else SketchpadColours.subtleText
            Box(Modifier.weight(1f).height(56.dp).clip(RoundedCornerShape(12.dp)).background(bg), contentAlignment = Alignment.Center) {
                Text("${i + 1}", style = MaterialTheme.typography.headlineSmall, color = fg)
            }
        }
    }
}

@Composable
private fun Pulse(player: LessonPlayer) {
    var bpm by remember { mutableStateOf(60) }
    var running by remember { mutableStateOf(false) }
    var lastBeat by remember { mutableStateOf<TimeMark?>(null) }
    var hit by remember { mutableStateOf<Boolean?>(null) }
    var lastOffset by remember { mutableStateOf<Long?>(null) }
    val tick = rememberTicks(running, bpm) { lastBeat = TimeSource.Monotonic.markNow(); player.note(BarsAndBeats.CLICK) }
    LaunchedEffect(hit) { if (hit != null) { delay(250); hit = null } }
    // The one box flashes on each beat, then goes dark until the next.
    var flash by remember { mutableStateOf(false) }
    LaunchedEffect(tick) { if (tick != null) { flash = true; delay(150) }; flash = false }

    Body(BarsAndBeats.PULSE)
    Chips(BarsAndBeats.tempos, bpm, { "$it BPM" }) { bpm = it }
    Small(BarsAndBeats.tempoText(bpm))
    Panel {
        BeatBoxes(1, if (flash) 0 else null)
        StartStop(running) { running = !running }
        val shape = RoundedCornerShape(14.dp)
        val bg = when (hit) { true -> SketchpadColours.root; false -> SketchpadColours.flatSeventh; null -> SketchpadColours.glass }
        Box(
            Modifier.fillMaxWidth().heightIn(min = 64.dp).clip(shape).background(bg).border(1.dp, SketchpadColours.glassBorder, shape)
                .clickable(role = Role.Button) {
                    lastBeat?.let {
                        val since = it.elapsedNow().inWholeMilliseconds
                        hit = BarsAndBeats.onTheBeat(since, bpm)
                        lastOffset = BarsAndBeats.offset(since, bpm)
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            Text(BarsAndBeats.TAP_ALONG, style = MaterialTheme.typography.titleMedium,
                color = if (hit == true) SketchpadColours.onRoot else SketchpadColours.text)
        }
        lastOffset?.let { TimingMeter(it, bpm) }
        Small(BarsAndBeats.TAP_HINT)
    }
}

/** Where the last tap landed: a line from early to late with the beat in the middle. */
@Composable
private fun TimingMeter(offset: Long, bpm: Int) {
    val on = abs(offset) <= BarsAndBeats.ON_BEAT_MILLIS
    val colour = if (on) SketchpadColours.root else SketchpadColours.flatSeventh
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        BoxWithConstraints(Modifier.fillMaxWidth().height(24.dp)) {
            val dot = 18.dp
            Box(Modifier.fillMaxWidth().height(2.dp).align(Alignment.Center).background(SketchpadColours.faint))
            Box(Modifier.width(2.dp).height(24.dp).align(Alignment.Center).background(SketchpadColours.text))
            Box(Modifier.offset(x = (maxWidth - dot) * BarsAndBeats.meter(offset, bpm)).size(dot).align(Alignment.CenterStart).clip(CircleShape).background(colour))
        }
        Row(Modifier.fillMaxWidth()) {
            Small(BarsAndBeats.EARLY); Spacer(Modifier.weight(1f)); Small(BarsAndBeats.LATE)
        }
        Text(BarsAndBeats.tapText(offset), style = MaterialTheme.typography.bodyMedium, color = if (on) SketchpadColours.root else SketchpadColours.text)
    }
}

@Composable
private fun Groups(player: LessonPlayer) {
    var running by remember { mutableStateOf(false) }
    val tick = rememberTicks(running, 90) { player.note(if (it % 4 == 0) BarsAndBeats.CLICK_ONE else BarsAndBeats.CLICK) }
    Body(BarsAndBeats.GROUPS)
    Panel {
        BeatBoxes(4, tick?.rem(4))
        StartStop(running) { running = !running }
    }
    Small(BarsAndBeats.FOUR_FOUR)
}

/** The C Am F G loop against a counter, with the chord name above. Shared by pages 3 and 5. */
@Composable
private fun ChordLoop(player: LessonPlayer, beats: Int, perBar: Int) {
    var running by remember(beats, perBar) { mutableStateOf(false) }
    val chords = remember { BarsAndBeats.loopNotes() }
    val tick = rememberTicks(running, BarsAndBeats.LOOP_TEMPO) { n ->
        val bar = n / beats; val beat = n % beats
        if (beat % (beats / perBar) == 0) player.together(chords[BarsAndBeats.chordAt(bar, beat, beats, perBar)])
        player.note(if (beat == 0) BarsAndBeats.CLICK_ONE else BarsAndBeats.CLICK)
    }
    Panel {
        val name = tick?.let { BarsAndBeats.loop[BarsAndBeats.chordAt(it / beats, it % beats, beats, perBar)] }
        Text(name ?: BarsAndBeats.loop.joinToString("  "), style = MaterialTheme.typography.displaySmall, color = SketchpadColours.text)
        if (tick != null) Small("Bar ${tick / beats % (BarsAndBeats.loop.size / perBar) + 1} of ${BarsAndBeats.loop.size / perBar}")
        BeatBoxes(beats, tick?.rem(beats))
        StartStop(running) { running = !running }
    }
}

@Composable
private fun ChordPerBar(player: LessonPlayer) {
    var perBar by remember { mutableStateOf(1) }
    Body(BarsAndBeats.CHORD_PER_BAR)
    Chips(listOf(1, 2), perBar, { if (it == 1) "One chord per bar" else BarsAndBeats.TWO_PER_BAR }) { perBar = it }
    ChordLoop(player, 4, perBar)
    if (perBar == 2) Small(BarsAndBeats.TWO_PER_BAR_TEXT)
}

@Composable
private fun HowLong() {
    var bars by remember { mutableStateOf(8) }
    var speed by remember { mutableStateOf(BarsAndBeats.speeds[1]) }
    Body(BarsAndBeats.HOW_LONG)
    Chips(BarsAndBeats.barCounts, bars, { "$it bars" }) { bars = it }
    Chips(BarsAndBeats.speeds, speed, { "${it.first} (${it.second} BPM)" }) { speed = it }
    Panel {
        // One block per bar, in rows of four, so 8 and 16 look like what they are: 4s stacked up.
        (0 until bars).chunked(4).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                row.forEach { Box(Modifier.weight(1f).height(20.dp).clip(RoundedCornerShape(6.dp)).background(SketchpadColours.accent.copy(alpha = 0.35f))) }
            }
        }
        Body(BarsAndBeats.lengthText(bars, speed.second))
    }
}

@Composable
private fun Threes(player: LessonPlayer) {
    var beats by remember { mutableStateOf(3) }
    Body(BarsAndBeats.THREES)
    Chips(BarsAndBeats.meters, beats, BarsAndBeats::meterName) { beats = it }
    ChordLoop(player, beats, 1)
}
