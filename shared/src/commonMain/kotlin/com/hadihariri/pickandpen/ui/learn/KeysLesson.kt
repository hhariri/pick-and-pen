package com.hadihariri.pickandpen.ui.learn

import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.layout.Spacer
import com.hadihariri.pickandpen.ui.components.SectionLabel
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.hadihariri.pickandpen.learn.Keys
import com.hadihariri.pickandpen.learn.Tuning
import com.hadihariri.pickandpen.theory.Key
import com.hadihariri.pickandpen.ui.PickAndPenColours

/*
 * The Keys lesson: the 12 notes, how a key picks 7 of them, the chords that come out, what the
 * numbers mean, and the same pattern from another root. Nothing to pass or fail.
 */

val keysTitles = listOf(
    "Twelve notes, then it repeats",
    "A key picks 7 of the 12",
    "Every note gets a chord",
    "Numbers instead of names",
    "Home and away",
    "Same pattern, new key",
)

/** The page of Keys that explains the numbers, opened from Compose. */
const val KEYS_NUMBERS_PAGE = 3

@Composable
fun KeysPage(page: Int, player: LessonPlayer, leftHanded: Boolean) {
    when (page) {
        0 -> TwelveNotes(player, leftHanded)
        1 -> PickSeven(player, leftHanded)
        2 -> EveryNoteGetsAChord(player)
        3 -> NumbersInsteadOfNames(player)
        4 -> HomeAndAway(player)
        else -> NewKey(player)
    }
}

/** A row of note names, [lit] ones bright, [fresh] ones blue, [outside] ones red, the rest faint. */
@Composable
fun NoteStrip(names: List<String>, lit: Set<String>, outside: Set<String> = emptySet(), fresh: Set<String> = emptySet()) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        names.forEach { name ->
            val (bg, fg) = when (name) {
                in outside -> PickAndPenColours.flatSeventh to Color.White
                in fresh -> PickAndPenColours.fifth to Color.White
                in lit -> PickAndPenColours.root to PickAndPenColours.onRoot
                else -> PickAndPenColours.faint to PickAndPenColours.subtleText
            }
            Box(Modifier.weight(1f).height(34.dp).clip(RoundedCornerShape(8.dp)).background(bg), contentAlignment = Alignment.Center) {
                Text(name, style = MaterialTheme.typography.labelMedium, color = fg, maxLines = 1)
            }
        }
    }
}

/** A tappable row: a big label, then smaller detail text. */
@Composable
private fun TapRow(label: String, detail: String, colour: Color, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    Row(
        Modifier.fillMaxWidth().clip(shape)
            .background(if (selected) PickAndPenColours.faint else Color.Transparent)
            .border(if (selected) 2.dp else 1.dp, if (selected) colour else PickAndPenColours.glassBorder, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.titleLarge, color = colour, modifier = Modifier.width(76.dp))
        Text(detail, style = MaterialTheme.typography.bodyMedium, color = PickAndPenColours.text)
    }
}

