package com.hadihariri.pickandpen.ui.circle

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import com.hadihariri.pickandpen.theory.CircleOfFifths
import com.hadihariri.pickandpen.theory.Key
import com.hadihariri.pickandpen.theory.Mode
import com.hadihariri.pickandpen.theory.diatonicChords
import com.hadihariri.pickandpen.ui.PickAndPenColours
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

// How the wheel is split, as fractions of its radius.
private const val OUTER = 1.0f   // edge of the major ring
private const val MIDDLE = 0.66f // border between the major and minor rings
private const val INNER = 0.38f  // edge of the minor ring; inside is the centre label

private const val SLICE_DEGREES = 30f

/**
 * The circle of fifths, drawn by hand on a Canvas.
 *
 * Outer ring: major keys. Inner ring: their relative minors.
 * Slices that hold a chord from [selectedKey] are lit up and labelled with their Roman numeral.
 * Tap a slice to pick that key.
 */
@Composable
fun CircleOfFifthsWheel(
    selectedKey: Key,
    onKeySelected: (Key) -> Unit,
    modifier: Modifier = Modifier,
    /** Chords to ring in white, as (root pitch class, is minor). Used to show the chords a song uses. */
    marked: Set<Pair<Int, Boolean>> = emptySet(),
) {
    val textMeasurer = rememberTextMeasurer()

    // Numeral for every chord of the selected key, looked up by chord symbol (e.g. "Bm" -> "vi").
    val numeralBySymbol = selectedKey.diatonicChords().associate { it.chord.symbol to it.numeral }

    Canvas(
        modifier = modifier
            .aspectRatio(1f)
            // pointerInput restarts its block when the key passed in changes.
            // Passing Unit means "set this up once", which is fine because we only read the size.
            .pointerInput(Unit) {
                detectTapGestures { tap ->
                    hitTest(tap, Size(size.width.toFloat(), size.height.toFloat()))?.let(onKeySelected)
                }
            },
    ) {
        val radius = size.minDimension / 2f

        for (position in 0 until 12) {
            val major = CircleOfFifths.keyAt(position, Mode.MAJOR)
            val minor = CircleOfFifths.keyAt(position, Mode.MINOR)
            val majorSymbol = major.tonic.name
            val minorSymbol = minor.tonic.name + "m"

            drawSlice(
                position = position,
                from = MIDDLE * radius,
                to = OUTER * radius,
                fill = sliceColour(major == selectedKey, numeralBySymbol[majorSymbol] != null, isMajorRing = true),
            )
            drawSlice(
                position = position,
                from = INNER * radius,
                to = MIDDLE * radius,
                fill = sliceColour(minor == selectedKey, numeralBySymbol[minorSymbol] != null, isMajorRing = false),
            )

            drawLabel(textMeasurer, majorSymbol, numeralBySymbol[majorSymbol], position, (OUTER + MIDDLE) / 2 * radius, big = true)
            drawLabel(textMeasurer, minorSymbol, numeralBySymbol[minorSymbol], position, (MIDDLE + INNER) / 2 * radius, big = false)
        }

        // Thin lines between slices and rings, so each slice reads as its own button.
        for (ringRadius in listOf(INNER, MIDDLE, OUTER)) {
            drawCircle(PickAndPenColours.backdropBottom, ringRadius * radius, style = Stroke(width = 3f))
        }
        for (position in 0 until 12) {
            val angle = sliceStartAngle(position)
            drawLine(
                PickAndPenColours.backdropBottom,
                start = center + polar(INNER * radius, angle),
                end = center + polar(OUTER * radius, angle),
                strokeWidth = 3f,
            )
        }

        // A white ring round each marked chord's label.
        for (position in 0 until 12) {
            val ringAt = { mode: Mode, distance: Float, size: Float ->
                val key = CircleOfFifths.keyAt(position, mode)
                if ((key.tonic.pitchClass to (mode == Mode.MINOR)) in marked) {
                    drawCircle(
                        Color.White, size * radius,
                        center + polar(distance * radius, -90f + position * SLICE_DEGREES),
                        style = Stroke(width = 2.5f * density),
                    )
                }
            }
            ringAt(Mode.MAJOR, (OUTER + MIDDLE) / 2, 0.135f)
            ringAt(Mode.MINOR, (MIDDLE + INNER) / 2, 0.1f)
        }

        drawCentre(textMeasurer, selectedKey, INNER * radius)
    }
}

