package com.hadihariri.pickandpen.ui.learn

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.hadihariri.pickandpen.learn.CountAcross
import com.hadihariri.pickandpen.learn.Distance
import com.hadihariri.pickandpen.ui.components.SectionLabel
import com.hadihariri.pickandpen.learn.IntervalSongs
import androidx.compose.foundation.layout.fillMaxWidth
import com.hadihariri.pickandpen.learn.GToB
import com.hadihariri.pickandpen.learn.FirstInterval
import com.hadihariri.pickandpen.learn.Tuning
import com.hadihariri.pickandpen.ui.PickAndPenColours
import com.hadihariri.pickandpen.ui.components.OutlineButton
import kotlin.math.abs

/*
 * The Intervals lesson, one composable per page. Nothing here is marked right or wrong:
 * every page is something to tap, hear and look at.
 */

val intervalsTitles = listOf(
    "One fret is one step",
    "An interval is a distance",
    "The distances that matter",
    "Intervals go both ways",
    "How the strings connect",
    "Counting onto the next string",
    "The one exception: G to B",
    "Stack them, and you have a chord",
)

@Composable
fun IntervalsPage(page: Int, player: LessonPlayer, leftHanded: Boolean) {
    when (page) {
        0 -> OneFretOneStep(player, leftHanded)
        1 -> IntervalIsADistance(player, leftHanded)
        2 -> DistancesThatMatter(player, leftHanded)
        3 -> BothWays(player, leftHanded)
        4 -> HowStringsConnect(player, leftHanded)
        5 -> CountOntoNextString(player, leftHanded)
        6 -> GToBException(player, leftHanded)
        else -> StackThem(player, leftHanded)
    }
}

private const val LOW_E = 0

@Composable
private fun OneFretOneStep(player: LessonPlayer, leftHanded: Boolean) {
    var tapped by remember { mutableStateOf<Int?>(null) }
    Body("Play the low E string open, then walk toward the body one fret at a time.")
    Panel {
        val dots = (0..12).map { f ->
            val name = Distance.noteName(Tuning.midi(LOW_E, f))
            if (f == 0 || f == 12 || f == tapped) labelledDot(LOW_E, f, "R", name) else noteDot(LOW_E, f, name)
        }
        NeckView(listOf(LOW_E), 12, dots, leftHanded, arcs = listOf(NeckArc(LOW_E, 0, 12, "12 frets")), onTap = { _, f ->
            tapped = f
            player.note(Tuning.midi(LOW_E, f))
        })
        Small(tapped?.let { "Fret $it: ${Distance.noteName(Tuning.midi(LOW_E, it))}. Tap any fret to hear it." } ?: "Tap any fret to hear it.")
    }
    Body(buildAnnotatedString {
        append("Every fret raises the note by the smallest step there is. Twelve steps later you're back on E, just higher. That's an ")
        withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append("octave") }
        append(".")
    })
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        PlayButton("Walk up the string", { player.sequence((0..12).map { Tuning.midi(LOW_E, it) }, 260) }, Modifier.weight(1f), highlighted = true)
        PlayButton("Open, then 12th", { player.sequence(listOf(Tuning.midi(LOW_E, 0), Tuning.midi(LOW_E, 12)), 700) }, Modifier.weight(1f))
    }
    Small("Sharps (#) and flats (b) are the in-between steps. There's no in-between from B to C or from E to F, so those are only one fret apart.")
}

