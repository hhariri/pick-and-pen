package com.hadihariri.pickandpen.ui.learn

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hadihariri.pickandpen.audio.Sound
import com.hadihariri.pickandpen.learn.ChordNamer
import com.hadihariri.pickandpen.learn.ChordShape
import com.hadihariri.pickandpen.learn.Distance
import com.hadihariri.pickandpen.learn.GuidedBuild
import com.hadihariri.pickandpen.learn.InAKey
import com.hadihariri.pickandpen.learn.Interval
import com.hadihariri.pickandpen.learn.Keys
import com.hadihariri.pickandpen.learn.LiftAFinger
import com.hadihariri.pickandpen.learn.OpenEFromRoot
import com.hadihariri.pickandpen.learn.OpenShapes
import com.hadihariri.pickandpen.learn.ThreeMoves
import com.hadihariri.pickandpen.learn.Tuning
import com.hadihariri.pickandpen.learn.intervals
import com.hadihariri.pickandpen.learn.noteFor
import com.hadihariri.pickandpen.theory.Chord
import com.hadihariri.pickandpen.theory.ChordQuality
import com.hadihariri.pickandpen.theory.Note
import com.hadihariri.pickandpen.ui.PickAndPenColours
import com.hadihariri.pickandpen.ui.components.OutlineButton
import kotlinx.coroutines.delay

/*
 * The Chords lesson. It builds on Intervals: a chord is a root plus a few intervals stacked on it,
 * and every dot on a chart is labelled with its job. Nothing to pass or fail.
 */

val chordsTitles = listOf(
    "Take apart a chord you know",
    "Where the three notes come from",
    "The name is the recipe",
    "Change one note, change the chord",
    "Three moves that work on any chord",
    "Build it from the root",
    "Same chord, many places",
    "Hear it in a song",
)

@Composable
fun ChordsPage(page: Int, player: LessonPlayer, sound: Sound, leftHanded: Boolean, onOpenCompose: () -> Unit) {
    when (page) {
        0 -> TakeApart(player, leftHanded)
        1 -> NotesFromRoot(player, leftHanded)
        2 -> NameIsTheRecipe(player)
        3 -> ChangeOneNote(player, leftHanded)
        4 -> ThreeMovesPage(player, leftHanded)
        5 -> BuildFromRoot(player, leftHanded)
        6 -> ManyPlaces(player, leftHanded)
        else -> HearItInASong(sound, onOpenCompose)
    }
}

private val jobLabel: (ChordShape.Sounding) -> String? = { it.interval?.label ?: "?" }

@Composable
private fun TakeApart(player: LessonPlayer, leftHanded: Boolean) {
    val e = OpenShapes["E"]
    Body("This is open E. Instead of finger numbers, every dot shows the job its note does in the chord.")
    Panel {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            ChordChart(e, leftHanded, width = 170.dp, label = jobLabel, onTap = { string, _ ->
                e.sounding.firstOrNull { it.string == string }?.let { player.note(it.midi) }
            })
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                e.sounding.forEach { note ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(Tuning.NAMES[note.string], style = MaterialTheme.typography.bodySmall, color = PickAndPenColours.subtleText, modifier = Modifier.width(14.dp))
                        LabelBadge(note.interval?.label ?: "?", size = 24)
                        Text(note.interval?.let { e.chord.noteFor(it)?.name } ?: Distance.noteName(note.midi), style = MaterialTheme.typography.titleMedium, color = PickAndPenColours.text)
                    }
                }
            }
        }
    }
    Body(buildAnnotatedString {
        append("Six strings, but only ")
        withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append("three notes") }
        append(": E, G# and B. The rest are the same notes again, higher or lower.")
    })
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        PlayButton("Each string", { player.sequence(e.midi, 320) }, Modifier.weight(1f))
        PlayButton("Only the three", { player.together(listOf(40, 47, 56)) }, Modifier.weight(1f), highlighted = true)
    }
    Small("Tap any string on the chart to hear it alone. \"Only the three\" plays just E, G# and B together, and it's still E.")
}

