package com.hadihariri.pickandpen.ui.flow

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.hadihariri.pickandpen.song.Feel
import com.hadihariri.pickandpen.song.SongDraft
import com.hadihariri.pickandpen.theory.CircleOfFifths
import com.hadihariri.pickandpen.theory.Key
import com.hadihariri.pickandpen.ui.PickAndPenColours
import com.hadihariri.pickandpen.ui.components.CircleButton
import com.hadihariri.pickandpen.ui.components.GlassPanel
import com.hadihariri.pickandpen.ui.components.PillButton
import com.hadihariri.pickandpen.ui.components.SectionLabel
import com.hadihariri.pickandpen.ui.gradient

/**
 * Step 1's content: four feel tiles, then the key and tempo you're starting from.
 *
 * This composable is "stateless": it gets the song and reports taps back up.
 * The ViewModel decides what happens. That's what makes it easy to preview and reuse.
 */
@Composable
fun FeelStep(
    song: SongDraft,
    onFeelChosen: (Feel) -> Unit,
    onKeyChanged: (Key) -> Unit,
    onTempoChanged: (Int) -> Unit,
    onStartOver: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        for (row in Feel.entries.chunked(2)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                for (feel in row) {
                    FeelTile(feel, selected = song.feel == feel, onClick = { onFeelChosen(feel) }, Modifier.weight(1f))
                }
            }
        }
    }

    val feel = song.feel
    val key = song.key
    if (feel != null && key != null) {
        Spacer(Modifier.height(18.dp))
        Text(feel.description, style = MaterialTheme.typography.bodyLarge, color = PickAndPenColours.text)
        Spacer(Modifier.height(16.dp))
        GlassPanel {
            SectionLabel("Your starting point")
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Key", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, color = PickAndPenColours.text)
                KeyPicker(key, onKeyChanged)
            }
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Tempo", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, color = PickAndPenColours.text)
                TempoStepper(song.tempo, onTempoChanged)
            }
        }
        Spacer(Modifier.height(18.dp))
        Text(
            "Start a new song",
            Modifier.clip(androidx.compose.foundation.shape.CircleShape).clickable(role = Role.Button, onClick = onStartOver).padding(vertical = 6.dp),
            style = MaterialTheme.typography.titleMedium,
            color = PickAndPenColours.subtleText,
        )
    }
}

private val TileShape = RoundedCornerShape(24.dp)

@Composable
private fun FeelTile(feel: Feel, selected: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val colours = feel.gradient
    Column(
        modifier
            .height(150.dp)
            // A coloured glow under the picked tile. shadow() has to come before clip() to be visible.
            .shadow(if (selected) 18.dp else 0.dp, TileShape, ambientColor = colours[0], spotColor = colours[0])
            .clip(TileShape)
            .background(Brush.linearGradient(colours))
            .border(if (selected) 3.dp else 0.dp, if (selected) Color.White else Color.Transparent, TileShape)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(16.dp),
    ) {
        Canvas(Modifier.size(30.dp)) { drawFeelIcon(feel, Color.White) }
        Spacer(Modifier.weight(1f))
        Text(feel.title, style = MaterialTheme.typography.titleLarge, color = Color.White)
        Text(
            "${feel.key.name} · ${feel.tempo} BPM",
            style = MaterialTheme.typography.bodySmall,
            color = Color.White.copy(alpha = 0.78f),
        )
    }
}

@Composable
private fun KeyPicker(key: Key, onKeyChanged: (Key) -> Unit) {
    var open by remember { mutableStateOf(false) }
    // Same major/minor as the feel, any of the 12 keys, listed round the circle of fifths.
    val options = CircleOfFifths.majorKeys.indices.map { CircleOfFifths.keyAt(it, key.mode) }

    Box {
        PillButton("${key.name}  ▾", onClick = { open = true })
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            for (option in options) {
                DropdownMenuItem(
                    text = { Text(option.name) },
                    onClick = {
                        open = false
                        onKeyChanged(option)
                    },
                )
            }
        }
    }
}

/** − 76 + : tap to nudge the tempo one beat per minute at a time. */
@Composable
private fun TempoStepper(tempo: Int, onTempoChanged: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        CircleButton(onClick = { onTempoChanged(tempo - 1) }) { Text("−", color = PickAndPenColours.text) }
        Text(
            "$tempo",
            Modifier.width(64.dp).padding(horizontal = 4.dp),
            style = MaterialTheme.typography.headlineSmall,
            color = PickAndPenColours.text,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
        CircleButton(onClick = { onTempoChanged(tempo + 1) }) { Text("+", color = PickAndPenColours.text) }
        Text("  BPM", style = MaterialTheme.typography.bodySmall, color = PickAndPenColours.subtleText)
    }
}
