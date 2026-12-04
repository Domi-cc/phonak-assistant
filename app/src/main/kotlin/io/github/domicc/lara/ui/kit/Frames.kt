package io.github.domicc.lara.ui.kit

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.offset
import io.github.domicc.lara.ui.theme.LaraGrid
import io.github.domicc.lara.ui.theme.LaraTheme
import io.github.domicc.lara.ui.theme.LaraType
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * The ground every screen stands on: the surface colour, lifted a little at the top edge as
 * on the dashboard. Fills what it is given.
 */
@Composable
fun Ground(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val ground = MaterialTheme.colorScheme.surface
    val lift = LaraTheme.tokens.groundLift
    Box(
        // built once for a size and kept: nothing here changes from frame to frame
        modifier.drawWithCache {
            // a flat ellipse lying on the top edge: 130 % of the width, 46 % of the height
            val radius = size.height * 0.46f
            val centre = Offset(size.width / 2, 0f)
            val brush = Brush.radialGradient(0f to lift, 0.72f to lift.copy(alpha = 0f), center = centre, radius = radius)
            val wide = if (radius > 0f) size.width * 1.3f / radius else 1f
            onDrawBehind {
                drawRect(ground)
                scale(scaleX = wide, scaleY = 1f, pivot = centre) { drawCircle(brush, radius = radius, center = centre) }
            }
        },
        content = content,
    )
}

/** The three weights a 1 dp line has on the dashboard. */
enum class Rule {
    /** Between the groups of a section. */
    Standard,

    /** Under the top bar. */
    Strong,

    /** Closes the stage. */
    Bright,
}

/**
 * A 1 dp line across the content. It belongs to what follows it: 24 dp above, 16 dp below.
 * Decoration, not structure: at arm's length the spacing separates the groups, not the line.
 */
@Composable
fun Hairline(modifier: Modifier = Modifier, rule: Rule = Rule.Standard) {
    val tokens = LaraTheme.tokens
    val color = when (rule) {
        Rule.Standard -> tokens.hairline
        Rule.Strong -> tokens.hairlineStrong
        Rule.Bright -> tokens.hairlineBright
    }
    Box(modifier.fillMaxWidth().height(1.dp).background(color))
}

/**
 * A section of a screen, held by four corner brackets instead of a card: no fill, no border
 * between the corners. Above the content stand the eyebrow with the number of the place
 * ("02 / INS HÖRGERÄT", the same number the menu shows) and the heading.
 *
 * Stands on the grid: the caller puts it 16 dp from the screen's edges ([LaraGrid.margin]);
 * its content starts 8 dp further in. Content that has to reach the bracket line, like the
 * stage, uses [toBracketLine].
 *
 * One child may take the height the screen has left over: [takesSpare]. The frame itself
 * passes on what it is given, so on the start screen frame and stage both carry that mark.
 *
 * @param note a short remark at the right of the eyebrow, in capitals; goes under the eyebrow
 * when the two do not fit
 * @param hero the heading is the one large sentence of the start screen ("Lara hört zu")
 * @param stop ends the heading with a full stop in the colour of this tone; pass the heading
 * without it
 */
@Composable
fun BracketFrame(
    modifier: Modifier = Modifier,
    eyebrow: String? = null,
    heading: String? = null,
    note: String? = null,
    hero: Boolean = false,
    stop: Tone? = null,
    content: @Composable () -> Unit,
) {
    val tokens = LaraTheme.tokens
    val bracket = tokens.bracket
    Layout(
        content = {
            if (eyebrow != null) {
                Ends(
                    Modifier.fillMaxWidth(),
                    alignment = Alignment.Top,
                    endMayWrap = true,
                    start = { Caps(eyebrow, LaraType.eyebrow, tokens.eyebrow) },
                    end = {
                        if (note != null) {
                            // three lines: the build line of the start screen has three parts, and none of them may be left out
                            Caps(note, LaraType.note, MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.End, maxLines = 3)
                        }
                    },
                )
            }
            if (heading != null) {
                // The hero's line is as high as its type (48 on 48), tighter than the face is built.
                // Compose then keeps the face's own room above the first line, about 4 dp more.
                if (eyebrow != null) Spacer(Modifier.height(if (hero) 8.dp else 12.dp))
                FrameHeading(heading, hero = hero, stop = stop)
                Spacer(Modifier.height(if (hero) 12.dp else 20.dp))
            }
            content()
        },
        modifier = modifier
            .fillMaxWidth()
            .drawBehind { brackets(bracket) }
            .padding(horizontal = LaraGrid.inset, vertical = 20.dp),
        measurePolicy = SpareColumn,
    )
}

/**
 * The heading of a [BracketFrame] by itself, for a frame that lays out its head itself: a
 * page that leaves the heading out where the screen is too short for it ("Debug").
 *
 * @param hero the one large sentence of the start screen
 * @param stop ends the heading with a full stop in the colour of this tone
 */
@Composable
fun FrameHeading(text: String, modifier: Modifier = Modifier, hero: Boolean = false, stop: Tone? = null) {
    val style = if (hero) MaterialTheme.typography.displayLarge else MaterialTheme.typography.headlineLarge
    val stopColor = stop?.color()
    Text(
        buildAnnotatedString {
            append(text)
            if (stopColor != null) withStyle(SpanStyle(color = stopColor)) { append(".") }
        },
        modifier = modifier.semantics { heading() },
        color = MaterialTheme.colorScheme.onSurface,
        style = style.copy(lineBreak = LineBreak.Heading),
    )
}

