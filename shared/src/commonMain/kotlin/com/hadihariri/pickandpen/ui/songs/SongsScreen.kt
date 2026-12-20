package com.hadihariri.pickandpen.ui.songs

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.hadihariri.pickandpen.flow.SongSummary
import com.hadihariri.pickandpen.flow.displayName
import com.hadihariri.pickandpen.storage.SavedSong
import com.hadihariri.pickandpen.ui.PickAndPenColours
import com.hadihariri.pickandpen.ui.components.BackIcon
import com.hadihariri.pickandpen.ui.components.CircleButton
import com.hadihariri.pickandpen.ui.components.OutlineButton
import com.hadihariri.pickandpen.ui.components.PrimaryButton
import com.hadihariri.pickandpen.ui.components.SectionLabel
import kotlinx.coroutines.delay

/** How long Undo stays up after a delete. */
private const val UNDO_MILLIS = 6_000L

/**
 * Compose opens here: every song you've started, newest first, and a button for a new one.
 * Tapping a song carries on where you left off; ··· renames, copies or deletes it. Deleting asks
 * nothing: an Undo bar shows for a few seconds instead.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SongsScreen(
    songs: List<SavedSong>,
    now: Long,
    lastDeleted: SavedSong?,
    onBack: () -> Unit,
    onNewSong: () -> Unit,
    onOpen: (String) -> Unit,
    onRename: (String, String) -> Unit,
    onCopy: (String) -> Unit,
    onDelete: (String) -> Unit,
    onUndoDelete: () -> Unit,
    onUndoGone: () -> Unit,
) {
    var menuFor by remember { mutableStateOf<SavedSong?>(null) }
    var renaming by remember { mutableStateOf<SavedSong?>(null) }

    Box(Modifier.fillMaxSize().background(PickAndPenColours.backdrop).safeDrawingPadding()) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(Modifier.padding(top = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.semantics { contentDescription = "Home" }) {
                    CircleButton(onClick = onBack, size = 44.dp) { BackIcon() }
                }
            }
            Text("Compose", style = MaterialTheme.typography.displaySmall, color = PickAndPenColours.text)
            Text(
                "Write a song by playing it. Start with one loop, and grow it into a song when you're ready.",
                style = MaterialTheme.typography.bodyMedium, color = PickAndPenColours.subtleText,
            )
            if (songs.isEmpty()) {
                EmptySongs(onNewSong)
            } else {
                PrimaryButton("Start a new song", onNewSong, modifier = Modifier.fillMaxWidth())
                SectionLabel("Your songs")
                songs.forEach { song ->
                    SongRow(song, now, onOpen = { onOpen(song.id) }, onMore = { menuFor = song })
                }
                Text(
                    "Songs save as you go. Tap a song to carry on where you left off. Tap ··· to rename, copy or delete it.",
                    style = MaterialTheme.typography.bodySmall, color = PickAndPenColours.subtleText,
                )
            }
            Spacer(Modifier.height(if (lastDeleted != null) 80.dp else 16.dp))
        }

        if (lastDeleted != null) {
            UndoBar(
                text = "Deleted \"${lastDeleted.displayName}\"",
                onUndo = onUndoDelete,
                modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp),
            )
            // Each delete restarts the clock; when it runs out, Undo goes for good.
            LaunchedEffect(lastDeleted) {
                delay(UNDO_MILLIS)
                onUndoGone()
            }
        }
    }

    menuFor?.let { song ->
        val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(onDismissRequest = { menuFor = null }, sheetState = sheet, containerColor = PickAndPenColours.backdropBottom) {
            SongMenu(
                song = song,
                onOpen = { menuFor = null; onOpen(song.id) },
                onRename = { menuFor = null; renaming = song },
                onCopy = { menuFor = null; onCopy(song.id) },
                onDelete = { menuFor = null; onDelete(song.id) },
            )
        }
    }

    renaming?.let { song ->
        val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(onDismissRequest = { renaming = null }, sheetState = sheet, containerColor = PickAndPenColours.backdropBottom) {
            RenameSheet(
                current = song.name.ifBlank { song.displayName },
                onCancel = { renaming = null },
                onSave = { name -> renaming = null; onRename(song.id, name) },
            )
        }
    }
}

@Composable
private fun EmptySongs(onNewSong: () -> Unit) {
    val shape = RoundedCornerShape(24.dp)
    Column(
        Modifier.fillMaxWidth().clip(shape).background(PickAndPenColours.glass).border(1.dp, PickAndPenColours.glassBorder, shape).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("No songs yet", style = MaterialTheme.typography.headlineSmall, color = PickAndPenColours.text)
        Text(
            "Pick a feel and some chords, and you'll be playing over your own loop in about a minute. It saves as you go.",
            style = MaterialTheme.typography.bodyMedium, color = PickAndPenColours.subtleText,
        )
        Spacer(Modifier.height(4.dp))
        PrimaryButton("Start a new song", onNewSong, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun SongRow(song: SavedSong, now: Long, onOpen: () -> Unit, onMore: () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    Row(
        Modifier.fillMaxWidth().clip(shape).background(PickAndPenColours.glass).border(1.dp, PickAndPenColours.glassBorder, shape)
            .padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).clickable(role = Role.Button, onClick = onOpen).padding(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(song.displayName, style = MaterialTheme.typography.titleMedium, color = PickAndPenColours.text)
            Text(SongSummary.detail(song), style = MaterialTheme.typography.bodySmall, color = PickAndPenColours.subtleText)
            Text(SongSummary.status(song, now), style = MaterialTheme.typography.bodySmall, color = PickAndPenColours.link)
        }
        Box(
            Modifier.size(44.dp).clip(CircleShape).clickable(role = Role.Button, onClick = onMore)
                .semantics { contentDescription = "More options for ${song.displayName}" },
            contentAlignment = Alignment.Center,
        ) { MoreIcon() }
    }
}

/** Three dots in a row. */
@Composable
private fun MoreIcon() = Canvas(Modifier.size(20.dp)) {
    val r = size.width * 0.09f
    listOf(0.2f, 0.5f, 0.8f).forEach { drawCircle(PickAndPenColours.text, r, center.copy(x = size.width * it)) }
}

