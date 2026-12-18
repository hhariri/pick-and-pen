package com.hadihariri.sketchpad.ui.learn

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
import com.hadihariri.sketchpad.learn.Distance
import com.hadihariri.sketchpad.learn.FirstInterval
import com.hadihariri.sketchpad.learn.Tuning
import com.hadihariri.sketchpad.ui.SketchpadColours
import kotlin.math.abs

/*
 * The Intervals lesson, one composable per page. Nothing here is marked right or wrong:
 * every page is something to tap, hear and look at.
 */

val intervalsTitles = listOf(
    "One fret is one step",
    "An interval is a distance",
    "The distances that matter",
    "How the strings connect",
    "The same distance, a shorter reach",
    "Stack them, and you have a chord",
)

@Composable
fun IntervalsPage(page: Int, player: LessonPlayer, leftHanded: Boolean) {
    when (page) {
        0 -> OneFretOneStep(player, leftHanded)
        1 -> IntervalIsADistance(player, leftHanded)
        2 -> DistancesThatMatter(player, leftHanded)
        3 -> HowStringsConnect(player, leftHanded)
        4 -> ShorterReach(player, leftHanded)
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
        Text(if (distance == 0) "Same fret" else "${abs(distance)} fret${if (abs(distance) == 1) "" else "s"}", style = MaterialTheme.typography.displaySmall, color = SketchpadColours.text)
        val from = Distance.noteName(Tuning.midi(LOW_E, low)); val to = Distance.noteName(Tuning.midi(LOW_E, high))
        Body(if (distance == 0) "Both notes are the same." else "From $from up to $to. That distance is ${Distance.name(abs(distance))}, written ${Distance.label(abs(distance))}.")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PlayButton("One, then the other", { player.sequence(listOf(Tuning.midi(LOW_E, low), Tuning.midi(LOW_E, high)), 600) }, Modifier.weight(1f), highlighted = true)
            PlayButton("Together", { player.together(listOf(Tuning.midi(LOW_E, low), Tuning.midi(LOW_E, high))) }, Modifier.weight(1f))
        }
    }
    Body("Now move the root and keep the same gap. Different notes, the same sound. An interval is the distance, wherever you play it.")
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
            FirstInterval.THIRD -> listOf(NeckDot(LOW_E, root + 3, "", SketchpadColours.flatThird, ghost = true))
            FirstInterval.FLAT_THIRD -> listOf(NeckDot(LOW_E, root + 4, "", SketchpadColours.third, ghost = true))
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
    Small("Every pair of neighbouring strings works like this, with one quirk: from G to B it's 4 frets, not 5. It only matters once you cross between those two.")
}

@Composable
private fun ShorterReach(player: LessonPlayer, leftHanded: Boolean) {
    var interval by remember { mutableStateOf(FirstInterval.FIFTH) }
    val root = 5 // A on the low E
    val across = if (interval == FirstInterval.FLAT_SEVENTH || interval == FirstInterval.OCTAVE) 2 else 1
    val otherFret = Tuning.across(LOW_E, root, interval.frets, across)
    val sameFret = (root + interval.frets).takeIf { it <= 12 }
    Body("A 5 is 7 frets along the same string. That's a stretch. Step to the next string and it's much closer.")
    Chips(FirstInterval.entries, interval, { it.label.replace("8", "Octave") }) { interval = it }
    Panel {
        val dots = listOfNotNull(
            labelledDot(LOW_E, root, "R"),
            sameFret?.let { labelledDot(LOW_E, it, interval.label) },
            otherFret?.let { labelledDot(across, it, interval.label) },
        )
        NeckView(listOf(0, 1, 2), 12, dots, leftHanded,
            arcs = sameFret?.let { listOf(NeckArc(LOW_E, root, it, "${interval.frets} frets")) }.orEmpty(),
            links = otherFret?.let { listOf(NeckLink(LOW_E, root, across, it)) }.orEmpty(),
            onTap = { s, f -> player.note(Tuning.midi(s, f)) })
        if (otherFret != null) {
            val move = otherFret - root
            val where = when {
                move > 0 -> "$move fret${if (move == 1) "" else "s"} toward the body"
                move < 0 -> "${-move} fret${if (move == -1) "" else "s"} back toward the nut"
                else -> "the same fret"
            }
            Small("${interval.frets} frets along. Crossing $across string${if (across == 1) "" else "s"} takes off ${5 * across}, so it's ${if (across == 1) "the next string" else "two strings over"}, $where.")
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        PlayButton("Root, then the ${interval.label.replace("8", "octave")}", {
            player.thenTogether(Tuning.midi(LOW_E, root), Tuning.midi(LOW_E, root + interval.frets))
        }, Modifier.weight(1f), highlighted = true)
    }
    Panel {
        KeyLine("5", "Next string, 2 frets toward the body")
        KeyLine("3", "Next string, 1 fret back toward the nut")
        KeyLine("b3", "Next string, 2 frets back toward the nut")
        KeyLine("b7", "Two strings over, same fret")
        KeyLine("8", "Two strings over, 2 frets toward the body", shown = "8")
    }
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
