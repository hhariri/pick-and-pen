package com.hadihariri.pickandpen.ui.flow

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.hadihariri.pickandpen.song.Feel
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * A little line drawing for each feel: a teardrop, a bent note, a sun, mountains.
 * All coordinates are fractions of the icon's size (s), so it scales to any size.
 */
fun DrawScope.drawFeelIcon(feel: Feel, colour: Color) {
    val s = size.minDimension
    val line = Stroke(width = s * 0.08f, cap = StrokeCap.Round, join = StrokeJoin.Round)

    when (feel) {
        Feel.SAD -> drawPath(
            Path().apply {
                moveTo(s * .5f, s * .1f)
                cubicTo(s * .5f, s * .1f, s * .15f, s * .5f, s * .15f, s * .65f)
                cubicTo(s * .15f, s * .9f, s * .85f, s * .9f, s * .85f, s * .65f)
                cubicTo(s * .85f, s * .5f, s * .5f, s * .1f, s * .5f, s * .1f)
                close()
            },
            colour,
            style = line,
        )

        Feel.BLUESY -> {
            drawCircle(colour, s * .14f, Offset(s * .3f, s * .75f))
            drawLine(colour, Offset(s * .44f, s * .75f), Offset(s * .44f, s * .15f), line.width, StrokeCap.Round)
            // The flag curls up: a bent note.
            drawPath(Path().apply { moveTo(s * .44f, s * .15f); quadraticTo(s * .7f, s * .2f, s * .85f, s * .42f) }, colour, style = line)
        }

        Feel.UPLIFTING -> {
            drawCircle(colour, s * .18f, center, style = line)
            for (i in 0 until 8) {
                val a = i * PI / 4
                fun at(r: Float) = center + Offset((cos(a) * s * r).toFloat(), (sin(a) * s * r).toFloat())
                drawLine(colour, at(.32f), at(.45f), line.width, StrokeCap.Round)
            }
        }

        Feel.EPIC -> drawPath(
            Path().apply {
                moveTo(s * .05f, s * .85f)
                lineTo(s * .38f, s * .25f)
                lineTo(s * .55f, s * .55f)
                lineTo(s * .68f, s * .38f)
                lineTo(s * .95f, s * .85f)
                close()
            },
            colour,
            style = line,
        )
    }
}