/** 2 2 1 2 2 2 1, each number sitting between the two notes it joins in an 8-note row. */
@Composable
private fun StepNumbers() {
    Row(Modifier.fillMaxWidth()) {
        Spacer(Modifier.weight(0.5f))
        Keys.STEPS.split(" ").forEach {
            Text(it, style = MaterialTheme.typography.bodySmall, color = PickAndPenColours.subtleText, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
        }
        Spacer(Modifier.weight(0.5f))
    }
}

private fun kindColour(kind: String): Color = when (kind) {
    "major" -> PickAndPenColours.third
    "minor" -> PickAndPenColours.flatThird
    else -> PickAndPenColours.wrongNote
}

@Composable
private fun TwelveNotes(player: LessonPlayer, leftHanded: Boolean) {
    var fret by remember { mutableStateOf<Int?>(null) }
    Body("Every fret is a different note. Walk up the low E string and count them.")
    Panel {
        NeckView(listOf(0), 12, (0..12).map { f ->
            val name = Keys.nameAt(0, f)
            if (f == fret) labelledDot(0, f, "R", name) else noteDot(0, f, name)
        }, leftHanded, onTap = { s, f -> fret = f; player.note(Tuning.midi(s, f)) })
        Small(fret?.let { Keys.fretText(0, it) } ?: "Tap a fret to see its name.")
    }
    PlayButton("Play all 13", { player.sequence((0..12).map { Tuning.midi(0, it) }, 300) }, Modifier.fillMaxWidth(), highlighted = true)
    Body(Keys.TWELVE_INTRO)
    Body(Keys.TWO_NAMES)
    Body(Keys.NO_GAP)
}

@Composable
private fun PickSeven(player: LessonPlayer, leftHanded: Boolean) {
    val frets = Keys.scaleFrets()
    val s = Keys.SCALE_STRING
    Panel {
        NeckView(listOf(s), 15, frets.mapIndexed { i, f -> if (i == 0 || i == 7) labelledDot(s, f, "R", "C") else noteDot(s, f, Keys.nameAt(s, f)) },
            leftHanded,
            arcs = frets.zipWithNext().map { (a, b) -> NeckArc(s, a, b, "${b - a}") },
            onTap = { st, f -> player.note(Tuning.midi(st, f)) })
        Body(Keys.PICK_SEVEN)
    }
    PlayButton("Play C major", { player.sequence(frets.map { Tuning.midi(s, it) }, 360) }, Modifier.fillMaxWidth(), highlighted = true)
    NoteStrip(Keys.SHARP_NAMES, Key.major("C").scale.map { it.name }.toSet())
    Small(Keys.NO_SHARPS)
}

@Composable
private fun EveryNoteGetsAChord(player: LessonPlayer) {
    val chords = Keys.chordsOf(Key.major("C"))
    var picked by remember { mutableStateOf(0) }
    Body(Keys.EVERY_OTHER)
    NoteStrip(Key.major("C").scale.map { it.name }, chords[picked].notes.toSet())
    Panel {
        chords.forEachIndexed { i, c ->
            TapRow(c.chord.symbol, c.notes.joinToString(" "), kindColour(c.kind), picked == i) {
                picked = i
                player.together(Keys.midiOf(c.chord))
            }
        }
        Small("Tap a row to hear it, and see its notes among the seven.")
    }
    Body(Keys.SEVEN_DECIDE)
    Small(Keys.ODD_ONE)
}

@Composable
private fun NumbersInsteadOfNames(player: LessonPlayer) {
    var key by remember { mutableStateOf(Key.major("C")) }
    Body(Keys.NUMBERS_INTRO)
    Panel {
        Keys.chordsOf(Key.major("C")).forEach { c ->
            TapRow(c.numeral, "${c.chord.symbol} · ${c.kind}", kindColour(c.kind), false) { player.together(Keys.midiOf(c.chord)) }
        }
    }
    Body(Keys.CASE)
    Body(Keys.TRAVEL)
    Chips(Keys.keys.take(2), key, { "In ${it.tonic.name}" }) { key = it }
    Panel {
        val names = Keys.travelIn(key)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Keys.travelling.zip(names).forEach { (n, name) ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(n, style = MaterialTheme.typography.titleMedium, color = PickAndPenColours.subtleText)
                    Text(name, style = MaterialTheme.typography.titleLarge, color = PickAndPenColours.text)
                }
            }
        }
    }
    PlayButton("Play I–V–vi–IV in ${key.tonic.name}", {
        val chords = Keys.chordsOf(key)
        player.strums(Keys.travelling.map { n -> Keys.midiOf(chords.first { it.numeral == n }.chord) })
    }, Modifier.fillMaxWidth(), highlighted = true)
    Panel {
        Body("Two more marks you'll see in Compose.")
        Body(Keys.SEVEN_MARK)
        Body(Keys.FLAT_MARK)
        Small(Keys.MINOR_HOME)
    }
}

@Composable
private fun HomeAndAway(player: LessonPlayer) {
    val c = Keys.chordsOf(Key.major("C"))
    fun midi(n: String) = Keys.midiOf(c.first { it.numeral == n }.chord)
    Panel {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            c.take(6).forEach { k ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(k.numeral, style = MaterialTheme.typography.titleMedium, color = kindColour(k.kind))
                    Text(k.chord.symbol, style = MaterialTheme.typography.bodyMedium, color = PickAndPenColours.text)
                }
            }
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        PlayButton("G, then C", { player.strums(listOf(midi("V"), midi("I"))) }, Modifier.weight(1f))
        PlayButton("F, then C", { player.strums(listOf(midi("IV"), midi("I"))) }, Modifier.weight(1f))
    }
    Body(Keys.HOME)
    Body(Keys.RELATIVE)
    PlayButton("C, F, G, C", { player.strums(listOf("I", "IV", "V", "I").map(::midi)) }, Modifier.fillMaxWidth(), highlighted = true)
    Small(Keys.COMPOSE_USES)
}

@Composable
private fun NewKey(player: LessonPlayer) {
    var key by remember { mutableStateOf(Keys.keys[1]) }
    Body("Take the same steps, 2 2 1 2 2 2 1, from a different note.")
    Chips(Keys.keys, key, { "${it.tonic.name} major" }) { key = it; player.sequence(Keys.midiOf(it), 300) }
    val fresh = Keys.addedIn(key).toSet()
    Panel {
        SectionLabel(Keys.COMPARED_WITH_C)
        NoteStrip(Keys.SHARP_NAMES, key.scale.map { it.name }.toSet(), fresh = fresh)
        Small(Keys.addedText(key))
        SectionLabel(Keys.startingFrom(key))
        NoteStrip(Keys.fromRoot(key), Keys.fromRoot(key).toSet(), fresh = fresh)
        StepNumbers()
        Body(Keys.keyText(key))
    }
    PlayButton("Play ${key.tonic.name} major", { player.sequence(Keys.midiOf(key), 300) }, Modifier.fillMaxWidth(), highlighted = true)
    Body(Keys.SAME_PATTERN)
}
