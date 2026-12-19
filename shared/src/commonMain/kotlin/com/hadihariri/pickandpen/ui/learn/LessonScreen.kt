package com.hadihariri.pickandpen.ui.learn

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.hadihariri.pickandpen.audio.Sound
import com.hadihariri.pickandpen.learn.Learn
import com.hadihariri.pickandpen.learn.LearnLesson
import com.hadihariri.pickandpen.settings.Handedness
import com.hadihariri.pickandpen.ui.PickAndPenColours
import com.hadihariri.pickandpen.ui.components.CircleButton
import com.hadihariri.pickandpen.ui.components.CloseIcon
import com.hadihariri.pickandpen.ui.components.RestartIcon
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import com.hadihariri.pickandpen.ui.components.PrimaryButton
import com.hadihariri.pickandpen.ui.components.SectionLabel

/**
 * A lesson: a few pages you move through at your own pace. Close and progress on top, the page in the
 * middle, Back and Next at the bottom. Next is always available: nothing has to be "passed".
 */
@Composable
fun LessonScreen(
    lesson: LearnLesson,
    sound: Sound,
    handedness: Handedness,
    onClose: () -> Unit,
    onFinished: () -> Unit,
    onOpenCompose: () -> Unit,
    startPage: Int = 0,
    /** Told the page you're on, so Home can bring you back to it. Null when this visit shouldn't count. */
    onPage: ((Int) -> Unit)? = null,
) {
    var page by rememberSaveable(lesson.id) { mutableIntStateOf(startPage) }
    LaunchedEffect(page) { onPage?.invoke(page) }
    val player = rememberLessonPlayer(sound)
    val leftHanded = handedness == Handedness.LEFT
    val titles = when (lesson) {
        Learn.intervals -> intervalsTitles
        Learn.keys -> keysTitles
        Learn.bars -> barsTitles
        else -> chordsTitles
    }
    DisposableEffect(Unit) { onDispose { sound.stop() } }

    Column(Modifier.fillMaxSize().background(PickAndPenColours.backdrop).safeDrawingPadding().padding(horizontal = 20.dp)) {
        Row(Modifier.padding(top = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            CircleButton(onClick = onClose, size = 36.dp) { CloseIcon() }
            Spacer(Modifier.width(14.dp))
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                repeat(lesson.pages) { i ->
                    Box(Modifier.weight(1f).height(4.dp).clip(CircleShape).background(if (i <= page) PickAndPenColours.root else PickAndPenColours.faint))
                }
            }
            Spacer(Modifier.width(12.dp))
            // Back to page 1. Only once you've moved on, and the lesson's Done mark stays.
            if (page > 0) {
                Box(Modifier.semantics { contentDescription = "Start over" }) {
                    CircleButton(onClick = { sound.stop(); page = 0 }, size = 36.dp) { RestartIcon() }
                }
                Spacer(Modifier.width(12.dp))
            }
            Text(handedness.label, style = MaterialTheme.typography.labelMedium, color = PickAndPenColours.subtleText)
        }
        // A fresh scroll position and fresh page state for every page.
        key(page) {
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(top = 18.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                SectionLabel("${lesson.title} · ${page + 1} of ${lesson.pages}")
                Text(titles[page], style = MaterialTheme.typography.headlineSmall, color = PickAndPenColours.text)
                when (lesson) {
                    Learn.intervals -> IntervalsPage(page, player, leftHanded)
                    Learn.keys -> KeysPage(page, player, leftHanded)
                    Learn.bars -> BarsPage(page, player)
                    else -> ChordsPage(page, player, sound, leftHanded, onOpenCompose)
                }
            }
        }
        Row(Modifier.padding(bottom = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            if (page > 0) {
                Text(
                    "Back",
                    Modifier.clip(CircleShape).clickable(role = Role.Button) { page-- }.padding(horizontal = 16.dp, vertical = 14.dp),
                    style = MaterialTheme.typography.labelLarge,
                    color = PickAndPenColours.subtleText,
                )
                Spacer(Modifier.width(8.dp))
            }
            val last = page == lesson.pages - 1
            PrimaryButton(
                if (last) "Done" else "Next  →",
                onClick = { if (last) onFinished() else page++ },
                modifier = Modifier.weight(1f),
            )
        }
    }
}