@Composable
private fun SongMenu(song: SavedSong, onOpen: () -> Unit, onRename: () -> Unit, onCopy: () -> Unit, onDelete: () -> Unit) {
    Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp).padding(bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(song.displayName, style = MaterialTheme.typography.headlineSmall, color = PickAndPenColours.text, modifier = Modifier.padding(bottom = 8.dp))
        val draft = song.state.song
        MenuItem("Open", if (draft.isSong) "Carry on with the song" else "Carry on from the loop", onOpen)
        MenuItem("Rename", "Give it a name you will recognise", onRename)
        MenuItem("Make a copy", "Try a different idea without losing this one", onCopy)
        MenuItem("Delete", "You can undo for a few seconds", onDelete, danger = true)
    }
}

@Composable
private fun MenuItem(title: String, detail: String, onClick: () -> Unit, danger: Boolean = false) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable(role = Role.Button, onClick = onClick).padding(horizontal = 12.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = if (danger) PickAndPenColours.danger else PickAndPenColours.text)
        Text(detail, style = MaterialTheme.typography.bodySmall, color = PickAndPenColours.subtleText)
    }
}

@Composable
private fun RenameSheet(current: String, onCancel: () -> Unit, onSave: (String) -> Unit) {
    var name by remember { mutableStateOf(current) }
    Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp).padding(bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("Rename", style = MaterialTheme.typography.headlineSmall, color = PickAndPenColours.text)
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("Song name") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = PickAndPenColours.text,
                unfocusedTextColor = PickAndPenColours.text,
                focusedBorderColor = PickAndPenColours.accent,
                unfocusedBorderColor = PickAndPenColours.glassBorder,
                focusedLabelColor = PickAndPenColours.subtleText,
                unfocusedLabelColor = PickAndPenColours.subtleText,
                cursorColor = PickAndPenColours.accent,
            ),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlineButton("Cancel", onCancel, Modifier.weight(1f))
            PrimaryButton("Save name", { onSave(name) }, enabled = name.isNotBlank(), modifier = Modifier.weight(1f))
        }
    }
}

/** A dark bar at the bottom with a message and an Undo button. */
@Composable
fun UndoBar(text: String, onUndo: () -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier.fillMaxWidth().clip(shape).background(PickAndPenColours.snackbar).padding(start = 16.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, style = MaterialTheme.typography.bodyMedium, color = PickAndPenColours.text, modifier = Modifier.weight(1f))
        Spacer(Modifier.width(8.dp))
        Text(
            "Undo",
            Modifier.clip(CircleShape).clickable(role = Role.Button, onClick = onUndo).padding(horizontal = 14.dp, vertical = 12.dp),
            style = MaterialTheme.typography.labelLarge, color = PickAndPenColours.root,
        )
    }
}