/**
 * Marks the one part of a page that takes the height the screen has left over when
 * everything else is laid out. Understood by the page of a [LaraScaffold] and by a
 * [BracketFrame]. A page that is longer than the screen has nothing left over; then the part
 * keeps its own height and the page scrolls.
 *
 * Made for the [Stage]: on a tall screen it grows from its 300 dp towards a square, as on the
 * dashboard, instead of leaving the foot of the start screen empty.
 *
 * @param upToWidth the part grows to this many times its width at the most; what is then
 * still left over stays empty at the foot
 */
fun Modifier.takesSpare(upToWidth: Float = Float.POSITIVE_INFINITY): Modifier = layoutId(Spare(upToWidth))

private data class Spare(val upToWidth: Float)

/**
 * A column: its children under each other, each as wide as it likes up to the full width.
 * What the column is asked to be higher than its children need goes to the child marked with
 * [takesSpare], as a height it must at least have.
 */
internal val SpareColumn = MeasurePolicy { measurables, constraints ->
    val each = Constraints(maxWidth = constraints.maxWidth)
    val stretchy = measurables.indexOfFirst { it.layoutId is Spare }
    val placeables = arrayOfNulls<Placeable>(measurables.size)
    var used = 0
    measurables.forEachIndexed { index, measurable ->
        if (index != stretchy) placeables[index] = measurable.measure(each).also { used += it.height }
    }
    if (stretchy >= 0) {
        val mark = measurables[stretchy].layoutId as Spare
        val left = (constraints.minHeight - used).coerceAtLeast(0)
        val most = if (constraints.hasBoundedWidth && mark.upToWidth.isFinite()) (constraints.maxWidth * mark.upToWidth).roundToInt() else left
        placeables[stretchy] = measurables[stretchy].measure(each.copy(minHeight = min(left, most))).also { used += it.height }
    }
    val width = if (constraints.hasBoundedWidth) constraints.maxWidth else max(placeables.maxOfOrNull { it?.width ?: 0 } ?: 0, constraints.minWidth)
    layout(width, max(used, constraints.minHeight)) {
        var y = 0
        for (placeable in placeables) {
            placeable?.place(0, y)
            y += placeable?.height ?: 0
        }
    }
}

/** The four L-shapes: arms of 16 dp, lines of 1 dp, drawn just inside the bounds. */
private fun DrawScope.brackets(color: Color) {
    val arm = 16.dp.toPx()
    val line = 1.dp.toPx()
    val half = line / 2
    val right = size.width
    val bottom = size.height
    drawLine(color, Offset(0f, half), Offset(arm, half), line)
    drawLine(color, Offset(half, 0f), Offset(half, arm), line)
    drawLine(color, Offset(right - arm, half), Offset(right, half), line)
    drawLine(color, Offset(right - half, 0f), Offset(right - half, arm), line)
    drawLine(color, Offset(0f, bottom - half), Offset(arm, bottom - half), line)
    drawLine(color, Offset(half, bottom - arm), Offset(half, bottom), line)
    drawLine(color, Offset(right - arm, bottom - half), Offset(right, bottom - half), line)
    drawLine(color, Offset(right - half, bottom - arm), Offset(right - half, bottom), line)
}

/**
 * Lets content inside a [BracketFrame] reach out to the line the brackets stand on, 8 dp
 * beyond the text on both sides.
 */
fun Modifier.toBracketLine(by: Dp = LaraGrid.inset): Modifier = layout { measurable, constraints ->
    val extra = by.roundToPx()
    val placeable = measurable.measure(constraints.offset(horizontal = 2 * extra))
    layout((placeable.width - 2 * extra).coerceAtLeast(0), placeable.height) { placeable.place(-extra, 0) }
}

/**
 * The name of a group in tracked capitals ("ZUSTAND"), optionally with what the group amounts
 * to at the right ("2 von 3", "alles in Ordnung").
 */
@Composable
fun GroupLabel(text: String, modifier: Modifier = Modifier, note: String? = null, noteTone: Tone = Tone.Ok) {
    Ends(
        modifier.fillMaxWidth(),
        start = { Caps(text, LaraType.label, LaraTheme.tokens.textLabel, heading = true) },
        end = {
            if (note != null) {
                Text(note, color = noteTone.color(), style = MaterialTheme.typography.labelMedium)
            }
        },
    )
}

/**
 * A group inside a section, with the spacing of the grid: 24 dp, a hairline, 16 dp, the
 * label, 8 dp, then the rows.
 *
 * @param rule false for the first group under a heading that already ends in a line
 * @param above the room above the hairline; 16 dp on a screen that has to fit without scrolling
 */
@Composable
fun Group(
    label: String,
    modifier: Modifier = Modifier,
    note: String? = null,
    noteTone: Tone = Tone.Ok,
    rule: Boolean = true,
    above: Dp = 24.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier.fillMaxWidth()) {
        if (rule) {
            Spacer(Modifier.height(above))
            Hairline()
        }
        Spacer(Modifier.height(16.dp))
        GroupLabel(label, note = note, noteTone = noteTone)
        Spacer(Modifier.height(8.dp))
        content()
    }
}

/**
 * What a dialog looks like: a plain rectangle, one step lighter than the ground, with a 1 dp
 * outline. Only the frame: the caller puts it into `androidx.compose.ui.window.Dialog` and
 * fills it with rows and at most one filled button.
 *
 * @param text one or two sentences under the title that say what the choice means
 */
@Composable
fun DialogFrame(
    title: String,
    modifier: Modifier = Modifier,
    text: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .border(1.dp, MaterialTheme.colorScheme.outline)
            .padding(start = 20.dp, top = 24.dp, end = 20.dp, bottom = 20.dp),
    ) {
        Text(
            title,
            modifier = Modifier.semantics { heading() },
            color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.headlineSmall,
        )
        if (text != null) {
            Spacer(Modifier.height(8.dp))
            Text(text, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
        }
        Spacer(Modifier.height(16.dp))
        content()
    }
}