@Composable
private fun IntervalIsADistance(player: LessonPlayer, leftHanded: Boolean) {
    var root by remember { mutableIntStateOf(5) }
    var other by remember { mutableIntStateOf(9) }
    var placing by remember { mutableStateOf("Other note") }
    Body("Put a root anywhere, then another note, and see how far apart they are.")
    Chips(listOf("Root", "Other note"), placing, { "Tap to place: $it" }) { placing = it }
    val distance = other - root
    val low = minOf(root, other); val high = maxOf(root, other)
    Panel {
        NeckView(
            listOf(LOW_E), 12,
            listOf(labelledDot(LOW_E, root, "R", Distance.noteName(Tuning.midi(LOW_E, root))), labelledDot(LOW_E, other, Distance.label(abs(distance)).let { if (distance == 0) "R" else it }, Distance.noteName(Tuning.midi(LOW_E, other)))),
            leftHanded,
            arcs = if (distance != 0) listOf(NeckArc(LOW_E, low, high, "${abs(distance)} frets")) else emptyList(),
            onTap = { _, f ->
                if (placing == "Root") root = f else other = f
                player.note(Tuning.midi(LOW_E, f))
            },
        )
    }
    Panel {
        Text(IntervalSongs.heading(distance), style = MaterialTheme.typography.displaySmall, color = PickAndPenColours.text)
        if (distance != 0) Small(IntervalSongs.detail(abs(distance)))
        val from = Distance.noteName(Tuning.midi(LOW_E, root)); val to = Distance.noteName(Tuning.midi(LOW_E, other))
        Body(if (distance == 0) "Both notes are the same." else "From $from ${if (distance < 0) "down" else "up"} to $to.")
        IntervalSongs.soundsLike(abs(distance), down = distance < 0)?.let { Body(it) }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            // The root first, so a note below it is heard as a jump down.
            PlayButton("One, then the other", { player.sequence(listOf(Tuning.midi(LOW_E, root), Tuning.midi(LOW_E, other)), 600) }, Modifier.weight(1f), highlighted = true)
            PlayButton("Together", { player.together(listOf(Tuning.midi(LOW_E, low), Tuning.midi(LOW_E, high))) }, Modifier.weight(1f))
        }
    }
    Body("Now move the root and keep the same gap. Different notes, the same sound. An interval is the distance, wherever you play it.")
    Small(IntervalSongs.LABELS)
}

@Composable
private fun DistancesThatMatter(player: LessonPlayer, leftHanded: Boolean) {
    var interval by remember { mutableStateOf(FirstInterval.THIRD) }
    val root = 3 // G on the low E
    val target = root + interval.frets
    Body("A handful of distances do most of the work in music. Pick one and hear it over the same root, a G.")
    Chips(FirstInterval.entries, interval, { it.title }) {
        interval = it
        player.thenTogether(Tuning.midi(LOW_E, root), Tuning.midi(LOW_E, root + it.frets))
    }
    Panel {
        val ghost = when (interval) {
            FirstInterval.THIRD -> listOf(NeckDot(LOW_E, root + 3, "", PickAndPenColours.flatThird, ghost = true))
            FirstInterval.FLAT_THIRD -> listOf(NeckDot(LOW_E, root + 4, "", PickAndPenColours.third, ghost = true))
            else -> emptyList()
        }
        NeckView(
            listOf(LOW_E), 15,
            ghost + listOf(labelledDot(LOW_E, root, "R"), labelledDot(LOW_E, target, interval.label)),
            leftHanded,
            arcs = listOf(NeckArc(LOW_E, root, target, "${interval.frets} frets")),
        )
    }
    Panel {
        Heading(interval.title)
        Small(interval.aboveRoot)
        Body(interval.sound)
        if (interval == FirstInterval.THIRD || interval == FirstInterval.FLAT_THIRD) {
            Small("The dashed ring is where the ${if (interval == FirstInterval.THIRD) "b3" else "3"} would be, one fret away. Flip between them and listen.")
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PlayButton("Root, then the ${interval.label}", { player.sequence(listOf(Tuning.midi(LOW_E, root), Tuning.midi(LOW_E, target)), 600) }, Modifier.weight(1f), highlighted = true)
            PlayButton("Together", { player.together(listOf(Tuning.midi(LOW_E, root), Tuning.midi(LOW_E, target))) }, Modifier.weight(1f))
        }
    }
    Small("Your words for the sound are as good as ours. There's no right answer here, only what you hear.")
}

