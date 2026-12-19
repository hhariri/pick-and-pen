package com.hadihariri.pickandpen.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.hadihariri.pickandpen.ui.PickAndPenColours
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// Small building blocks that every screen shares. Change one here and the whole app follows.

val PanelShape = RoundedCornerShape(24.dp)

/** A frosted-glass card. */
@Composable
fun GlassPanel(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier
            .fillMaxWidth()
            .clip(PanelShape)
            .background(PickAndPenColours.glass)
            .border(1.dp, PickAndPenColours.glassBorder, PanelShape)
            .padding(18.dp),
        content = content,
    )
}

/** Small capitals label, e.g. "YOUR STARTING POINT". */
@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(text.uppercase(), modifier, style = MaterialTheme.typography.labelSmall, color = PickAndPenColours.subtleText)
}

/** The big white pill button. */
@Composable
fun PrimaryButton(text: String, onClick: () -> Unit, enabled: Boolean = true, modifier: Modifier = Modifier) {
    Box(
        modifier
            .height(56.dp)
            .clip(CircleShape)
            .background(if (enabled) PickAndPenColours.accent else PickAndPenColours.faint)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            style = MaterialTheme.typography.labelLarge,
            color = if (enabled) PickAndPenColours.onAccent else PickAndPenColours.disabledText,
        )
    }
}

/** A round outlined button holding a small drawing or a symbol, e.g. − and +. */
@Composable
fun CircleButton(onClick: () -> Unit, size: Dp = 40.dp, content: @Composable () -> Unit) {
    Box(
        Modifier
            .size(size)
            .clip(CircleShape)
            .background(PickAndPenColours.glass)
            .border(1.dp, PickAndPenColours.glassBorder, CircleShape)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { content() }
}

/** A pill-shaped outlined button, e.g. the key picker. */
@Composable
fun PillButton(text: String, onClick: () -> Unit) {
    Box(
        Modifier
            .clip(CircleShape)
            .border(1.dp, PickAndPenColours.glassBorder, CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 9.dp),
    ) { Text(text, style = MaterialTheme.typography.titleMedium, color = PickAndPenColours.text) }
}

/** A cog, drawn rather than taken from a font, so it looks the same everywhere. */
@Composable
fun GearIcon(colour: Color = PickAndPenColours.subtleText, modifier: Modifier = Modifier.size(18.dp)) {
    Canvas(modifier) {
        val r = size.minDimension / 2
        val stroke = r * 0.22f
        drawCircle(colour, r * 0.55f, style = Stroke(stroke))
        for (i in 0 until 8) {
            val a = i * PI / 4
            drawLine(
                colour,
                center + Offset((cos(a) * r * 0.66f).toFloat(), (sin(a) * r * 0.66f).toFloat()),
                center + Offset((cos(a) * r * 0.98f).toFloat(), (sin(a) * r * 0.98f).toFloat()),
                strokeWidth = stroke * 1.2f,
                cap = StrokeCap.Round,
            )
        }
    }
}

/** A left-pointing chevron for Back buttons. */
@Composable
fun BackIcon(colour: Color = PickAndPenColours.text, modifier: Modifier = Modifier.size(16.dp)) {
    Canvas(modifier) {
        val w = size.width
        val stroke = w * 0.14f
        drawLine(colour, Offset(w * 0.65f, w * 0.15f), Offset(w * 0.3f, w * 0.5f), stroke, StrokeCap.Round)
        drawLine(colour, Offset(w * 0.3f, w * 0.5f), Offset(w * 0.65f, w * 0.85f), stroke, StrokeCap.Round)
    }
}

/** An × for Close buttons. */
@Composable
fun CloseIcon(colour: Color = PickAndPenColours.text, modifier: Modifier = Modifier.size(14.dp)) {
    Canvas(modifier) {
        val w = size.width
        val stroke = w * 0.14f
        drawLine(colour, Offset(w * 0.15f, w * 0.15f), Offset(w * 0.85f, w * 0.85f), stroke, StrokeCap.Round)
        drawLine(colour, Offset(w * 0.85f, w * 0.15f), Offset(w * 0.15f, w * 0.85f), stroke, StrokeCap.Round)
    }
}

/** A ↺ for Start over buttons: a circle open at the top left, with an arrowhead at the top pointing back left. */
@Composable
fun RestartIcon(colour: Color = PickAndPenColours.text, modifier: Modifier = Modifier.size(17.dp)) {
    Canvas(modifier) {
        val w = size.width
        val stroke = w * 0.12f
        val inset = w * 0.14f
        val r = w / 2 - inset
        // From just right of the top, clockwise round to the upper left, leaving a gap at the top left.
        drawArc(
            colour, startAngle = -100f, sweepAngle = 300f, useCenter = false,
            topLeft = Offset(inset, inset), size = androidx.compose.ui.geometry.Size(r * 2, r * 2),
            style = androidx.compose.ui.graphics.drawscope.Stroke(stroke, cap = StrokeCap.Round),
        )
        val angle = -100.0 * PI / 180
        val tip = Offset(w / 2 + r * cos(angle).toFloat(), w / 2 + r * sin(angle).toFloat())
        drawLine(colour, tip, tip + Offset(w * 0.2f, -w * 0.16f), stroke, StrokeCap.Round)
        drawLine(colour, tip, tip + Offset(w * 0.2f, w * 0.16f), stroke, StrokeCap.Round)
    }
}

/** Asks before throwing work away. Dismissing it, or tapping [keepLabel], keeps everything as it is. */
@Composable
fun ConfirmDialog(
    title: String,
    text: String,
    confirmLabel: String,
    keepLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PickAndPenColours.backdropBottom,
        titleContentColor = PickAndPenColours.text,
        textContentColor = PickAndPenColours.subtleText,
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = { Text(text, style = MaterialTheme.typography.bodyMedium) },
        confirmButton = {
            Text(
                confirmLabel,
                Modifier.clip(CircleShape).clickable(role = Role.Button, onClick = onConfirm).padding(horizontal = 14.dp, vertical = 10.dp),
                style = MaterialTheme.typography.labelLarge, color = PickAndPenColours.root,
            )
        },
        dismissButton = {
            Text(
                keepLabel,
                Modifier.clip(CircleShape).clickable(role = Role.Button, onClick = onDismiss).padding(horizontal = 14.dp, vertical = 10.dp),
                style = MaterialTheme.typography.labelLarge, color = PickAndPenColours.text,
            )
        },
    )
}

/** A secondary, outlined version of [PrimaryButton]. */
@Composable
fun OutlineButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    Box(
        modifier
            .height(52.dp)
            .clip(CircleShape)
            .border(1.dp, PickAndPenColours.glassBorder, CircleShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge, color = if (enabled) PickAndPenColours.text else PickAndPenColours.disabledText)
    }
}
