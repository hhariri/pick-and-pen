package com.hadihariri.sketchpad.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.hadihariri.sketchpad.resources.Res
import com.hadihariri.sketchpad.resources.space_grotesk
import com.hadihariri.sketchpad.song.Feel
import org.jetbrains.compose.resources.Font

/**
 * The "Stage" look: a deep navy-to-purple backdrop, frosted glass panels, and a bold gradient per feel.
 * Every colour lives here, so restyling the app is a one-file job.
 */
object SketchpadColours {
    val backdropTop = Color(0xFF0E1030)
    val backdropBottom = Color(0xFF241245)
    val backdrop = Brush.verticalGradient(listOf(backdropTop, backdropBottom))

    /** See-through white for panels and buttons, so the backdrop shows through ("glass"). */
    val glass = Color(0x1FFFFFFF)
    val glassBorder = Color(0x33FFFFFF)
    val faint = Color(0x26FFFFFF)

    val text = Color.White
    val subtleText = Color(0xB3FFFFFF)
    val disabledText = Color(0x59FFFFFF)

    /** Main buttons are solid white with dark text. */
    val accent = Color.White
    val onAccent = Color(0xFF15102E)

    // The circle of fifths.
    val tonic = Color(0xFFF7B24A)
    val onTonic = Color(0xFF241245)
    val inKey = Color(0xFF6A5AE0)
    val onInKey = Color.White
    val majorRing = Color(0x24FFFFFF)
    val minorRing = Color(0x14FFFFFF)
    val centre = Color(0xFF1A1440)
    val background = backdropBottom

    // Chord charts: every note's job gets its own colour, the same on every screen.
    val root = Color(0xFFF7B24A)
    val onRoot = Color(0xFF241245)
    val third = Color(0xFF2FA38A)
    val flatThird = Color(0xFF6A5AE0)
    val fifth = Color(0xFF2F6AB0)
    val flatSeventh = Color(0xFFC2304F)
    /** A note that isn't in the chord. */
    val wrongNote = Color(0xFF8A8499)
    /** A dot whose label is hidden, so its colour doesn't give the answer away. */
    val hiddenNote = Color(0xE6FFFFFF)
    val success = Color(0xFF2FA38A)
}

/** The colour for a note's job in a chord. UI-only, so it lives here rather than in Interval. */
val com.hadihariri.sketchpad.learn.Interval?.colour: Color
    get() = when (this) {
        com.hadihariri.sketchpad.learn.Interval.ROOT -> SketchpadColours.root
        com.hadihariri.sketchpad.learn.Interval.THIRD -> SketchpadColours.third
        com.hadihariri.sketchpad.learn.Interval.FLAT3 -> SketchpadColours.flatThird
        com.hadihariri.sketchpad.learn.Interval.FIFTH -> SketchpadColours.fifth
        com.hadihariri.sketchpad.learn.Interval.FLAT7 -> SketchpadColours.flatSeventh
        null -> SketchpadColours.wrongNote
    }

/** Text colour that reads on top of [colour]. */
val com.hadihariri.sketchpad.learn.Interval?.onColour: Color
    get() = if (this == com.hadihariri.sketchpad.learn.Interval.ROOT) SketchpadColours.onRoot else Color.White

/** Each feel's two gradient colours (bright, then deep). UI-only, so it lives here rather than in Feel. */
val Feel.gradient: List<Color>
    get() = when (this) {
        Feel.SAD -> listOf(Color(0xFF3F7CC4), Color(0xFF1B2A55))
        Feel.BLUESY -> listOf(Color(0xFF6A5AE0), Color(0xFF2A1F73))
        Feel.UPLIFTING -> listOf(Color(0xFFF7B24A), Color(0xFFE5603B))
        Feel.EPIC -> listOf(Color(0xFFD23A5A), Color(0xFF4A0E25))
    }

/** Space Grotesk: one variable font file that covers every weight we use. */
@Composable
private fun spaceGrotesk() = FontFamily(
    Font(Res.font.space_grotesk, FontWeight.Normal),
    Font(Res.font.space_grotesk, FontWeight.Medium),
    Font(Res.font.space_grotesk, FontWeight.SemiBold),
    Font(Res.font.space_grotesk, FontWeight.Bold),
)

@Composable
fun SketchpadTheme(content: @Composable () -> Unit) {
    val font = spaceGrotesk()
    val base = Typography()
    fun TextStyle.grotesk() = copy(fontFamily = font)

    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = SketchpadColours.accent,
            onPrimary = SketchpadColours.onAccent,
            background = SketchpadColours.backdropBottom,
            surface = SketchpadColours.centre,
            surfaceContainer = SketchpadColours.centre,
            onBackground = SketchpadColours.text,
            onSurface = SketchpadColours.text,
            onSurfaceVariant = SketchpadColours.subtleText,
            outline = SketchpadColours.glassBorder,
        ),
        typography = Typography(
            displaySmall = base.displaySmall.grotesk().copy(fontWeight = FontWeight.Bold, fontSize = 34.sp),
            headlineSmall = base.headlineSmall.grotesk().copy(fontWeight = FontWeight.Bold),
            titleLarge = base.titleLarge.grotesk().copy(fontWeight = FontWeight.Bold),
            titleMedium = base.titleMedium.grotesk().copy(fontWeight = FontWeight.Medium),
            bodyLarge = base.bodyLarge.grotesk(),
            bodyMedium = base.bodyMedium.grotesk().copy(fontSize = 15.sp, lineHeight = 21.sp),
            bodySmall = base.bodySmall.grotesk(),
            labelLarge = base.labelLarge.grotesk().copy(fontWeight = FontWeight.SemiBold, fontSize = 16.sp),
            labelMedium = base.labelMedium.grotesk(),
            labelSmall = base.labelSmall.grotesk().copy(fontWeight = FontWeight.SemiBold, fontSize = 11.sp, letterSpacing = 1.5.sp),
        ),
        content = content,
    )
}