/** The same distance up and down from the same note, E: one name, two sounds, two songs. */
@Composable
private fun BothWays(player: LessonPlayer, leftHanded: Boolean) {
    var frets by remember { mutableIntStateOf(3) }
    val e = Tuning.midi(LOW_E, 0)
    Body(IntervalSongs.BOTH_WAYS)
    Chips(IntervalSongs.distances, frets, { IntervalSongs.title(it) }) {
        frets = it
        player.sequence(listOf(e, e + it), 600)
    }
    val label = Distance.label(frets)
    Panel {
        SectionLabel(IntervalSongs.UP_FROM_E)
        NeckView(
            listOf(LOW_E), 12,
            listOf(labelledDot(LOW_E, 0, "R", "E"), labelledDot(LOW_E, frets, label, Distance.noteName(e + frets))),
            leftHanded,
            arcs = listOf(NeckArc(LOW_E, 0, frets, "$frets frets")),
        )
        IntervalSongs.soundsLike(frets, down = false)?.let { Body(it) }
        PlayButton("E, then up ${Distance.name(frets)}", { player.sequence(listOf(e, e + frets), 600) }, Modifier.fillMaxWidth(), highlighted = true)
    }
    Panel {
        SectionLabel(IntervalSongs.DOWN_FROM_E)
        NeckView(
            listOf(LOW_E), 12,
            listOf(labelledDot(LOW_E, 12, "R", "E"), labelledDot(LOW_E, 12 - frets, label, Distance.noteName(e + 12 - frets))),
            leftHanded,
            arcs = listOf(NeckArc(LOW_E, 12 - frets, 12, "$frets frets")),
        )
        IntervalSongs.soundsLike(frets, down = true)?.let { Body(it) }
        PlayButton("E, then down ${Distance.name(frets)}", { player.sequence(listOf(e + 12, e + 12 - frets), 600) }, Modifier.fillMaxWidth())
    }
}

@Composable
private fun HowStringsConnect(player: LessonPlayer, leftHanded: Boolean) {
    // The spot you tapped and the same note on the other string.
    var tapped by remember { mutableStateOf(LOW_E to 5) }
    val (string, fret) = tapped
    val partner: Pair<Int, Int>? = if (string == LOW_E) (fret - 5).takeIf { it >= 0 }?.let { 1 to it } else LOW_E to fret + 5
    Body("If you've ever tuned by the 5th fret, you already know this. Play the 5th fret of the low E, then the open A string.")
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        PlayButton("5th fret, low E", { player.note(Tuning.midi(LOW_E, 5)) }, Modifier.weight(1f))
        PlayButton("Open A", { player.note(Tuning.midi(1, 0)) }, Modifier.weight(1f), highlighted = true)
    }
    Panel {
        val name = Distance.noteName(Tuning.midi(string, fret))
        val dots = listOfNotNull(
            labelledDot(string, fret, "R", name),
            partner?.let { (s, f) -> labelledDot(s, f, "R", name) },
        )
        NeckView(listOf(0, 1), 12, dots, leftHanded,
            links = partner?.let { (s, f) -> listOf(NeckLink(string, fret, s, f)) }.orEmpty(),
            onTap = { s, f -> tapped = s to f; player.note(Tuning.midi(s, f)) })
        Small(
            if (partner == null) "That's ${name}, below the 5th fret. The A string can't reach it: it starts at A."
            else "Tap any fret on either string to find its twin. ${name} on the ${Tuning.NAMES[string]} string, fret $fret = ${name} on the ${Tuning.NAMES[partner.first]} string, fret ${partner.second}."
        )
    }
    Body("The same note. So the A string is the E string carrying on, starting where its 5th fret is. Any fret on A is the same note as 5 frets further toward the body on E.")
    Small("Every pair of neighbouring strings works like this, with one exception, G to B. You'll meet it in two pages.")
}

