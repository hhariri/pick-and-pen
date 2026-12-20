package com.hadihariri.pickandpen.ui.learn

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.hadihariri.pickandpen.learn.Learn
import com.hadihariri.pickandpen.learn.LearnLesson
import com.hadihariri.pickandpen.learn.Progress
import com.hadihariri.pickandpen.ui.PickAndPenColours
import com.hadihariri.pickandpen.ui.components.CircleButton
import com.hadihariri.pickandpen.ui.components.GearIcon
import com.hadihariri.pickandpen.ui.components.PrimaryButton
import com.hadihariri.pickandpen.ui.components.OutlineButton
import com.hadihariri.pickandpen.ui.components.SectionLabel

/** Which little drawing a skill card gets. */
enum class SkillIcon { INTERVALS, CHORDS, KEYS, COMPOSE, RHYTHM, SCALES, BENDS }

/**
 * Home: every skill as a card. The first time, a welcome points you at Intervals; after that a slim
 * "Continue" bar takes you back to where you were, and each card shows how far you've got.
 * New skills become new cards, so the app can grow without new tabs. Compose is one of the cards.
 */
@Composable
fun HomeScreen(
    progress: Progress,
    onOpenLesson: (LearnLesson) -> Unit,
    /** Opens Your songs. */
    onOpenCompose: () -> Unit,
    onOpenSettings: () -> Unit,
    songCount: Int = 0,
    /** The song to carry on with, or null if there's none. */
    carryOn: String? = null,
    onCarryOn: () -> Unit = onOpenCompose,
) {
    Column(
        Modifier.fillMaxSize().background(PickAndPenColours.backdrop).safeDrawingPadding().padding(horizontal = 20.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(Modifier.padding(top = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Pick & Pen", style = MaterialTheme.typography.displaySmall, color = PickAndPenColours.text, modifier = Modifier.weight(1f))
            CircleButton(onClick = onOpenSettings, size = 44.dp) { GearIcon() }
        }

        if (progress.isFirstLaunch) Welcome(onOpenLesson, onOpenCompose) else ContinueBar(progress, onOpenLesson, onOpenCompose)

        SectionLabel("Your skills")
        // IntrinsicSize.Min makes both cards in a row as tall as the taller one.
        Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            val i = Learn.intervals; val c = Learn.chords
            SkillCard(SkillIcon.INTERVALS, i.title, i.subtitle, PickAndPenColours.root, progress.status(i), progress.isDone(i), { onOpenLesson(i) }, Modifier.weight(1f).fillMaxHeight())
            SkillCard(SkillIcon.CHORDS, c.title, c.subtitle, PickAndPenColours.flatThird, progress.status(c), progress.isDone(c), { onOpenLesson(c) }, Modifier.weight(1f).fillMaxHeight())
        }
        Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            val k = Learn.keys
            SkillCard(SkillIcon.KEYS, k.title, k.subtitle, PickAndPenColours.third, progress.status(k), progress.isDone(k), { onOpenLesson(k) }, Modifier.weight(1f).fillMaxHeight())
            SkillCard(SkillIcon.RHYTHM, "Rhythm", Learn.bars.subtitle, PickAndPenColours.flatThird, progress.status(Learn.bars), progress.isDone(Learn.bars), { onOpenLesson(Learn.bars) }, Modifier.weight(1f).fillMaxHeight())
        }
        Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SkillCard(SkillIcon.SCALES, "Scales", "Where the good notes live", PickAndPenColours.third, null, false, null, Modifier.weight(1f).fillMaxHeight())
            SkillCard(SkillIcon.BENDS, "Bends", "Hit the right pitch every time", PickAndPenColours.flatSeventh, null, false, null, Modifier.weight(1f).fillMaxHeight())
        }
        ComposeCard(songCount, carryOn, onCarryOn, onOpenCompose)
        Spacer(Modifier.height(8.dp))
    }
}

/** The first time: what the app is for, and one clear place to start. */
@Composable
private fun Welcome(onOpenLesson: (LearnLesson) -> Unit, onOpenCompose: () -> Unit) {
    Text(Progress.WELCOME, style = MaterialTheme.typography.bodyLarge, color = PickAndPenColours.subtleText)
    val first = Learn.intervals
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF6A5AE0), Color(0xFFC2304F))))
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        SectionLabel(Progress.START_HERE)
        Text(first.title, style = MaterialTheme.typography.headlineSmall, color = PickAndPenColours.text)
        Text("${first.subtitle}. ${Progress.FIRST_LESSON_NOTE}", style = MaterialTheme.typography.bodyMedium, color = PickAndPenColours.text.copy(alpha = 0.9f))
        Spacer(Modifier.height(4.dp))
        PrimaryButton("Start with ${first.title}", { onOpenLesson(first) }, modifier = Modifier.width(220.dp))
        Text(
            Progress.JUMP_TO_COMPOSE,
            style = MaterialTheme.typography.bodyMedium.copy(textDecoration = TextDecoration.Underline),
            color = PickAndPenColours.text.copy(alpha = 0.9f),
            modifier = Modifier.clickable(role = Role.Button, onClick = onOpenCompose).padding(vertical = 6.dp),
        )
    }
}

