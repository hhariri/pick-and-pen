package com.hadihariri.sketchpad.ui.learn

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
import androidx.compose.ui.unit.dp
import com.hadihariri.sketchpad.learn.Learn
import com.hadihariri.sketchpad.learn.LearnLesson
import com.hadihariri.sketchpad.storage.nextLesson
import com.hadihariri.sketchpad.ui.SketchpadColours
import com.hadihariri.sketchpad.ui.components.CircleButton
import com.hadihariri.sketchpad.ui.components.GearIcon
import com.hadihariri.sketchpad.ui.components.PrimaryButton
import com.hadihariri.sketchpad.ui.components.SectionLabel

/** Which little drawing a skill card gets. */
enum class SkillIcon { INTERVALS, CHORDS, KEYS, COMPOSE, RHYTHM, SCALES, BENDS }

/**
 * Home: what to do next, and every skill as a card. New skills become new cards, so the app can grow
 * without new tabs. Compose is one of the cards: it's where you use what you've learned.
 */
@Composable
fun HomeScreen(
    done: Set<String>,
    onOpenLesson: (LearnLesson) -> Unit,
    onOpenCompose: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val next = nextLesson(done)
    Column(
        Modifier.fillMaxSize().background(SketchpadColours.backdrop).safeDrawingPadding().padding(horizontal = 20.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(Modifier.padding(top = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("What's next", style = MaterialTheme.typography.displaySmall, color = SketchpadColours.text, modifier = Modifier.weight(1f))
            CircleButton(onClick = onOpenSettings, size = 44.dp) { GearIcon() }
        }

        // Up next.
        val card = RoundedCornerShape(24.dp)
        Column(
            Modifier.fillMaxWidth().clip(card)
                .background(Brush.linearGradient(listOf(Color(0xFF6A5AE0), Color(0xFFC2304F))))
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (next != null) {
                val number = Learn.path.indexOf(next) + 1
                SectionLabel("Up next · Lesson $number of ${Learn.path.size}")
                Text(next.title, style = MaterialTheme.typography.headlineSmall, color = SketchpadColours.text)
                Text(next.subtitle, style = MaterialTheme.typography.bodyMedium, color = SketchpadColours.text.copy(alpha = 0.9f))
                Spacer(Modifier.height(4.dp))
                PrimaryButton(if (done.isEmpty()) "Start" else "Continue", { onOpenLesson(next) }, modifier = Modifier.width(160.dp))
            } else {
                SectionLabel("Up next")
                Text("Use what you know", style = MaterialTheme.typography.headlineSmall, color = SketchpadColours.text)
                Text("You've done every lesson so far. Put them to work in a song, or go back to any lesson from below.", style = MaterialTheme.typography.bodyMedium, color = SketchpadColours.text.copy(alpha = 0.9f))
                Spacer(Modifier.height(4.dp))
                PrimaryButton("Open Compose", onOpenCompose, modifier = Modifier.width(180.dp))
            }
        }

        SectionLabel("Your skills")
        // IntrinsicSize.Min makes both cards in a row as tall as the taller one.
        Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            val i = Learn.intervals; val c = Learn.chords
            SkillCard(SkillIcon.INTERVALS, i.title, i.subtitle, SketchpadColours.root, i.id in done, { onOpenLesson(i) }, Modifier.weight(1f).fillMaxHeight())
            SkillCard(SkillIcon.CHORDS, c.title, c.subtitle, SketchpadColours.flatThird, c.id in done, { onOpenLesson(c) }, Modifier.weight(1f).fillMaxHeight())
        }
        // IntrinsicSize.Min makes both cards in a row as tall as the taller one.
        Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            val k = Learn.keys
            SkillCard(SkillIcon.KEYS, k.title, k.subtitle, SketchpadColours.third, k.id in done, { onOpenLesson(k) }, Modifier.weight(1f).fillMaxHeight())
            SkillCard(SkillIcon.COMPOSE, "Compose", "Put what you know into a real song", SketchpadColours.fifth, null, onOpenCompose, Modifier.weight(1f).fillMaxHeight())
        }
        // IntrinsicSize.Min makes both cards in a row as tall as the taller one.
        Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SkillCard(SkillIcon.RHYTHM, "Rhythm", "Strum and fingerpick patterns", SketchpadColours.flatThird, null, null, Modifier.weight(1f).fillMaxHeight())
            SkillCard(SkillIcon.SCALES, "Scales", "Where the good notes live", SketchpadColours.third, null, null, Modifier.weight(1f).fillMaxHeight())
        }
        Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SkillCard(SkillIcon.BENDS, "Bends", "Hit the right pitch every time", SketchpadColours.flatSeventh, null, null, Modifier.weight(1f).fillMaxHeight())
            Spacer(Modifier.weight(1f))
        }
        Spacer(Modifier.height(8.dp))
    }
}

/** One skill. [onClick] null means it isn't built yet: the card shows "Soon" and is faded. */
@Composable
private fun SkillCard(
    icon: SkillIcon,
    title: String,
    blurb: String,
    colour: Color,
    /** null: no progress to show. */
    done: Boolean?,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier.clip(shape).background(SketchpadColours.glass).border(1.dp, SketchpadColours.glassBorder, shape)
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
            Text(title, style = MaterialTheme.typography.titleMedium, color = SketchpadColours.text, modifier = Modifier.weight(1f))
            if (onClick == null) Text("Soon", style = MaterialTheme.typography.labelMedium, color = SketchpadColours.subtleText)
        }
        Text(blurb, style = MaterialTheme.typography.bodySmall, color = SketchpadColours.subtleText)
        if (done == true) Text("Done ✓", style = MaterialTheme.typography.labelMedium, color = SketchpadColours.success)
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
