package io.github.domicc.lara.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

// Two faces, both the phone's own; nothing is bundled. The dashboard is set in exactly these,
// because the browser on the phone resolves "sans-serif" and "monospace" to them.
//
// The monospace face (Droid Sans Mono) exists in ONE weight. Never ask for medium or bold in it:
// Android would smear the regular weight. Emphasis in mono is colour or size.
// It also has no arrows, check marks, crosses, warning signs or triangles: use words, or the
// drawn marks of the kit.
//
// The sizes are the dashboard's, lifted to what can be read at arm's length: nothing is below
// 12 sp. Small type grew by about 1.4, display type by about 1.2.

private val Sans = FontFamily.Default
private val Mono = FontFamily.Monospace

/**
 * Every style centres its glyphs in its line height and trims nothing, also not on the first
 * and the last line. Compose's default trims there, and a column of texts then stands closer
 * together than its line heights say.
 */
private val Centred = LineHeightStyle(
    alignment = LineHeightStyle.Alignment.Center,
    trim = LineHeightStyle.Trim.None,
)

private fun sans(weight: Int, size: Int, line: Int, tracking: Double = 0.0) = TextStyle(
    fontFamily = Sans,
    fontWeight = FontWeight(weight),
    fontSize = size.sp,
    lineHeight = line.sp,
    letterSpacing = tracking.em,
    lineHeightStyle = Centred,
)

private fun mono(size: Int, line: Int, tracking: Double = 0.0) = TextStyle(
    fontFamily = Mono,
    fontWeight = FontWeight.Normal,
    fontSize = size.sp,
    lineHeight = line.sp,
    letterSpacing = tracking.em,
    lineHeightStyle = Centred,
)

internal val LaraTypography = Typography(
    // the sentence on the start screen: "Lara hört zu."
    displayLarge = sans(400, 48, 48, -0.05),
    // the one big figure of a group: the step of the volume. Regular, not light: light thins out in sunlight.
    displayMedium = sans(400, 40, 44, -0.04),
    // figures at a glance, in the accent colour
    displaySmall = sans(400, 32, 36),
    // the heading of a screen
    headlineLarge = sans(500, 30, 34, -0.03),
    // the sentence on the stage; the heading of a screen whose title has a very long word
    headlineMedium = sans(500, 26, 30, -0.03),
    // the title of a dialog
    headlineSmall = sans(500, 22, 28, -0.02),
    titleLarge = sans(500, 20, 26),
    // the title of a row
    titleMedium = sans(400, 17, 24),
    titleSmall = sans(500, 14, 20),
    bodyLarge = sans(400, 16, 24),
    // running text and the labels of read-only rows, in onSurfaceVariant
    bodyMedium = sans(400, 14, 22),
    bodySmall = sans(400, 12, 18),
    // labels of buttons, sentence case
    labelLarge = mono(15, 20),
    // labels of chips and segments
    labelMedium = mono(13, 18),
    // group labels, in capitals
    labelSmall = mono(12, 16, 0.08),
)

/** The styles of the dashboard that Material's fifteen names have no place for. */
object LaraType {
    /** "02 / INS HÖRGERÄT": capitals, in the eyebrow colour. Also the number of a menu item. */
    val eyebrow = mono(12, 16, 0.18)

    /** The quieter line of capitals under or beside an eyebrow, in dim mint. */
    val subEyebrow = mono(12, 16, 0.13)

    /** The note at the right of an eyebrow, in capitals. */
    val note = mono(12, 16, 0.14)

    /** Capitals that label a group or a state ("ZUSTAND", "BEREIT"). The same as `labelSmall`. */
    val label = mono(12, 16, 0.08)

    /** Notes, journal lines, answer lines. */
    val monoBody = mono(13, 22)

    /** A value on the right of a row. */
    val monoValue = mono(15, 20)

    /** One time or identifier per screen, in the accent colour: the time on the stage. */
    val monoDisplay = mono(26, 30)

    /** The "L" in its box. */
    val monogram = mono(24, 24)

    /** "LARA", widely spaced. */
    val wordmark = sans(500, 22, 26, 0.30)

    /** The heading of the red block, in capitals. */
    val alertHeading = sans(500, 32, 36, -0.05)

    /** The lead sentence of the red block. */
    val alertLead = sans(400, 17, 24)
}