/** After the first time: one slim bar back to where you were, or to Compose once every lesson's done. */
@Composable
private fun ContinueBar(progress: Progress, onOpenLesson: (LearnLesson) -> Unit, onOpenCompose: () -> Unit) {
    val lesson = progress.current
    val shape = RoundedCornerShape(18.dp)
    val open = { if (lesson != null) onOpenLesson(lesson) else onOpenCompose() }
    Row(
        Modifier.fillMaxWidth().clip(shape).background(PickAndPenColours.glass).border(1.dp, PickAndPenColours.glassBorder, shape)
            .clickable(role = Role.Button, onClick = open).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(40.dp).clip(CircleShape).background(PickAndPenColours.root), contentAlignment = Alignment.Center) {
            Canvas(Modifier.size(14.dp)) {
                val w = size.width
                drawPath(Path().apply { moveTo(w * 0.15f, 0f); lineTo(w, w / 2); lineTo(w * 0.15f, w); close() }, PickAndPenColours.onRoot)
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(progress.continueTitle ?: Progress.ALL_DONE_TITLE, style = MaterialTheme.typography.titleMedium, color = PickAndPenColours.text)
            Text(progress.continueDetail ?: Progress.ALL_DONE, style = MaterialTheme.typography.bodySmall, color = PickAndPenColours.subtleText)
            if (lesson != null) {
                Box(Modifier.fillMaxWidth().padding(top = 4.dp).height(4.dp).clip(CircleShape).background(PickAndPenColours.faint)) {
                    Box(Modifier.fillMaxWidth(progress.fraction(lesson)).fillMaxHeight().background(PickAndPenColours.root))
                }
            }
        }
    }
}

/** Compose gets a whole row: carry on with your last song, or see them all. */
@Composable
private fun ComposeCard(songCount: Int, carryOn: String?, onCarryOn: () -> Unit, onOpenSongs: () -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Column(
        Modifier.fillMaxWidth().clip(shape).background(PickAndPenColours.glass).border(1.dp, PickAndPenColours.glassBorder, shape).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(32.dp).clip(RoundedCornerShape(10.dp)).background(PickAndPenColours.fifth), contentAlignment = Alignment.Center) {
                SkillGlyph(SkillIcon.COMPOSE)
            }
            Spacer(Modifier.width(10.dp))
            Text("Compose", style = MaterialTheme.typography.titleMedium, color = PickAndPenColours.text, modifier = Modifier.weight(1f))
        }
        Text("Loop some chords, play over them, and grow it into a song.", style = MaterialTheme.typography.bodySmall, color = PickAndPenColours.subtleText)
        Spacer(Modifier.height(4.dp))
        if (carryOn != null) {
            PrimaryButton("Carry on: $carryOn", onCarryOn, modifier = Modifier.fillMaxWidth())
            OutlineButton("Your songs ($songCount)", onOpenSongs, modifier = Modifier.fillMaxWidth())
        } else {
            PrimaryButton(if (songCount == 0) "Start a song" else "Your songs ($songCount)", onOpenSongs, modifier = Modifier.fillMaxWidth())
        }
    }
}

/** One skill. [onClick] null means it isn't built yet: the card shows "Soon" and is faded. */
@Composable
private fun SkillCard(
    icon: SkillIcon,
    title: String,
    blurb: String,
    colour: Color,
    /** The small progress line, e.g. "Page 3 of 8". Null for skills that aren't built yet. */
    status: String?,
    done: Boolean,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier.clip(shape).background(PickAndPenColours.glass).border(1.dp, PickAndPenColours.glassBorder, shape)
            .clickable(enabled = onClick != null, role = Role.Button) { onClick?.invoke() }
            .alpha(if (onClick == null) 0.55f else 1f)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(32.dp).clip(RoundedCornerShape(10.dp)).background(colour), contentAlignment = Alignment.Center) {
                SkillGlyph(icon)
            }
            Spacer(Modifier.width(10.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, color = PickAndPenColours.text, modifier = Modifier.weight(1f))
            if (onClick == null) Text("Soon", style = MaterialTheme.typography.labelMedium, color = PickAndPenColours.subtleText)
        }
        Text(blurb, style = MaterialTheme.typography.bodySmall, color = PickAndPenColours.subtleText)
        if (status != null) Text(status, style = MaterialTheme.typography.labelMedium, color = if (done) PickAndPenColours.success else PickAndPenColours.subtleText)
    }
}