@Composable
private fun CountOntoNextString(player: LessonPlayer, leftHanded: Boolean) {
    var interval by remember { mutableStateOf(FirstInterval.FIFTH) }
    var stage by remember { mutableStateOf(CountAcross.Stage.COUNT_ALONG) }
    val root = CountAcross.ROOT_FRET
    val (string, fret) = CountAcross.landing(interval)
    Body("You've just seen that the A string starts where the E string's 5th fret is. So stepping up one string covers 5 frets for free.")
    Body("Pick an interval, then follow the count. The root is A, on the low E string's 5th fret.")
    Chips(FirstInterval.entries, interval, { if (it == FirstInterval.OCTAVE) "Octave" else it.label }) {
        interval = it; stage = CountAcross.Stage.COUNT_ALONG
    }
    Chips(CountAcross.Stage.entries, stage, { "${it.ordinal + 1}. ${it.title}" }) {
        stage = it
        if (it == CountAcross.Stage.WHATS_LEFT) player.sequence(listOf(Tuning.midi(LOW_E, root), Tuning.midi(string, fret)), 600)
    }
    Panel {
        val along = root + interval.frets
        val dots = buildList {
            add(labelledDot(LOW_E, root, "R"))
            if (stage != CountAcross.Stage.WHATS_LEFT) add(labelledDot(LOW_E, along, interval.label))
            if (stage == CountAcross.Stage.CROSS) add(NeckDot(string, root, "", PickAndPenColours.faint, PickAndPenColours.text, ghost = true))
            if (stage == CountAcross.Stage.WHATS_LEFT) add(labelledDot(string, fret, interval.label))
        }
        NeckView(listOf(0, 1, 2), 17, dots, leftHanded,
            arcs = when (stage) {
                CountAcross.Stage.COUNT_ALONG -> listOf(NeckArc(LOW_E, root, along, "${interval.frets} frets"))
                CountAcross.Stage.CROSS -> CountAcross.crossPieces(interval).map { (from, to, label) -> NeckArc(LOW_E, from, to, label) }
                CountAcross.Stage.WHATS_LEFT -> emptyList()
            },
            links = when (stage) {
                CountAcross.Stage.COUNT_ALONG -> emptyList()
                CountAcross.Stage.CROSS -> listOf(NeckLink(LOW_E, root, string, root))
                CountAcross.Stage.WHATS_LEFT -> listOf(NeckLink(LOW_E, root, string, fret))
            },
            onTap = { s, f -> player.note(Tuning.midi(s, f)) })
        Body(
            when (stage) {
                CountAcross.Stage.COUNT_ALONG -> CountAcross.countAlong(interval)
                CountAcross.Stage.CROSS -> CountAcross.cross(interval)
                CountAcross.Stage.WHATS_LEFT -> CountAcross.whatsLeft(interval)
            }
        )
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        PlayButton("Root, then the ${if (interval == FirstInterval.OCTAVE) "octave" else interval.label}", {
            player.sequence(listOf(Tuning.midi(LOW_E, root), Tuning.midi(string, fret)), 600)
        }, Modifier.weight(1f), highlighted = true)
        if (stage != CountAcross.Stage.WHATS_LEFT) {
            OutlineButton("Next step", { stage = CountAcross.Stage.entries[stage.ordinal + 1].also {
                if (it == CountAcross.Stage.WHATS_LEFT) player.sequence(listOf(Tuning.midi(LOW_E, root), Tuning.midi(string, fret)), 600)
            } }, Modifier.weight(1f))
        }
    }
    Small("In short, from any root on the low E or A string:")
    Panel {
        KeyLine("5", "Next string, 2 frets toward the body")
        KeyLine("3", "Next string, 1 fret back toward the nut")
        KeyLine("b3", "Next string, 2 frets back toward the nut")
        KeyLine("b7", "Two strings over, same fret")
        KeyLine("8", "Two strings over, 2 frets toward the body", shown = "8")
    }
}