@Composable
private fun NotesFromRoot(player: LessonPlayer, leftHanded: Boolean) {
    val e = OpenShapes["E"]
    var count by remember { mutableStateOf(OpenEFromRoot.counts.first()) }
    var picked by remember { mutableStateOf<Int?>(null) }
    Body("Open E has three notes: E, G# and B. You can work out each one from the root, using the distances from Intervals.")
    Small("First on one string. The root is the open low E.")
    Chips(OpenEFromRoot.counts, count, { "The ${it.label}" }) {
        count = it
        player.sequence(listOf(Tuning.midi(0, 0), Tuning.midi(0, it.frets)), 600)
    }
    Panel {
        NeckView(listOf(0), 8, listOf(labelledDot(0, 0, "R", "E"), labelledDot(0, count.frets, count.label, count.note)), leftHanded,
            arcs = listOf(NeckArc(0, 0, count.frets, "${count.frets} frets")),
            onTap = { s, f -> player.note(Tuning.midi(s, f)) })
        Body(count.text)
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        PlayButton("Root, then the ${count.label}", {
            player.sequence(listOf(Tuning.midi(0, 0), Tuning.midi(0, count.frets)), 600)
        }, Modifier.weight(1f), highlighted = true)
    }
    Small("F# and G# are the in-between notes, like the in-between frets. More on that in Keys.")
    Body("Now the open E shape, string by string. Tap a row to find that string on the chart and hear it.")
    Panel {
        ChordChart(e, leftHanded, width = 170.dp, label = jobLabel, ringed = setOfNotNull(picked),
            onTap = { string, _ -> picked = string; player.note(Tuning.midi(string, OpenEFromRoot.rows[string].fret)) })
        OpenEFromRoot.rows.forEach { row ->
            val on = picked == row.string
            val shape = RoundedCornerShape(12.dp)
            Row(
                Modifier.fillMaxWidth().clip(shape)
                    .background(if (on) PickAndPenColours.faint else Color.Transparent)
                    .clickable(role = Role.Button) { picked = row.string; player.note(Tuning.midi(row.string, row.fret)) }
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                LabelBadge(row.label, size = 26)
                Column {
                    Text("${row.note} · ${row.where}", style = MaterialTheme.typography.titleSmall, color = PickAndPenColours.text)
                    Text(row.how, style = MaterialTheme.typography.bodySmall, color = PickAndPenColours.subtleText)
                }
            }
        }
    }
    Body("So a major chord is a root, the note 4 frets above it and the note 7 frets above it. Try it from A: A, C# and E.")
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        PlayButton("A, C# and E", { player.together(OpenEFromRoot.fromA) }, Modifier.weight(1f), highlighted = true)
    }
}

@Composable
private fun RecipeRow(chord: Chord, onClick: () -> Unit, highlighted: Boolean = false) {
    val shape = RoundedCornerShape(12.dp)
    Row(
        Modifier.fillMaxWidth().clip(shape)
            .background(if (highlighted) PickAndPenColours.faint else Color.Transparent)
            .border(if (highlighted) 2.dp else 1.dp, if (highlighted) PickAndPenColours.root else PickAndPenColours.glassBorder, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(chord.symbol, style = MaterialTheme.typography.titleLarge, color = PickAndPenColours.text, modifier = Modifier.width(56.dp))
        Row(Modifier.width(124.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) { chord.intervals.forEach { LabelBadge(it.label, size = 26) } }
        Text(chord.notes.joinToString(" "), style = MaterialTheme.typography.bodyMedium, color = PickAndPenColours.subtleText)
    }
}

private fun chord(root: String, quality: ChordQuality) = Chord(Note.parse(root), quality)

@Composable
private fun NameIsTheRecipe(player: LessonPlayer) {
    Body("A chord's name tells you what's in it. The letter is the root. Whatever follows says which intervals to stack on it.")
    Panel {
        listOf("E" to ChordQuality.MAJOR, "Em" to ChordQuality.MINOR, "E7" to ChordQuality.DOMINANT7, "Em7" to ChordQuality.MINOR7).forEach { (symbol, quality) ->
            RecipeRow(chord("E", quality), { player.together(OpenShapes[symbol].midi) })
        }
        Small("Tap a row to hear it.")
    }
    Panel {
        KeyLine("3", "No mark: a 3, 4 frets above the root. That makes it major.")
        KeyLine("b3", "\"m\": the 3 drops a fret and becomes a b3. Minor.")
        KeyLine("b7", "\"7\": add a b7, 10 frets above the root.")
    }
    Small("You already know every one of these distances from Intervals. Later, Advanced Chords adds rows like maj7 and sus4, each with the one new interval it needs.")
}

@Composable
private fun ChangeOneNote(player: LessonPlayer, leftHanded: Boolean) {
    // Each shape, and the string whose finger moved to get there from E.
    val shapes = listOf(OpenShapes["E"] to emptySet<Int>(), OpenShapes["Em"] to setOf(3), OpenShapes["E7"] to setOf(2))
    var picked by remember { mutableIntStateOf(0) }
    val (shape, moved) = shapes[picked]
    var lifted by remember { mutableStateOf(false) }
    val g = LiftAFinger.G_STRING
    Body(LiftAFinger.INTRO)
    Small("First, one string on its own: the G string.")
    Panel {
        NeckView(listOf(g), 4, listOf(if (lifted) labelledDot(g, 0, "b3", "G") else labelledDot(g, 1, "3", "G#")), leftHanded,
            onTap = { s, f -> player.note(Tuning.midi(s, f)) })
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PlayButton("Held: G#", { lifted = false; player.note(Tuning.midi(g, 1)) }, Modifier.weight(1f), highlighted = !lifted)
            PlayButton("Lifted: G", { lifted = true; player.note(Tuning.midi(g, 0)) }, Modifier.weight(1f), highlighted = lifted)
        }
        Small(if (lifted) LiftAFinger.LIFTED_TEXT else LiftAFinger.HELD_TEXT)
    }
    Body("Now the whole chord. Pick E, Em or E7. The dashed ring shows the string whose finger lifted.")
    Chips(shapes.indices.toList(), picked, { shapes[it].first.chord.symbol }) { picked = it; player.together(shapes[it].first.midi) }
    Panel {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            ChordChart(shape, leftHanded, width = 170.dp, label = jobLabel, ringed = moved)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(shape.chord.symbol, style = MaterialTheme.typography.headlineSmall, color = PickAndPenColours.text)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) { shape.chord.intervals.forEach { LabelBadge(it.label, size = 26) } }
                Small(shape.chord.notes.joinToString(" "))
            }
        }
    }
    Panel {
        LiftAFinger.beforeAfter[picked].forEach { Body(it) }
    }
    PlayButton("Play E, Em, E7", { player.strums(shapes.map { it.first.midi }) }, Modifier.fillMaxWidth(), highlighted = true)
    Panel { Text(LiftAFinger.TAKEAWAY, style = MaterialTheme.typography.titleMedium, color = PickAndPenColours.root) }
}