private fun sliceColour(isTonic: Boolean, inKey: Boolean, isMajorRing: Boolean): Color = when {
    isTonic -> PickAndPenColours.tonic
    inKey -> PickAndPenColours.inKey
    isMajorRing -> PickAndPenColours.majorRing
    else -> PickAndPenColours.minorRing
}

/** Angle in degrees where a slice starts. 0° points right, so we shift by -90° to put C at the top. */
private fun sliceStartAngle(position: Int) = -90f + position * SLICE_DEGREES - SLICE_DEGREES / 2

private fun polar(radius: Float, degrees: Float): Offset {
    val radians = degrees * PI.toFloat() / 180f
    return Offset(radius * cos(radians), radius * sin(radians))
}

/** A ring segment: draw a fat arc whose stroke width is the ring's thickness. */
private fun DrawScope.drawSlice(position: Int, from: Float, to: Float, fill: Color) {
    val thickness = to - from
    val mid = (from + to) / 2
    drawArc(
        color = fill,
        startAngle = sliceStartAngle(position),
        sweepAngle = SLICE_DEGREES,
        useCenter = false,
        topLeft = center - Offset(mid, mid),
        size = Size(mid * 2, mid * 2),
        style = Stroke(width = thickness),
    )
}

private fun DrawScope.drawLabel(
    textMeasurer: TextMeasurer,
    symbol: String,
    numeral: String?,
    position: Int,
    distance: Float,
    big: Boolean,
) {
    val text = if (numeral != null) "$symbol\n$numeral" else symbol
    val isTonic = numeral == "I" || numeral == "i"
    val layout = textMeasurer.measure(
        text = text,
        style = TextStyle(
            color = when {
                isTonic -> PickAndPenColours.onTonic
                numeral != null -> PickAndPenColours.onInKey
                else -> PickAndPenColours.text
            },
            fontSize = if (big) 18.sp else 13.sp,
            fontWeight = if (numeral != null) FontWeight.Bold else FontWeight.Normal,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            lineHeight = if (big) 18.sp else 14.sp,
        ),
    )
    val anchor = center + polar(distance, -90f + position * SLICE_DEGREES)
    drawText(layout, topLeft = anchor - Offset(layout.size.width / 2f, layout.size.height / 2f))
}

private fun DrawScope.drawCentre(textMeasurer: TextMeasurer, key: Key, radius: Float) {
    drawCircle(PickAndPenColours.centre, radius - 2f)
    val sig = key.signature
    val signature = when {
        sig > 0 -> "$sig sharp${if (sig > 1) "s" else ""}"
        sig < 0 -> "${-sig} flat${if (sig < -1) "s" else ""}"
        else -> "no sharps\nor flats"
    }
    val layout = textMeasurer.measure(
        text = "${key.tonic.name}${if (key.mode == Mode.MINOR) "m" else ""}\n$signature",
        style = TextStyle(
            color = PickAndPenColours.text,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        ),
    )
    drawText(layout, topLeft = center - Offset(layout.size.width / 2f, layout.size.height / 2f))
}

/**
 * Turns a tap position into a key, or null if the tap missed the rings.
 * This is the reverse of drawing: from x/y we get a distance (which ring) and an angle (which slice).
 */
internal fun hitTest(tap: Offset, size: Size): Key? {
    val radius = size.minDimension / 2f
    val dx = tap.x - size.width / 2f
    val dy = tap.y - size.height / 2f
    val distance = hypot(dx, dy) / radius

    val mode = when (distance) {
        in MIDDLE..OUTER -> Mode.MAJOR
        in INNER..MIDDLE -> Mode.MINOR
        else -> return null
    }

    // atan2 gives the angle with 0° pointing right. Add 90° so 0° points up, where C is.
    val degrees = (atan2(dy, dx) * 180f / PI.toFloat() + 90f).mod(360f)
    val position = (degrees / SLICE_DEGREES).roundToInt().mod(12)
    return CircleOfFifths.keyAt(position, mode)
}
