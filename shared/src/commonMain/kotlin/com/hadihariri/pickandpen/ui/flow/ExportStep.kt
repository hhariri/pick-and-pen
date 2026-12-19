package com.hadihariri.pickandpen.ui.flow

import androidx.compose.foundation.background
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
import androidx.compose.ui.unit.dp
import com.hadihariri.pickandpen.export.MidiWriter
import com.hadihariri.pickandpen.export.SaveResult
import com.hadihariri.pickandpen.export.rememberFileSaver
import com.hadihariri.pickandpen.song.SongDraft
import com.hadihariri.pickandpen.ui.PickAndPenColours
import com.hadihariri.pickandpen.ui.components.GlassPanel
import com.hadihariri.pickandpen.ui.components.PillButton
import com.hadihariri.pickandpen.ui.components.PrimaryButton
import com.hadihariri.pickandpen.ui.components.SectionLabel

/**
 * Step 6: save the song as a MIDI file and take it into GarageBand.
 * The file is built in shared code (MidiWriter); only "where do I save it" is per platform.
 */
@Composable
fun ExportStep(song: SongDraft) {
    val key = song.key ?: return
    var result by remember { mutableStateOf<SaveResult?>(null) }
    val saver = rememberFileSaver { result = it }
    val bars = song.allChords().size
    val seconds = bars * 240 / song.tempo

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        GlassPanel {
            SectionLabel("Your song")
            Spacer(Modifier.height(8.dp))
            Text("${key.name} · ${song.tempo} BPM", style = MaterialTheme.typography.titleLarge, color = PickAndPenColours.text)
            Text(
                "${song.layout.joinToString(" · ") { it.type.label }}\n$bars bars, about ${seconds / 60}:${(seconds % 60).toString().padStart(2, '0')}\nRhythm: ${song.rhythm.name}",
                style = MaterialTheme.typography.bodyMedium,
                color = PickAndPenColours.subtleText,
            )
        }

        GlassPanel {
            SectionLabel("What's in the file")
            Spacer(Modifier.height(8.dp))
            FileRow("Guitar", "Your chords, played with your rhythm")
            FileRow("Bass", "The root of each chord on beats 1 and 3")
            FileRow("Markers", "Your tempo and where each section starts")
        }

        PrimaryButton(
            "Save MIDI file",
            onClick = { saver.save(MidiWriter.fileName(song), MidiWriter.write(song)) },
            modifier = Modifier.fillMaxWidth(),
        )
        when (val r = result) {
            is SaveResult.Saved -> Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Saved: ${r.where}", style = MaterialTheme.typography.bodyMedium, color = PickAndPenColours.text,
                    modifier = Modifier.weight(1f))
                r.open?.let { open -> PillButton("Open it", onClick = open) }
            }
            is SaveResult.Failed -> Text("Couldn't save: ${r.message}", style = MaterialTheme.typography.bodyMedium,
                color = PickAndPenColours.text)
            SaveResult.Cancelled, null -> {}
        }

        GlassPanel {
            SectionLabel("Finish it in GarageBand")
            Spacer(Modifier.height(10.dp))
            listOf(
                "Get the file onto your Mac. Email it to yourself, or save it to Google Drive or iCloud Drive.",
                "Open GarageBand, start an empty project, and drag the file in.",
                "If GarageBand asks about tempo, say yes. If not, set it to ${song.tempo} BPM at the top of the window.",
                "GarageBand doesn't read the key from the file. Set it to ${key.name} at the top of the window too.",
                "You'll get a guitar track and a bass track. Pick any sound you like for them from the Library.",
                "Add a Drummer track, then record your own part over the top.",
            ).forEachIndexed { i, text -> NumberedLine(i + 1, text) }
        }
    }
}

@Composable
private fun FileRow(title: String, detail: String) {
    Row(Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = PickAndPenColours.text, modifier = Modifier.width(90.dp))
        Text(detail, style = MaterialTheme.typography.bodyMedium, color = PickAndPenColours.subtleText)
    }
}

@Composable
private fun NumberedLine(number: Int, text: String) {
    Row(Modifier.padding(vertical = 5.dp)) {
        Box(Modifier.size(24.dp).clip(CircleShape).background(PickAndPenColours.faint), contentAlignment = Alignment.Center) {
            Text("$number", style = MaterialTheme.typography.labelMedium, color = PickAndPenColours.text)
        }
        Spacer(Modifier.width(12.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium, color = PickAndPenColours.text)
    }
}