private val roots = listOf("A", "C", "D", "E", "G")
private val recipes = listOf(ChordQuality.MAJOR to "Major", ChordQuality.MINOR to "Minor", ChordQuality.DOMINANT7 to "7", ChordQuality.MINOR7 to "m7")

@Composable
private fun BuildFromRoot(player: LessonPlayer, leftHanded: Boolean) {
    var root by remember { mutableStateOf("A") }
    var quality by remember { mutableStateOf(ChordQuality.MINOR) }
    // What you're holding: at most one fret per string, like a real hand.
    var held by remember(root, quality) { mutableStateOf(mapOf<Int, Int>()) }
    val target = chord(root, quality)
    GuidedAMinor(player, leftHanded)
    Text("Now try your own", style = MaterialTheme.typography.titleLarge, color = PickAndPenColours.text)
    Body("Pick a root and a recipe. Every note you need lights up. ${GuidedBuild.TRY_YOUR_OWN}")
    Chips(roots, root, { it }) { root = it }
    Chips(recipes.map { it.first }, quality, { q -> recipes.first { it.first == q }.second }) { quality = it }
    Panel {
        val dots = chordDots(target, held)
        NeckView((0..5).toList(), 7, dots, leftHanded, onTap = { s, f ->
            player.note(Tuning.midi(s, f))
            held = if (held[s] == f) held - s else held + (s to f)
        })
        Small("${target.symbol}: ${target.intervals.joinToString(" ") { it.label }}, the notes ${target.notes.joinToString(", ")}.")
    }
    val named = ChordNamer.name(held.map { (s, f) -> Tuning.midi(s, f) })
    Panel {
        if (named == null) {
            Body("Tap the dots you'd like to hold. They'll stay lit.")
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Small("You're holding")
                    Text("${named.notes.joinToString(" ")} · ${named.recipe.joinToString(" ")}", style = MaterialTheme.typography.titleMedium, color = PickAndPenColours.text)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Small("That's")
                    Text(named.name ?: "not one of these yet", style = MaterialTheme.typography.titleLarge, color = PickAndPenColours.root)
                }
            }
            if (named.name == null) Small("The lowest note is heard as the root. Try putting ${target.root} lowest.")
        }
        // Only once something is held: with nothing held they'd have nothing to play or clear.
        if (held.isNotEmpty()) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PlayButton("Hear it", { player.together(held.map { (s, f) -> Tuning.midi(s, f) }) }, Modifier.weight(1f), highlighted = held.size >= 3)
                OutlineButton("Clear", { held = emptyMap() }, Modifier.weight(1f))
            }
        }
    }
}

