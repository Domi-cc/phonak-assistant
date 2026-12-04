package io.github.domicc.lara.ui.kit

import android.provider.Settings
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.IntrinsicMeasurable
import androidx.compose.ui.layout.IntrinsicMeasureScope
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * A line of tracked capitals, the dashboard's way of labelling things. Capitals are made
 * here, with German rules (ß becomes SS, as on the dashboard); callers pass the text as it
 * would be written in a sentence, and that is also what a screen reader gets.
 *
 * A text with middle dots in it ("Termin · Beginn 14:30") is a [DotLine]: it breaks only at
 * its dots.
 *
 * @param spoken false for capitals that only repeat what the control around them already says
 * @param heading a screen reader may jump to this line as to a heading
 */
@Composable
internal fun Caps(
    text: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    textAlign: TextAlign = TextAlign.Start,
    maxLines: Int = Int.MAX_VALUE,
    spoken: Boolean = true,
    heading: Boolean = false,
) {
    if (Dot in text) {
        DotLine(text, style, color, modifier, capitals = true, textAlign = textAlign, maxLines = maxLines, spoken = spoken)
        return
    }
    Text(
        text = text.glueUnits().uppercase(Locale.GERMAN),
        modifier = modifier
            .trimTracking(style)
            .clearAndSetSemantics {
                if (spoken) this.text = AnnotatedString(text)
                if (heading) heading()
            },
        color = color,
        style = style,
        textAlign = textAlign,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
    )
}

/**
 * The line or two of explanation under the title of a row. Written as parts joined by " · "
 * ("ein Druck öffnet eine Sitzung · aus = stiller Modus: …") it breaks between the parts
 * first, like every such line; a part that is longer than a line wraps inside itself.
 */
@Composable
internal fun Detail(text: String, modifier: Modifier = Modifier, color: Color = MaterialTheme.colorScheme.onSurfaceVariant) {
    val style = MaterialTheme.typography.bodyMedium
    if (Dot in text) DotLine(text, style, color, modifier) else Text(text, modifier = modifier, color = color, style = style)
}

/** What stands between the parts of a line: a middle dot with a space on each side. */
internal const val Dot = " · "

/** A number and the short unit after it ("30 s", "21 min", "25,4 MB") stay on one line. */
internal fun String.glueUnits(): String = replace(UnitGap, "\u00A0")

private val UnitGap = Regex("(?<=\\d) (?=\\p{L}{1,3}(?!\\p{L}))")

/**
 * A line of parts with a middle dot between them ("Termin · Beginn 14:30 · Kalender Verein").
 * It breaks only between two parts, and a dot is drawn only between two parts that stand on
 * the same line: no line ends or begins with a dot. A part that is longer than a whole line
 * wraps inside itself, at its spaces.
 *
 * @param text the parts, joined by [Dot]
 * @param capitals shown in tracked capitals, as [Caps] does
 * @param maxLines parts that find no room in that many lines are left out, the last first;
 * a screen reader still gets all of them
 */
@Composable
internal fun DotLine(
    text: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    capitals: Boolean = false,
    textAlign: TextAlign = TextAlign.Start,
    maxLines: Int = Int.MAX_VALUE,
    spoken: Boolean = true,
) {
    val parts = remember(text) { text.split(Dot).map { it.trim() }.filter { it.isNotEmpty() } }
    DotLine(
        parts.map { AnnotatedString(if (capitals) it.glueUnits().uppercase(Locale.GERMAN) else it.glueUnits()) },
        style,
        color,
        modifier.clearAndSetSemantics { if (spoken) this.text = AnnotatedString(parts.joinToString(", ")) },
        trim = capitals,
        textAlign = textAlign,
        maxLines = maxLines,
    )
}

/**
 * The same for parts that bring their own colours. Says nothing to a screen reader by itself:
 * the caller sets the semantics of the line it belongs to.
 *
 * @param trim the parts are tracked capitals: the letter-space after their last letter is cut
 */
