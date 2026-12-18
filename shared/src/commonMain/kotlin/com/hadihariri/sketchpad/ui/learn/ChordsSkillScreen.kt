package com.hadihariri.sketchpad.ui.learn

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.hadihariri.sketchpad.learn.Lesson
import com.hadihariri.sketchpad.learn.OpenShapes
import com.hadihariri.sketchpad.learn.Skill
import com.hadihariri.sketchpad.settings.Handedness
import com.hadihariri.sketchpad.storage.doneCount
import com.hadihariri.sketchpad.storage.nextLesson
import com.hadihariri.sketchpad.ui.SketchpadColours
import com.hadihariri.sketchpad.ui.components.GlassPanel
import com.hadihariri.sketchpad.ui.components.SectionLabel
import com.hadihariri.sketchpad.ui.components.SimpleScreen

/** A skill's path: lessons in order, done ones ticked, the next one highlighted, unwritten ones marked "Soon". */
@Composable
fun SkillScreen(
    skill: Skill,
    done: Set<String>,
    handedness: Handedness,
    onOpenLesson: (Lesson) -> Unit,
    onBack: () -> Unit,
) {
    val next = skill.nextLesson(done)
    SimpleScreen(skill.title, onBack) {
        Text("${skill.doneCount(done)} of ${skill.lessons.size} done", style = MaterialTheme.typography.bodyMedium, color = SketchpadColours.subtleText)
        Spacer(Modifier.height(14.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            skill.lessons.forEachIndexed { i, lesson ->
                LessonRow(i + 1, lesson, isDone = lesson.id in done, isNext = lesson == next) { onOpenLesson(lesson) }
            }
        }
        Spacer(Modifier.height(18.dp))
        // A reminder of the idea behind the whole skill, drawn the way you play: mirrored for left-handers.
        GlassPanel {
            SectionLabel("Every dot has a job")
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                ChordChart(OpenShapes["A7"], handedness == Handedness.LEFT, width = 130.dp)
                Text(
                    "Charts here label each note with its job in the chord, R, 3, 5 or b7, rather than a finger number. Learn the jobs and you can work out any chart yourself.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SketchpadColours.subtleText,
                )
            }
        }
    }
}

@Composable
private fun LessonRow(number: Int, lesson: Lesson, isDone: Boolean, isNext: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Row(
        Modifier.fillMaxWidth().clip(shape)
            .background(if (isNext) SketchpadColours.faint else Color.Transparent)
            .border(if (isNext) 2.dp else 1.dp, if (isNext) SketchpadColours.root else SketchpadColours.glassBorder, shape)
            .clickable(enabled = lesson.isReady, role = Role.Button, onClick = onClick)
            .alpha(if (lesson.isReady) 1f else 0.5f)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(32.dp).clip(CircleShape)
                .background(if (isDone) SketchpadColours.success else if (isNext) SketchpadColours.accent else Color.Transparent)
                .border(if (isDone || isNext) 0.dp else 1.dp, SketchpadColours.glassBorder, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                if (isDone) "✓" else number.toString(),
                style = MaterialTheme.typography.labelLarge,
                color = if (isNext && !isDone) SketchpadColours.onAccent else SketchpadColours.text,
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(lesson.title, style = MaterialTheme.typography.titleMedium, color = SketchpadColours.text)
            Text(lesson.subtitle, style = MaterialTheme.typography.bodySmall, color = SketchpadColours.subtleText)
        }
        if (!lesson.isReady) Text("Soon", style = MaterialTheme.typography.labelMedium, color = SketchpadColours.subtleText)
    }
}