/** Tiny line drawings, so they look the same on every platform without an icon font. */
@Composable
private fun SkillGlyph(icon: SkillIcon) {
    Canvas(Modifier.size(18.dp)) {
        val w = size.width
        val c = Color.White
        val s = Stroke(w * 0.1f, cap = StrokeCap.Round)
        when (icon) {
            SkillIcon.INTERVALS -> {
                drawLine(c, Offset(0f, w * 0.75f), Offset(w, w * 0.75f), s.width * 0.7f)
                drawCircle(c, w * 0.13f, Offset(w * 0.2f, w * 0.75f)); drawCircle(c, w * 0.13f, Offset(w * 0.8f, w * 0.75f))
                drawPath(Path().apply { moveTo(w * 0.2f, w * 0.5f); quadraticTo(w * 0.5f, 0f, w * 0.8f, w * 0.5f) }, c, style = s)
            }
            SkillIcon.CHORDS -> {
                for (i in 0..3) drawLine(c, Offset(w * (0.2f + i * 0.2f), w * 0.1f), Offset(w * (0.2f + i * 0.2f), w * 0.9f), s.width)
                for (j in 0..2) drawLine(c, Offset(w * 0.15f, w * (0.3f + j * 0.25f)), Offset(w * 0.85f, w * (0.3f + j * 0.25f)), s.width * 0.7f)
            }
            SkillIcon.COMPOSE -> {
                drawCircle(c, w * 0.16f, Offset(w * 0.3f, w * 0.78f))
                drawLine(c, Offset(w * 0.45f, w * 0.78f), Offset(w * 0.45f, w * 0.12f), s.width, StrokeCap.Round)
                drawLine(c, Offset(w * 0.45f, w * 0.12f), Offset(w * 0.82f, w * 0.3f), s.width, StrokeCap.Round)
            }
            SkillIcon.RHYTHM -> drawPath(
                Path().apply { moveTo(0f, w * 0.5f); lineTo(w * 0.25f, w * 0.5f); lineTo(w * 0.4f, w * 0.15f); lineTo(w * 0.6f, w * 0.85f); lineTo(w * 0.75f, w * 0.5f); lineTo(w, w * 0.5f) },
                c, style = s,
            )
            SkillIcon.SCALES -> {
                for (j in 0..2) drawLine(c, Offset(0f, w * (0.2f + j * 0.3f)), Offset(w, w * (0.2f + j * 0.3f)), s.width * 0.7f)
                drawCircle(c, w * 0.11f, Offset(w * 0.3f, w * 0.2f)); drawCircle(c, w * 0.11f, Offset(w * 0.65f, w * 0.5f)); drawCircle(c, w * 0.11f, Offset(w * 0.4f, w * 0.8f))
            }
            SkillIcon.KEYS -> {
                // Piano keys: an outline split into four white keys, with three black keys on top.
                drawRect(c, Offset(w * 0.05f, w * 0.15f), androidx.compose.ui.geometry.Size(w * 0.9f, w * 0.7f), style = Stroke(s.width * 0.7f))
                for (i in 1..3) drawLine(c, Offset(w * (0.05f + i * 0.225f), w * 0.15f), Offset(w * (0.05f + i * 0.225f), w * 0.85f), s.width * 0.6f)
                for (i in 1..3) drawRect(c, Offset(w * (0.05f + i * 0.225f) - w * 0.06f, w * 0.15f), androidx.compose.ui.geometry.Size(w * 0.12f, w * 0.38f))
            }
            SkillIcon.BENDS -> {
                drawPath(Path().apply { moveTo(w * 0.25f, w * 0.95f); lineTo(w * 0.25f, w * 0.55f); quadraticTo(w * 0.25f, w * 0.15f, w * 0.85f, w * 0.15f) }, c, style = s)
                drawLine(c, Offset(w * 0.85f, w * 0.15f), Offset(w * 0.65f, w * 0.02f), s.width, StrokeCap.Round)
                drawLine(c, Offset(w * 0.85f, w * 0.15f), Offset(w * 0.68f, w * 0.32f), s.width, StrokeCap.Round)
            }
        }
    }
}