/** A before and after pair of charts, the moved string ringed on the after. */
@Composable
private fun BeforeAfter(change: ThreeMoves.Change, leftHanded: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
            Text(change.from, style = MaterialTheme.typography.titleLarge, color = PickAndPenColours.text)
            ChordChart(change.before, leftHanded, width = 130.dp, label = jobLabel)
        }
        Text("→", style = MaterialTheme.typography.titleLarge, color = PickAndPenColours.subtleText)
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
            Text(change.to, style = MaterialTheme.typography.titleLarge, color = PickAndPenColours.text)
            ChordChart(change.after, leftHanded, width = 130.dp, label = jobLabel, ringed = setOf(change.string))
        }
    }
}

@Composable
private fun ThreeMovesPage(player: LessonPlayer, leftHanded: Boolean) {
    var moveIndex by remember { mutableIntStateOf(0) }
    var changeIndex by remember(moveIndex) { mutableIntStateOf(0) }
    val move = ThreeMoves.moves[moveIndex]
    val change = move.changes[changeIndex]
    val hear = { c: ThreeMoves.Change -> player.strums(listOf(c.before.midi, c.after.midi)) }
    Body(ThreeMoves.INTRO)
    Chips(ThreeMoves.moves.indices.toList(), moveIndex, { "${it + 1}. ${ThreeMoves.moves[it].title}" }) { moveIndex = it }
    Panel {
        Text(move.rule, style = MaterialTheme.typography.titleMedium, color = PickAndPenColours.root)
        Chips(move.changes.indices.toList(), changeIndex, { move.changes[it].name }) {
            changeIndex = it
            hear(move.changes[it])
        }
        BeforeAfter(change, leftHanded)
        Body(change.text)
    }
    PlayButton("Hear ${change.from}, then ${change.to}", { hear(change) }, Modifier.fillMaxWidth(), highlighted = true)
    Text("Rules of thumb", style = MaterialTheme.typography.titleLarge, color = PickAndPenColours.text)
    Panel {
        Body(ThreeMoves.KEEP_THE_BASS)
        Body(ThreeMoves.NO_ROOM)
        BeforeAfter(ThreeMoves.noRoom, leftHanded)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PlayButton("Hear C, then C7", { hear(ThreeMoves.noRoom) }, Modifier.weight(1f))
        }
        Body(ThreeMoves.LIFT_OR_MOVE)
    }
}

/** Dots for every spot in the first 7 frets doing one of [shown] jobs in [target]. Notes not held fade once any are. */
private fun chordDots(target: Chord, held: Map<Int, Int>, shown: List<String>? = null): List<NeckDot> = (0..5).flatMap { s ->
    (0..7).mapNotNull { f ->
        val interval = Interval.of(target, Tuning.midi(s, f).mod(12)) ?: return@mapNotNull null
        if (shown != null && interval.label !in shown) return@mapNotNull null
        val (bg, fg) = labelColours(interval.label)
        val dim = held.isNotEmpty() && held[s] != f
        NeckDot(s, f, interval.label, if (dim) bg.copy(alpha = 0.3f) else bg, if (dim) fg.copy(alpha = 0.5f) else fg)
    }
}

@Composable
private fun GuidedAMinor(player: LessonPlayer, leftHanded: Boolean) {
    val am = chord(GuidedBuild.ROOT, ChordQuality.MINOR)
    var step by remember { mutableIntStateOf(0) }
    var held by remember { mutableStateOf(mapOf<Int, Int>()) }
    val current = GuidedBuild.steps[step]
    Body("Let's build one together first: A minor, one job at a time.")
    Chips(GuidedBuild.steps.indices.toList(), step, { GuidedBuild.steps[it].title }) { step = it }
    Panel {
        NeckView((0..5).toList(), 7, chordDots(am, held, current.shown), leftHanded, onTap = { s, f ->
            player.note(Tuning.midi(s, f))
            held = if (held[s] == f) held - s else held + (s to f)
        })
        Body(current.text)
        if (step == GuidedBuild.steps.lastIndex) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                ChordChart(OpenShapes["Am"], leftHanded, width = 130.dp, label = jobLabel)
                Small("The open Am chart. Same notes, same jobs.")
            }
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (step < GuidedBuild.steps.lastIndex) {
            OutlineButton("Next step", { step += 1 }, Modifier.weight(1f))
        } else {
            val notes = (if (held.isEmpty()) GuidedBuild.suggested else held).map { (s, f) -> Tuning.midi(s, f) }
            PlayButton("Hear it", { player.together(notes) }, Modifier.weight(1f), highlighted = true)
        }
        if (held.isNotEmpty()) OutlineButton("Clear", { held = emptyMap() }, Modifier.weight(1f))
    }
}