@Composable
internal fun DotLine(
    parts: List<AnnotatedString>,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    trim: Boolean = false,
    textAlign: TextAlign = TextAlign.Start,
    maxLines: Int = Int.MAX_VALUE,
) {
    val lineHeight = with(LocalDensity.current) { style.lineHeight.roundToPx() }
    Layout(
        content = {
            for (part in parts) {
                Text(
                    part,
                    modifier = if (trim) Modifier.trimTracking(style) else Modifier,
                    color = color,
                    style = style,
                    textAlign = textAlign,
                    maxLines = maxLines,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            repeat((parts.size - 1).coerceAtLeast(0)) {
                Text(Dot, color = color, style = style, maxLines = 1, softWrap = false)
            }
        },
        modifier = modifier,
        measurePolicy = remember(parts.size, textAlign, maxLines, lineHeight) {
            DotLinePolicy(parts.size, textAlign, maxLines, lineHeight)
        },
    )
}

private class DotLinePolicy(
    private val count: Int,
    private val textAlign: TextAlign,
    private val maxLines: Int,
    private val lineHeight: Int,
) : MeasurePolicy {

    override fun MeasureScope.measure(measurables: List<Measurable>, constraints: Constraints): MeasureResult {
        val widest = if (constraints.hasBoundedWidth) constraints.maxWidth else Constraints.Infinity
        val dotWidth = measurables.getOrNull(count)?.maxIntrinsicWidth(Constraints.Infinity) ?: 0

        // lines of parts; a part longer than a line stands alone and wraps inside itself
        class Line(val parts: MutableList<Placeable> = mutableListOf(), var width: Int = 0, var height: Int = 0, var rows: Int = 1)
        val lines = mutableListOf<Line>()
        var rows = 0
        for (index in 0 until count) {
            val natural = measurables[index].maxIntrinsicWidth(Constraints.Infinity)
            val current = lines.lastOrNull()
            val fitsBeside = current != null && current.rows == 1 && current.width + dotWidth + natural <= widest
            if (fitsBeside) {
                val part = measurables[index].measure(Constraints())
                current.parts += part
                current.width += dotWidth + part.width
                current.height = max(current.height, part.height)
            } else {
                if (rows >= maxLines) break
                val part = measurables[index].measure(Constraints(maxWidth = widest))
                // how many of the allowed lines this part took for itself
                val took = if (lineHeight > 0) max(1, (part.height + lineHeight / 2) / lineHeight) else 1
                lines += Line(mutableListOf(part), part.width, part.height, took)
                rows += took
            }
        }
        val dots = (count until measurables.size).map { measurables[it].measure(Constraints()) }

        val contentWidth = lines.maxOfOrNull { it.width } ?: 0
        val width = contentWidth.coerceAtLeast(constraints.minWidth)
        val height = lines.sumOf { it.height }
        return layout(width, max(height, constraints.minHeight)) {
            var y = 0
            var dot = 0
            for (line in lines) {
                var x = when (textAlign) {
                    TextAlign.End, TextAlign.Right -> width - line.width
                    TextAlign.Center -> (width - line.width) / 2
                    else -> 0
                }
                line.parts.forEachIndexed { index, part ->
                    if (index > 0) {
                        dots[dot++].place(x, y + (line.height - dots[0].height) / 2)
                        x += dotWidth
                    }
                    part.place(x, y + (line.height - part.height) / 2)
                    x += part.width
                }
                y += line.height
            }
        }
    }

    /** All parts on one line. */
    override fun IntrinsicMeasureScope.maxIntrinsicWidth(measurables: List<IntrinsicMeasurable>, height: Int): Int {
        val parts = measurables.take(count).sumOf { it.maxIntrinsicWidth(Constraints.Infinity) }
        val dots = measurables.drop(count).sumOf { it.maxIntrinsicWidth(Constraints.Infinity) }
        return parts + dots
    }

    /** The longest word of any part: narrower than that, a word would be broken. */
    override fun IntrinsicMeasureScope.minIntrinsicWidth(measurables: List<IntrinsicMeasurable>, height: Int): Int =
        measurables.take(count).maxOfOrNull { it.minIntrinsicWidth(Constraints.Infinity) } ?: 0

    override fun IntrinsicMeasureScope.minIntrinsicHeight(measurables: List<IntrinsicMeasurable>, width: Int): Int =
        flowHeight(measurables, width)

    override fun IntrinsicMeasureScope.maxIntrinsicHeight(measurables: List<IntrinsicMeasurable>, width: Int): Int =
        flowHeight(measurables, width)

    private fun flowHeight(measurables: List<IntrinsicMeasurable>, width: Int): Int {
        val dotWidth = measurables.getOrNull(count)?.maxIntrinsicWidth(Constraints.Infinity) ?: 0
        var height = 0
        var rows = 0
        var lineWidth = -1
        var lineRows = 1
        for (index in 0 until count) {
            val natural = measurables[index].maxIntrinsicWidth(Constraints.Infinity)
            if (lineWidth >= 0 && lineRows == 1 && lineWidth + dotWidth + natural <= width) {
                lineWidth += dotWidth + natural
            } else {
                if (rows >= maxLines) break
                val partHeight = measurables[index].minIntrinsicHeight(width)
                lineRows = if (lineHeight > 0) max(1, (partHeight + lineHeight / 2) / lineHeight) else 1
                rows += lineRows
                height += partHeight
                lineWidth = natural.coerceAtMost(width)
            }
        }
        return height
    }
}

/**
 * Takes the empty space that letter-spacing adds after the last letter out of a text's width.
 * Without this a right-aligned line of tracked capitals ends short of the edge its neighbours
 * end at, and a centred one sits left of the centre.
 */
internal fun Modifier.trimTracking(style: TextStyle): Modifier = layout { measurable, constraints ->
    val spacing = style.letterSpacing
    val cut = if (spacing.isEm && spacing.value > 0f) (spacing.value * style.fontSize.toPx()).roundToInt() else 0
    if (cut == 0 || constraints.hasFixedWidth) {
        val placeable = measurable.measure(constraints)
        layout(placeable.width, placeable.height) { placeable.place(0, 0) }
    } else {
        // the text may use the room it gives back, or its last word would wrap one letter-space early
        val wider = if (constraints.hasBoundedWidth) constraints.copy(maxWidth = constraints.maxWidth + cut) else constraints
        val placeable = measurable.measure(wider)
        layout((placeable.width - cut).coerceAtLeast(0), placeable.height) { placeable.place(0, 0) }
    }
}

/**
 * Two things on one line, one at each end. When they do not fit side by side, the second
 * goes under the first: at a large font scale and on a narrow screen a pair that is cut off
 * or squeezed says less than a pair that takes two lines.
 *
 * @param endMayWrap the second may be squeezed into what the first leaves, as long as that is
 * at least a third of the width; otherwise it is never narrower than its text
 */
@Composable
internal fun Ends(
    modifier: Modifier = Modifier,
    gap: Dp = 16.dp,
    stackedGap: Dp = 4.dp,
    alignment: Alignment.Vertical = Alignment.CenterVertically,
    endMayWrap: Boolean = false,
    start: @Composable () -> Unit,
    end: @Composable () -> Unit,
) {
    Layout(content = { Box { start() }; Box { end() } }, modifier = modifier) { measurables, constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val bounded = constraints.hasBoundedWidth
        val startWidth = measurables[0].maxIntrinsicWidth(Constraints.Infinity)
        val endWidth = measurables[1].maxIntrinsicWidth(Constraints.Infinity)
        val gapPx = if (endWidth == 0) 0 else gap.roundToPx()
        val room = constraints.maxWidth - startWidth - gapPx
        val sideBySide = !bounded || endWidth <= room || (endMayWrap && room >= constraints.maxWidth / 3)
        if (sideBySide) {
            val first = measurables[0].measure(loose)
            val second = measurables[1].measure(if (bounded) loose.copy(maxWidth = room.coerceAtLeast(0)) else loose)
            val width = if (bounded) constraints.maxWidth else first.width + gapPx + second.width
            val height = max(max(first.height, second.height), constraints.minHeight)
            layout(width, height) {
                first.place(0, alignment.align(first.height, height))
                second.place(width - second.width, alignment.align(second.height, height))
            }
        } else {
            val first = measurables[0].measure(loose)
            val second = measurables[1].measure(loose)
            val between = stackedGap.roundToPx()
            val height = max(first.height + between + second.height, constraints.minHeight)
            layout(constraints.maxWidth, height) {
                val top = (height - first.height - between - second.height) / 2
                first.place(0, top)
                second.place(0, top + first.height + between)
            }
        }
    }
}

/**
 * Whether anything on the screen may move. False when animations are switched off in
 * Android's settings (the animator duration scale is 0): then a live state is shown by a fixed
 * drawing and by its words, and nothing pulses.
 *
 * The answer follows the setting while the app is open: Compose watches it for its own
 * animations, and this reads Compose's value.
 */
@Composable
fun motionEnabled(): Boolean {
    val watched = rememberCoroutineScope().coroutineContext[MotionDurationScale]
    if (watched != null) return watched.scaleFactor > 0f
    // not under a window's recomposer (a preview, a test): the setting as it is now
    val resolver = LocalContext.current.contentResolver
    return remember(resolver) {
        Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f
    }
}
