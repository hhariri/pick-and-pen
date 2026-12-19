package com.hadihariri.pickandpen.ui.learn

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hadihariri.pickandpen.learn.Tuning
import com.hadihariri.pickandpen.ui.PickAndPenColours

/** A dot on the neck. [ghost] draws a dashed empty ring instead, for "this is where it would be". */
data class NeckDot(
    val string: Int,
    val fret: Int,
    val label: String,
    val colour: Color,
    val textColour: Color = Color.White,
    val ghost: Boolean = false,
)

/** A curved arrow along one string, labelled with a distance such as "4 frets". */
data class NeckArc(val string: Int, val fromFret: Int, val toFret: Int, val label: String)

/** A dashed line between two spots on different strings, to show they're the same note. */
data class NeckLink(val fromString: Int, val fromFret: Int, val toString: Int, val toFret: Int)

/**
 * A stretch of guitar neck seen from above, used in the lessons. Strings are low E first (0) to high e (5),
 * drawn with the highest string at the top, the way you see them looking down at the guitar.
 *
 * Right-handed: the nut is on the left and "toward the body" is to the right.
 * Left-handed: everything is mirrored, nut on the right. Like the Play step and the chord charts, it's laid
 * out right-handed and flipped in one place, [x]. That's also why the lessons say "toward the body" or
 * "toward the nut", never left or right.
 *
 * @param strings which strings to show, low first, e.g. listOf(0) for just the low E, or 0..5 for all six.
 * @param onTap (string, fret) when a spot is tapped. Fret 0 is the open string, just past the nut.
 */