@Composable
private fun ManyPlaces(player: LessonPlayer, leftHanded: Boolean) {
    val a = Chord(Note.parse("A"), ChordQuality.MAJOR)
    val shapes = listOf(
        Triple(OpenShapes["A"], 1, "Open"),
        Triple(ChordShape(a, listOf(5, 7, 7, 6, 5, 5)), 5, "5th fret"),
        Triple(ChordShape(a, listOf(null, 12, 14, 14, 14, 12)), 12, "12th fret"),
    )
    var picked by remember { mutableIntStateOf(0) }
    val (shape, base, _) = shapes[picked]
    Body("A major isn't one shape. It's A, C# and E wherever you can reach them. Step along the neck and hear that they're all A.")
    Chips(shapes.indices.toList(), picked, { shapes[it].third }) { picked = it; player.together(shapes[it].first.midi) }
    Panel {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            ChordChart(shape, leftHanded, width = 170.dp, label = jobLabel, baseFret = base)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("A", style = MaterialTheme.typography.headlineSmall, color = PickAndPenColours.text)
                Small(shape.spaced)
                Small(if (base == 1) "Open position" else "Starts at fret $base")
            }
        }
    }
    PlayButton("Play all three", { player.strums(shapes.map { it.first.midi }) }, Modifier.fillMaxWidth(), highlighted = true)
    Small("A dashed outline is a barre: one finger laid flat across those strings, pressing them all at once. That's how a shape with six dots needs only three or four fingers.")
    Body("Look at the labels, not the shapes. Each one has the R in the bass, a 5 above it, and the 3 tucked in the middle.")
    Small("Higher up, the same chord sounds brighter and tighter. Pick the one that suits the song, or the one closest to where your hand already is.")
}

@Composable
private fun HearItInASong(sound: Sound, onOpenCompose: () -> Unit) {
    var outsider by remember { mutableStateOf(false) }
    val symbols = InAKey.loop.map { if (outsider && it == InAKey.REPLACES) InAKey.OUTSIDER else it }
    val loop = symbols.map(InAKey::chord)
    val looping by sound.looping.collectAsStateWithLifecycle()
    var bar by remember { mutableIntStateOf(-1) }
    var picked by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(looping) {
        val l = looping
        if (l == null) bar = -1 else while (true) { bar = l.currentBar(); delay(50) }
    }
    DisposableEffect(Unit) { onDispose { sound.stop() } }
    // The chord whose notes the strip shows: the one playing, else the one tapped.
    val shown = (if (bar >= 0) bar else picked)?.let { loop[it] }
    Body("A loop with the labels left on. Watch the middle badge as it plays.")
    Panel {
        loop.forEachIndexed { i, c -> RecipeRow(c, { picked = i; sound.play(c) }, highlighted = bar == i || (bar < 0 && picked == i)) }
    }
    PlayButton(if (looping != null) "Stop" else "Play the loop", {
        if (looping != null) sound.stop() else sound.loop(loop, tempo = sound.pace.previewTempo(84))
    }, Modifier.fillMaxWidth(), highlighted = true)
    Body("Three of these chords have a 3. Am has a b3, and that's the bar where the loop turns darker.")
    Body(InAKey.WHY_THESE)
    val keyNotes = InAKey.key.scale.map { it.name }.toSet()
    val chordNotes = shown?.notes?.map { it.name }?.toSet()
    NoteStrip(
        Keys.SHARP_NAMES,
        lit = chordNotes?.intersect(keyNotes) ?: keyNotes,
        outside = chordNotes?.minus(keyNotes) ?: symbols.flatMap { InAKey.outsideNotes(it) }.toSet(),
    )
    Small(shown?.let { "${it.symbol}: ${it.notes.joinToString(" ") { n -> n.name }}" } ?: "The seven notes of C. Tap a chord, or play the loop, to see its three.")
    Body(InAKey.NEIGHBOURS)
    PlayButton(if (outsider) "Put G back" else "Swap in an outsider: F# for G", {
        outsider = !outsider
        sound.stop()
        picked = if (outsider) InAKey.loop.indexOf(InAKey.REPLACES) else null
    }, Modifier.fillMaxWidth())
    if (outsider) Body(InAKey.OUTSIDER_TEXT)
    Small(InAKey.NEXT)
    OutlineButton("Write with chords in Compose", { sound.stop(); onOpenCompose() }, Modifier.fillMaxWidth())
}
