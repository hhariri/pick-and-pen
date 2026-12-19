package com.hadihariri.pickandpen.ui.learn

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.MaterialTheme
import com.hadihariri.pickandpen.learn.ChordShape
import com.hadihariri.pickandpen.ui.PickAndPenColours
import com.hadihariri.pickandpen.ui.colour
import com.hadihariri.pickandpen.ui.onColour

/**
 * A chord chart, the way chord books draw them: strings run top to bottom, the nut is the thick bar
 * at the top, and dots show where fingers go. Above the nut, a ring is an open string and × a muted one.
 *
 * Right-handed charts put the low E on the left. Left-handed players see it mirrored, low E on the right,
 * which is how the guitar looks when you glance down at it. As on the Play step, everything is laid out
 * right-handed and flipped in one place, [StringX].
 *
 * @param label what to write in each string's dot (null draws a plain, neutral dot that gives nothing away).
 * @param flagged strings to ring in red, e.g. ones playing a wrong note after Check.
 * @param onTap called with (string, fret) when [onTap] is set. Fret 0 means the space above the nut.
 */
@Composable
fun ChordChart(
    shape: ChordShape,
    leftHanded: Boolean,
    modifier: Modifier = Modifier,
    width: Dp = 210.dp,
    label: (ChordShape.Sounding) -> String? = { it.interval?.label ?: "?" },
    flagged: Set<Int> = emptySet(),
    /** Strings to mark with a dashed white ring, e.g. the one finger that moved. */
    ringed: Set<Int> = emptySet(),
    /** The fret at the top of the chart. 1 draws the nut; anything higher is written beside it, e.g. "5fr". */
    baseFret: Int = 1,
    onTap: ((string: Int, fret: Int) -> Unit)? = null,
) {
    val measurer = rememberTextMeasurer()
    val font = MaterialTheme.typography.labelLarge.fontFamily
    val description = "${shape.chord.symbol} chord chart, ${shape.spaced}" + if (leftHanded) ", left-handed" else ""
    val tapModifier = if (onTap == null) Modifier else Modifier.pointerInput(leftHanded, shape) {
        detectTapGestures { tap ->
            val g = Geometry(Size(size.width.toFloat(), size.height.toFloat()), leftHanded)
            val string = (0 until ChordShape.STRINGS).minBy { kotlin.math.abs(g.x(it) - tap.x) }
            val fret = if (tap.y < g.nutY) 0 else (((tap.y - g.nutY) / g.fretGap).toInt() + baseFret).coerceIn(baseFret, baseFret + FRETS - 1)
            onTap(string, fret)
        }
    }
    Canvas(
        modifier
            .size(width, width * 1.15f)
            .then(tapModifier)
            .semantics { contentDescription = description },
    ) {
        val g = Geometry(size, leftHanded)
        val dotR = g.stringGap * 0.36f

        // Frets, then strings (thicker for the low strings), then the nut.
        for (f in 1..FRETS) {
            val y = g.nutY + f * g.fretGap
            drawLine(PickAndPenColours.glassBorder, Offset(g.x(0), y), Offset(g.x(5), y), 2f)
        }
        for (s in 0 until ChordShape.STRINGS) {
            drawLine(PickAndPenColours.subtleText, Offset(g.x(s), g.nutY), Offset(g.x(s), g.bottom), 3.4f - s * 0.4f)
        }
        val nutHeight = if (baseFret == 1) 7f else 2f
        drawRect(Color.White, Offset(g.x(0).coerceAtMost(g.x(5)) - 2f, g.nutY - nutHeight + 1f), Size(kotlin.math.abs(g.x(5) - g.x(0)) + 4f, nutHeight))
        if (baseFret > 1) {
            // Written on the low-E side, so it sits where your eye starts reading the chart.
            val layout = measurer.measure("${baseFret}fr", TextStyle(color = PickAndPenColours.subtleText, fontSize = 11.sp, fontFamily = font))
            // Centred above the nut: with no open strings that space is free (× marks sit on the strings themselves).
            drawText(layout, topLeft = Offset(size.width / 2 - layout.size.width / 2, g.openY - layout.size.height / 2))
        }

        // Barres: a dashed outline around the dots one finger holds flat. The dots stay, since every note still sounds.
        shape.barres.filter { it.fret in baseFret until baseFret + FRETS }.forEach { barre ->
            val y = g.nutY + (barre.fret - baseFret + 0.5f) * g.fretGap
            val left = minOf(g.x(barre.firstString), g.x(barre.lastString)) - dotR - 6f
            val right = maxOf(g.x(barre.firstString), g.x(barre.lastString)) + dotR + 6f
            val half = dotR + 6f
            drawRoundRect(
                Color.White.copy(alpha = 0.85f), Offset(left, y - half), Size(right - left, half * 2),
                CornerRadius(half, half), style = Stroke(3f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(9f, 6f))),
            )
        }

        // Muted strings.
        shape.frets.forEachIndexed { s, fret ->
            if (fret == null) text(measurer, "×", Offset(g.x(s), g.openY), PickAndPenColours.subtleText, 15f, font)
        }
        // Open strings and fingered notes.
        shape.sounding.forEach { note ->
            val l = label(note)
            val colour = if (l == null) PickAndPenColours.hiddenNote else note.interval.colour
            val centre = if (note.fret == 0) Offset(g.x(note.string), g.openY) else Offset(g.x(note.string), g.nutY + (note.fret - baseFret + 0.5f) * g.fretGap)
            if (note.fret == 0) {
                val r = dotR * 0.78f
                drawCircle(PickAndPenColours.backdropBottom, r, centre)
                drawCircle(colour, r, centre, style = Stroke(4f))
                if (!l.isNullOrEmpty()) text(measurer, l, centre, colour, 10f, font)
            } else {
                drawCircle(colour, dotR, centre)
                if (!l.isNullOrEmpty()) text(measurer, l, centre, if (l == "?") Color.White else note.interval.onColour, 13f, font)
            }
            if (note.string in flagged) drawCircle(PickAndPenColours.flatSeventh, dotR + 6f, centre, style = Stroke(4f))
            if (note.string in ringed) {
                drawCircle(Color.White, dotR + 7f, centre, style = Stroke(3f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))))
            }
        }

        // String names under the chart, so the mirroring is obvious.
        ChordShape.STRING_NAMES_LOW_FIRST.forEachIndexed { s, name ->
            text(measurer, name, Offset(g.x(s), g.bottom + g.stringGap * 0.45f), PickAndPenColours.subtleText, 11f, font)
        }
    }
}

private const val FRETS = 4

/** Where things go on the canvas. Laid out right-handed; [x] does the left-handed flip. */
private class Geometry(val size: Size, val leftHanded: Boolean) {
    val stringGap = size.width / 6.8f
    val left = stringGap * 1.1f
    val openY = stringGap * 0.45f
    val nutY = stringGap * 1.05f
    val bottom = size.height - stringGap * 0.8f
    val fretGap = (bottom - nutY) / FRETS

    /** The one place left-handed flipping happens. */
    fun x(string: Int): Float {
        val rightHanded = left + string * stringGap
        return if (leftHanded) size.width - rightHanded else rightHanded
    }
}

private fun DrawScope.text(measurer: TextMeasurer, text: String, centre: Offset, colour: Color, sizeSp: Float, font: androidx.compose.ui.text.font.FontFamily?) {
    val layout = measurer.measure(text, TextStyle(color = colour, fontSize = sizeSp.sp, fontWeight = FontWeight.Bold, fontFamily = font))
    drawText(layout, topLeft = centre - Offset(layout.size.width / 2f, layout.size.height / 2f))
}