@Composable
private fun GToBException(player: LessonPlayer, leftHanded: Boolean) {
    val g = 3
    val b = 4
    Body("Every pair of neighbouring strings is 5 frets apart, except G to B. B starts at the G string's 4th fret.")
    Panel {
        NeckView(listOf(g, b), 8, listOf(labelledDot(g, 4, "R", "B"), labelledDot(b, 0, "R", "B")), leftHanded,
            links = listOf(NeckLink(g, 4, b, 0)),
            onTap = { s, f -> player.note(Tuning.midi(s, f)) })
        Small("Tap the G string's 4th fret, then the open B. The same note.")
    }
    Body("So a move that crosses from G to B takes off 4, not 5. The note lands one fret further toward the body than the rule of thumb says.")
    var picked by remember { mutableStateOf(GToB.examples.first()) }
    Small("The same interval, a 5 above A, on either side of the exception:")
    Chips(GToB.examples, picked, { it.name }) {
        picked = it
        player.sequence(listOf(Tuning.midi(it.rootString, it.rootFret), Tuning.midi(it.fiveString, it.fiveFret)), 600)
    }
    Panel {
        NeckView(listOf(2, 3, 4), 12,
            listOf(labelledDot(picked.rootString, picked.rootFret, "R"), labelledDot(picked.fiveString, picked.fiveFret, "5")), leftHanded,
            links = listOf(NeckLink(picked.rootString, picked.rootFret, picked.fiveString, picked.fiveFret)),
            onTap = { s, f -> player.note(Tuning.midi(s, f)) })
        Body(picked.text)
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        PlayButton("Play both", {
            player.sequence(GToB.examples.flatMap { listOf(Tuning.midi(it.rootString, it.rootFret), Tuning.midi(it.fiveString, it.fiveFret)) }, 600)
        }, Modifier.weight(1f), highlighted = true)
    }
    Small("Both sound like a 5. B to the high E is a normal 5 frets again: only the G to B gap is different, and any move that passes over it picks up the extra fret.")
}

/** Building A major from the root, one interval move at a time: (string, fret, label, how you got there). */
private val barreSteps = listOf(
    Triple(0 to 5, "R", "Start on the root: A, low E string, 5th fret."),
    Triple(1 to 7, "5", "The 5: next string, 2 frets toward the body."),
    Triple(2 to 7, "R", "The octave: two strings over from the root, 2 frets toward the body."),
    Triple(3 to 6, "3", "The 3: next string from that A, 1 fret back toward the nut."),
    Triple(4 to 5, "5", "Another 5, on the B string. The G to B quirk shifts it one fret toward the body."),
    Triple(5 to 5, "R", "And the root again on top. One finger across the 5th fret covers three of these."),
)

@Composable
private fun StackThem(player: LessonPlayer, leftHanded: Boolean) {
    var shown by remember { mutableIntStateOf(1) }
    val steps = barreSteps.take(shown)
    val midi = steps.map { (pos, _, _) -> Tuning.midi(pos.first, pos.second) }
    Body("Start on a root. Add its 5 and its 3 using the moves you've just learned, and keep going up the strings.")
    Panel {
        NeckView((0..5).toList(), 9, steps.map { (pos, label, _) -> labelledDot(pos.first, pos.second, label) }, leftHanded,
            onTap = { s, f -> player.note(Tuning.midi(s, f)) })
    }
    Panel {
        steps.forEach { (_, label, text) -> KeyLine(label, text) }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (shown < barreSteps.size) {
            PlayButton("Add the next note", {
                shown++
                val (pos, _, _) = barreSteps[shown - 1]
                player.note(Tuning.midi(pos.first, pos.second))
            }, Modifier.weight(1f), highlighted = true)
        } else {
            PlayButton("Start again", { shown = 1 }, Modifier.weight(1f))
        }
        PlayButton("Hear it", { player.together(midi) }, Modifier.weight(1f), highlighted = shown == barreSteps.size)
    }
    if (shown == barreSteps.size) {
        Body("That's the A major barre chord everyone learns as a shape. Now you know why each finger is where it is.")
    }
}
