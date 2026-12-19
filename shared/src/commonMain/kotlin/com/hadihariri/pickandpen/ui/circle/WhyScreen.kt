package com.hadihariri.pickandpen.ui.circle

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.hadihariri.pickandpen.audio.Sound
import com.hadihariri.pickandpen.song.ChordExplained
import com.hadihariri.pickandpen.song.SongDraft
import com.hadihariri.pickandpen.song.WhyItWorks
import com.hadihariri.pickandpen.theory.ChordQuality
import com.hadihariri.pickandpen.theory.diatonicChords
import com.hadihariri.pickandpen.ui.PickAndPenColours
import com.hadihariri.pickandpen.ui.components.GlassPanel
import com.hadihariri.pickandpen.ui.components.PillButton
import com.hadihariri.pickandpen.ui.components.SectionLabel
import com.hadihariri.pickandpen.ui.components.SimpleScreen

/**
 * "Why does this work?": the circle of fifths focused on your song. Your key is in the middle,
 * the chords you use are ringed, and each one gets a sentence on the job it does.
 */
@Composable
fun WhyScreen(song: SongDraft, sound: Sound, onBack: () -> Unit, onExploreKeys: () -> Unit) {
    val key = song.key ?: return
    val chords = remember(song) { WhyItWorks.explain(song) }
    // Triads on the wheel are major or minor; 7th chords sit on their major or minor slice.
    val marked = remember(chords) {
        chords.filter { it.chord.quality != ChordQuality.DIMINISHED }
            .map { it.chord.root.pitchClass to (it.chord.quality.third == 3) }
            .toSet()
    }

    SimpleScreen(title = "Why does this work?", onBack = onBack) {
        Text(key.name, style = MaterialTheme.typography.displaySmall, color = PickAndPenColours.text)
        Spacer(Modifier.height(6.dp))
        Text(WhyItWorks.summary(song), style = MaterialTheme.typography.bodyMedium, color = PickAndPenColours.subtleText)
        Spacer(Modifier.height(16.dp))

        CircleOfFifthsWheel(
            selectedKey = key,
            onKeySelected = { sound.play(it.diatonicChords().first().chord) },
            marked = marked,
            modifier = Modifier.fillMaxWidth().widthIn(max = 480.dp).align(Alignment.CenterHorizontally),
        )
        Spacer(Modifier.height(12.dp))
        GlassPanel {
            SectionLabel("Reading the circle")
            Spacer(Modifier.height(6.dp))
            Text(
                "Keys next to each other on the circle share all but one note. Your key's chords all live in the lit " +
                    "slices around it, and the ones your song uses have a white ring. Chords close together on the " +
                    "circle share notes, so moving between them sounds smooth.",
                style = MaterialTheme.typography.bodyMedium,
                color = PickAndPenColours.text,
            )
        }

        Spacer(Modifier.height(20.dp))
        SectionLabel("Your chords")
        Spacer(Modifier.height(8.dp))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            chords.forEach { ChordCard(it, onClick = { sound.play(it.chord) }) }
        }

        Spacer(Modifier.height(20.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Curious about other keys?", style = MaterialTheme.typography.bodyMedium,
                color = PickAndPenColours.subtleText, modifier = Modifier.weight(1f))
            PillButton("Explore every key", onClick = onExploreKeys)
        }
    }
}

@Composable
private fun ChordCard(item: ChordExplained, onClick: () -> Unit) {
    val isHome = item.role == "Home"
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(PickAndPenColours.glass)
            .clickable(onClick = onClick)
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (isHome) PickAndPenColours.tonic else PickAndPenColours.inKey)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
            ) {
                Text(item.numeral, style = MaterialTheme.typography.labelLarge,
                    color = if (isHome) PickAndPenColours.onTonic else PickAndPenColours.onInKey)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("${item.chord.symbol} · ${item.role}", style = MaterialTheme.typography.titleMedium, color = PickAndPenColours.text)
                Text(
                    item.sections.joinToString(" and ") + if (item.inKey) "" else " · borrowed",
                    style = MaterialTheme.typography.labelMedium,
                    color = PickAndPenColours.subtleText,
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(item.why, style = MaterialTheme.typography.bodyMedium, color = PickAndPenColours.text)
    }
}
