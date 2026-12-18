package com.hadihariri.sketchpad.ui.circle

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hadihariri.sketchpad.audio.Sound
import com.hadihariri.sketchpad.theory.DiatonicChord
import com.hadihariri.sketchpad.theory.Key
import com.hadihariri.sketchpad.theory.Mode
import com.hadihariri.sketchpad.theory.diatonicChords
import com.hadihariri.sketchpad.ui.SketchpadColours
import com.hadihariri.sketchpad.ui.components.SimpleScreen

/**
 * The whole circle of fifths, free to explore: tap any key to see and hear its chords.
 * The song-focused version is WhyScreen; this one is reached from its "Explore every key" button.
 */
@Composable
fun CircleOfFifthsScreen(startKey: Key, sound: Sound, onBack: () -> Unit) {
    var selectedKey by remember { mutableStateOf(startKey) }
    var selectedChord by remember { mutableStateOf<DiatonicChord?>(null) }

    SimpleScreen(title = "Circle of fifths", onBack = onBack) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(selectedKey.name, style = MaterialTheme.typography.displaySmall, color = SketchpadColours.text)
            Text(
                text = relativeKeyLine(selectedKey),
                color = SketchpadColours.subtleText,
                style = MaterialTheme.typography.bodyMedium,
            )
            Spacer(Modifier.height(16.dp))

            CircleOfFifthsWheel(
                selectedKey = selectedKey,
                onKeySelected = {
                    selectedKey = it
                    selectedChord = null
                    sound.play(it.diatonicChords().first().chord) // the key's home chord
                },
                modifier = Modifier.fillMaxWidth().widthIn(max = 480.dp),
            )

            Spacer(Modifier.height(20.dp))
            Text("Chords in this key", color = SketchpadColours.subtleText, style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(8.dp))

            ChordStrip(
                chords = selectedKey.diatonicChords(),
                selected = selectedChord,
                onChordClick = {
                    selectedChord = it
                    sound.play(it.chord)
                },
            )

            Spacer(Modifier.height(16.dp))
            Text(
                text = selectedChord?.let { "${it.chord.symbol}: ${it.chord.notes.joinToString(" ")}" }
                    ?: "Tap a chord to hear it and see its notes. Tap the wheel to change key.",
                color = SketchpadColours.text,
                textAlign = TextAlign.Center,
            )
        }
    }
}

private fun relativeKeyLine(key: Key): String = when (key.mode) {
    Mode.MAJOR -> "Relative minor: ${key.relativeMinor.name}"
    Mode.MINOR -> "Relative major: ${key.relativeMajor.name}"
}

@Composable
private fun ChordStrip(
    chords: List<DiatonicChord>,
    selected: DiatonicChord?,
    onChordClick: (DiatonicChord) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        for (chord in chords) {
            val isTonic = chord.degree == 1
            val isSelected = chord == selected
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        when {
                            isSelected -> SketchpadColours.text
                            isTonic -> SketchpadColours.tonic
                            else -> SketchpadColours.glass
                        },
                    )
                    .clickable { onChordClick(chord) }
                    .padding(vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                val textColour = if (isSelected || isTonic) SketchpadColours.onAccent else SketchpadColours.text
                Text(chord.numeral, color = textColour, fontSize = 12.sp)
                Text(chord.chord.shortSymbol, color = textColour, fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 1)
            }
        }
    }
}