@Composable
fun NeckView(
    strings: List<Int>,
    frets: Int,
    dots: List<NeckDot>,
    leftHanded: Boolean,
    modifier: Modifier = Modifier,
    arcs: List<NeckArc> = emptyList(),
    links: List<NeckLink> = emptyList(),
    onTap: ((string: Int, fret: Int) -> Unit)? = null,
) {
    val measurer = rememberTextMeasurer()
    val font = MaterialTheme.typography.labelLarge.fontFamily
    // Height: room for arcs above, a row per string, and fret numbers below.
    val height = (if (arcs.isNotEmpty()) 44 else 18).dp + (30 * (strings.size - 1)).dp + 34.dp
    val tapModifier = if (onTap == null) Modifier else Modifier.pointerInput(leftHanded, strings, frets) {
        detectTapGestures { tap ->
            val g = NeckGeometry(Size(size.width.toFloat(), size.height.toFloat()), strings.size, frets, leftHanded, arcs.isNotEmpty(), density)
            val row = ((tap.y - g.top) / g.rowGap + 0.5f).toInt().coerceIn(0, strings.lastIndex)
            onTap(strings[strings.lastIndex - row], g.fretAt(tap.x))
        }
    }
    Canvas(
        modifier.fillMaxWidth().height(height).then(tapModifier)
            .semantics { contentDescription = "Guitar neck, ${strings.size} strings, frets 0 to $frets" + if (leftHanded) ", left-handed" else "" },
    ) {
        val g = NeckGeometry(size, strings.size, frets, leftHanded, arcs.isNotEmpty(), density)
        val px = density
        fun rowOf(string: Int) = strings.lastIndex - strings.indexOf(string)
        fun y(string: Int) = g.top + rowOf(string) * g.rowGap

        // Inlay dots, frets, strings, nut.
        val midY = g.top + (strings.size - 1) * g.rowGap / 2
        for (f in listOf(3, 5, 7, 9, 12, 15)) if (f <= frets && strings.size > 1) drawCircle(PickAndPenColours.faint, 2.5f * px, Offset(g.fretCentre(f), midY))
        for (f in 1..frets) drawLine(PickAndPenColours.glassBorder, Offset(g.fretLine(f), g.top - 6 * px), Offset(g.fretLine(f), g.bottom + 6 * px), px)
        strings.forEach { s ->
            drawLine(PickAndPenColours.subtleText, Offset(g.x(0f), y(s)), Offset(g.x(g.neckLength), y(s)), (0.8f + (5 - s) * 0.2f) * px)
            val name = measurer.measure(Tuning.NAMES[s], TextStyle(color = PickAndPenColours.subtleText, fontSize = 11.sp, fontFamily = font))
            val nx = if (leftHanded) size.width - name.size.width - 2 * px else 2 * px
            drawText(name, topLeft = Offset(nx, y(s) - name.size.height / 2))
        }
        drawLine(Color.White, Offset(g.fretLine(0), g.top - 8 * px), Offset(g.fretLine(0), g.bottom + 8 * px), 3 * px)

        // Fret numbers along the bottom.
        for (f in listOf(1, 3, 5, 7, 9, 12, 15)) if (f <= frets) {
            val t = measurer.measure("$f", TextStyle(color = PickAndPenColours.disabledText, fontSize = 10.sp, fontFamily = font))
            drawText(t, topLeft = Offset(g.fretCentre(f) - t.size.width / 2, g.bottom + 10 * px))
        }

        links.forEach { l ->
            drawLine(PickAndPenColours.root, Offset(g.fretCentre(l.fromFret), y(l.fromString)), Offset(g.fretCentre(l.toFret), y(l.toString)), 1.5f * px,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(5 * px, 4 * px)))
        }
        arcs.forEach { a ->
            val x1 = g.fretCentre(a.fromFret); val x2 = g.fretCentre(a.toFret); val yy = y(a.string) - 15 * px
            val path = Path().apply { moveTo(x1, yy); quadraticTo((x1 + x2) / 2, yy - 20 * px, x2, yy) }
            drawPath(path, PickAndPenColours.root, style = Stroke(1.5f * px))
            val t = measurer.measure(a.label, TextStyle(color = PickAndPenColours.root, fontSize = 12.sp, fontWeight = FontWeight.Bold, fontFamily = font))
            drawText(t, topLeft = Offset((x1 + x2) / 2 - t.size.width / 2, yy - 30 * px))
        }

        val r = (g.fretWidth * 0.42f).let { if (strings.size > 1) it.coerceAtMost(g.rowGap * 0.48f) else it }.coerceAtMost(13 * px)
        dots.forEach { d ->
            val c = Offset(g.fretCentre(d.fret), y(d.string))
            if (d.ghost) {
                drawCircle(Color.White.copy(alpha = 0.6f), r, c, style = Stroke(1.5f * px, pathEffect = PathEffect.dashPathEffect(floatArrayOf(3 * px, 3 * px))))
            } else if (d.fret == 0) {
                drawCircle(PickAndPenColours.backdropBottom, r * 0.9f, c)
                drawCircle(d.colour, r * 0.9f, c, style = Stroke(2 * px))
            } else {
                drawCircle(d.colour, r, c)
            }
            if (d.label.isNotEmpty() && !d.ghost) {
                val size = if (d.label.length > 2) 9f else 11f
                val t = measurer.measure(d.label, TextStyle(color = if (d.fret == 0) d.colour else d.textColour, fontSize = size.sp, fontWeight = FontWeight.Bold, fontFamily = font))
                drawText(t, topLeft = c - Offset(t.size.width / 2f, t.size.height / 2f))
            }
        }
    }
}

/** Where things go. Positions are measured from the nut; [x] does the left-handed flip. */
private class NeckGeometry(val size: Size, rows: Int, val frets: Int, val leftHanded: Boolean, hasArcs: Boolean, px: Float) {
    private val nameSpace = 16 * px
    private val openSpace = 22 * px
    val neckLength = size.width - nameSpace - openSpace - 6 * px
    val fretWidth = neckLength / frets
    val top = (if (hasArcs) 44 else 18) * px
    val rowGap = if (rows > 1) (size.height - top - 34 * px) / (rows - 1) else 0f
    val bottom = top + rowGap * (rows - 1)

    /** Distance [d] from the nut, as an x on screen. */
    fun x(d: Float): Float {
        val rightHanded = nameSpace + openSpace + d
        return if (leftHanded) size.width - rightHanded else rightHanded
    }
    fun fretLine(f: Int) = x(f * fretWidth)
    fun fretCentre(f: Int) = if (f == 0) x(-openSpace / 2) else x((f - 0.5f) * fretWidth)

    fun fretAt(screenX: Float): Int {
        val fromNut = if (leftHanded) size.width - screenX - nameSpace - openSpace else screenX - nameSpace - openSpace
        return if (fromNut < 0) 0 else (fromNut / fretWidth).toInt().plus(1).coerceIn(1, frets)
    }
}
