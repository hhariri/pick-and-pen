package com.hadihariri.pickandpen.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hadihariri.pickandpen.audio.Sound
import com.hadihariri.pickandpen.flow.ChordChange
import com.hadihariri.pickandpen.settings.GuitarSound
import com.hadihariri.pickandpen.settings.PlaybackSpeed
import com.hadihariri.pickandpen.settings.Handedness
import com.hadihariri.pickandpen.settings.Settings
import com.hadihariri.pickandpen.settings.SettingsViewModel
import com.hadihariri.pickandpen.theory.Key
import com.hadihariri.pickandpen.theory.diatonicChords
import com.hadihariri.pickandpen.ui.components.PillButton
import com.hadihariri.pickandpen.ui.PickAndPenColours
import com.hadihariri.pickandpen.ui.components.GlassPanel
import com.hadihariri.pickandpen.ui.components.SectionLabel
import com.hadihariri.pickandpen.ui.components.SimpleScreen

/**
 * Settings. Each setting is its own glass panel, so adding one later means adding one more panel here.
 */
@Composable
fun SettingsScreen(viewModel: SettingsViewModel, sound: Sound, onBack: () -> Unit, onAbout: () -> Unit = {}) {
    // collectAsStateWithLifecycle: read the StateFlow as Compose state, and stop when the app is in the background.
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    SettingsContent(
        settings = settings,
        onHandedness = viewModel::setHandedness,
        onGuitarSound = viewModel::setGuitarSound,
        onPlaybackSpeed = viewModel::setPlaybackSpeed,
        onShowNextChord = viewModel::setShowNextChord,
        onHear = { sound.play(Key.minor("A").diatonicChords().first().chord) },
        onBack = onBack,
        onAbout = onAbout,
    )
}

/**
 * The screen itself, given plain values and callbacks rather than a ViewModel. That split is what
 * makes it easy to @Preview: a preview just passes in some Settings.
 */
@Composable
fun SettingsContent(
    settings: Settings,
    onHandedness: (Handedness) -> Unit,
    onGuitarSound: (GuitarSound) -> Unit,
    onPlaybackSpeed: (PlaybackSpeed) -> Unit,
    onShowNextChord: (Boolean) -> Unit = {},
    onHear: () -> Unit,
    onBack: () -> Unit,
    onAbout: () -> Unit = {},
) {
    SimpleScreen(title = "Settings", onBack = onBack) {
        GlassPanel {
            SectionLabel("Fretboard")
            Spacer(Modifier.height(6.dp))
            Text(
                "Which way round the neck is drawn. Left-handed puts the headstock on the right.",
                style = MaterialTheme.typography.bodyMedium,
                color = PickAndPenColours.subtleText,
            )
            Spacer(Modifier.height(14.dp))
            SegmentedChoice(
                options = Handedness.entries,
                selected = settings.handedness,
                label = { it.label },
                onSelect = onHandedness,
            )
        }
        Spacer(Modifier.height(14.dp))
        GlassPanel {
            SectionLabel("Guitar sound")
            Spacer(Modifier.height(6.dp))
            Text(
                "Three recorded acoustic guitars. Pick the one you like; the whole app uses it.",
                style = MaterialTheme.typography.bodyMedium,
                color = PickAndPenColours.subtleText,
            )
            Spacer(Modifier.height(14.dp))
            SegmentedChoice(
                options = GuitarSound.entries,
                selected = settings.guitarSound,
                label = { it.label },
                onSelect = onGuitarSound,
            )
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(settings.guitarSound.description, style = MaterialTheme.typography.bodyMedium,
                    color = PickAndPenColours.text, modifier = Modifier.weight(1f))
                Spacer(Modifier.width(10.dp))
                // An A minor chord to compare the sounds. Switching loads in the background, so a very
                // quick tap straight after switching may still play the previous guitar.
                PillButton("Hear it", onClick = onHear)
            }
        }
        Spacer(Modifier.height(14.dp))
        GlassPanel {
            SectionLabel("Playback speed")
            Spacer(Modifier.height(6.dp))
            Text(
                "How quickly chords and notes follow each other in the lessons and in the chord previews. Your song's own tempo stays as you set it.",
                style = MaterialTheme.typography.bodyMedium,
                color = PickAndPenColours.subtleText,
            )
            Spacer(Modifier.height(14.dp))
            SegmentedChoice(
                options = PlaybackSpeed.entries,
                selected = settings.playbackSpeed,
                label = { it.label },
                onSelect = onPlaybackSpeed,
            )
            Spacer(Modifier.height(12.dp))
            Text(settings.playbackSpeed.description, style = MaterialTheme.typography.bodyMedium, color = PickAndPenColours.text)
        }
        Spacer(Modifier.height(14.dp))
        GlassPanel {
            SectionLabel(ChordChange.SETTING_TITLE)
            Spacer(Modifier.height(6.dp))
            Text(ChordChange.SETTING_TEXT, style = MaterialTheme.typography.bodyMedium, color = PickAndPenColours.subtleText)
            Spacer(Modifier.height(14.dp))
            SegmentedChoice(
                options = listOf(false, true),
                selected = settings.showNextChord,
                label = { if (it) "On" else "Off" },
                onSelect = onShowNextChord,
            )
        }
        Spacer(Modifier.height(14.dp))
        GlassPanel {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    SectionLabel("About")
                    Spacer(Modifier.height(6.dp))
                    Text("Version, source code, credits and licences.", style = MaterialTheme.typography.bodyMedium, color = PickAndPenColours.subtleText)
                }
                Spacer(Modifier.width(10.dp))
                PillButton("Open", onClick = onAbout)
            }
        }
    }
}

/** Two or three options side by side in a pill; the picked one is solid white. */
@Composable
private fun <T> SegmentedChoice(options: List<T>, selected: T, label: (T) -> String, onSelect: (T) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .border(1.dp, PickAndPenColours.glassBorder, CircleShape)
            .padding(4.dp)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        for (option in options) {
            val isSelected = option == selected
            Box(
                Modifier
                    .weight(1f)
                    .clip(CircleShape)
                    .background(if (isSelected) PickAndPenColours.accent else PickAndPenColours.glass.copy(alpha = 0f))
                    .selectable(selected = isSelected, role = Role.RadioButton, onClick = { onSelect(option) })
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label(option),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isSelected) PickAndPenColours.onAccent else PickAndPenColours.subtleText,
                )
            }
        }
    }
}
