package io.github.domicc.lara.ui.kit

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import io.github.domicc.lara.ui.theme.LaraGrid
import io.github.domicc.lara.ui.theme.LaraTheme
import io.github.domicc.lara.ui.theme.LaraType
import java.util.Locale
import kotlin.math.max

/**
 * The head of every screen: the dashboard's boxed "L", the wordmark with one line under it,
 * and at the right the answer to "is everything in order" as a dot and ONE word ("Bereit",
 * "Sitzung", "Achtung", "Stumm"). A hairline closes it.
 *
 * Keeps clear of the status bar by itself; the height below that is 64 dp, more at a large
 * font scale. The "L" and the wordmark are one sign and keep their size whatever the font
 * scale; the line under them and the status word grow with it.
 *
 * @param status the one word; shown in capitals. A screen reader is told when it changes.
 * @param tone colours the dot, and the word unless it is [Tone.Ok] and nothing is [live]
 * @param live something is happening in the ear right now (a session, an announcement): the
 * dot gets a second, wider ring and the word turns mint
 * @param subline the line under the wordmark; of parts joined by " · ", those that do not
 * fit are left out, the last first
 * @param moving whether that ring may breathe; when not, it stands still
 */
@Composable
fun TopBar(
    status: String,
    tone: Tone,
    modifier: Modifier = Modifier,
    live: Boolean = false,
    subline: String = "Im Ohr",
    moving: Boolean = motionEnabled(),
    windowInsets: WindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
) {
    val tokens = LaraTheme.tokens
    Column(modifier.fillMaxWidth().windowInsetsPadding(windowInsets)) {
        Row(
            // 11 dp above and below: the wordmark and its line are 42 dp high, and the bar shall be 64
            Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = LaraGrid.margin, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // a sign, not text: it keeps its size when the owner makes the type larger or smaller
            val density = LocalDensity.current
            val monogram = with(density) { LaraType.monogram.copy(fontSize = 24.dp.toSp(), lineHeight = 24.dp.toSp()) }
            val wordmark = with(density) { LaraType.wordmark.copy(fontSize = 22.dp.toSp(), lineHeight = 26.dp.toSp()) }
            val box = MaterialTheme.shapes.extraSmall
            Box(
                Modifier
                    .size(40.dp)
                    .background(tokens.monogramFill, box)
                    .border(1.dp, tokens.monogramBorder, box)
                    .clearAndSetSemantics { },
                contentAlignment = Alignment.Center,
            ) {
                Text("L", color = MaterialTheme.colorScheme.primary, style = monogram)
            }
            Spacer(Modifier.width(14.dp))
            Column(
                Modifier.weight(1f).clearAndSetSemantics {
                    contentDescription = "Lara $subline"
                    heading()
                },
            ) {
                Text(
                    "LARA",
                    modifier = Modifier.trimTracking(wordmark),
                    color = MaterialTheme.colorScheme.onSurface,
                    style = wordmark,
                    maxLines = 1,
                    softWrap = false,
                )
                Caps(subline, LaraType.label, tokens.textLabel, maxLines = 1)
            }
            Spacer(Modifier.width(12.dp))
            StatusWord(status, tone, live, moving)
        }
        Hairline(Modifier.padding(horizontal = LaraGrid.margin), Rule.Strong)
    }
}

/** The dot with its flat ring, and the word. Read by a screen reader as one thing, and again when it changes. */
@Composable
private fun StatusWord(status: String, tone: Tone, live: Boolean, moving: Boolean) {
    val color = tone.color()
    val word = if (live || tone != Tone.Ok) color else MaterialTheme.colorScheme.onSurfaceVariant
    val breath: State<Float>? = if (live && moving) {
        rememberInfiniteTransition(label = "status").animateFloat(
            initialValue = 0.12f,
            targetValue = 0.30f,
            animationSpec = infiniteRepeatable(tween(800, easing = LinearEasing), RepeatMode.Reverse),
            label = "breath",
        )
    } else {
        null
    }
    Row(
        Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // 22 dp: the 8 dp dot, 3 dp of ring around it, and 4 dp more for the ring of a live state
        Box(Modifier.size(22.dp)) {
            if (live && tone != Tone.Off) {
                // In a layer of its own: while it breathes, only the layer's opacity changes and
                // nothing on the screen is drawn again.
                Box(
                    Modifier
                        .matchParentSize()
                        .graphicsLayer { alpha = breath?.value ?: 0.16f }
                        .drawBehind { drawCircle(color) },
                )
            }
            Canvas(Modifier.matchParentSize()) {
                if (tone == Tone.Off) {
                    drawCircle(color, radius = 3.5.dp.toPx(), style = Stroke(1.dp.toPx()))
                } else {
                    drawCircle(color.copy(alpha = if (live) 0.30f else 0.16f), radius = 7.dp.toPx())
                    drawCircle(color, radius = 4.dp.toPx())
                }
            }
        }
        Spacer(Modifier.width(4.dp))
        Caps(status, LaraType.label, word, maxLines = 1)
    }
}

/**
 * Something has to be put right at a place of the menu.
 *
 * @param tone amber or red
 * @param description what a screen reader says for the small square ("Achtung")
 */
@Immutable
data class MenuMark(val tone: Tone, val description: String)

/**
 * One destination of the [BottomMenu].
 *
 * @param number the address of the place, the same one its eyebrow carries ("03")
 * @param mark a small square beside the number of the place where something has to be put right
 */
@Immutable
data class MenuItem(
    val number: String,
    val label: String,
    val mark: MenuMark? = null,
)

/**
 * The menu at the foot of every screen: text only, the number of the place above its name.
 * It is built from two parts of the dashboard's header: its rule, and the short bright bar
 * that lies on it. The bar marks the place one is in; it jumps, it does not travel.
 *
 * Every item is as wide as its label, and what is left of the width is shared out equally:
 * equal cells would not hold "EINSTELLUNGEN" at a large font scale. When the labels do not
 * fit even without room between them, the labels lose their letter-spacing; and only when
 * that is not enough either does the longest label, and no other, end in an ellipsis. Where
 * less than 14 dp are left between two labels, a short hairline stands between them, so that
 * four words standing close do not read as one line of text.
 *
 * 64 dp high plus the room of the system's navigation bar, whichever kind the phone has.
 * It does not keep clear of the keyboard: a [LaraScaffold] takes the menu away while the
 * keyboard is open.
 *
 * @param selected index into [items]
 */
@Composable
fun BottomMenu(
    items: List<MenuItem>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    windowInsets: WindowInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout)
        .only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal),
) {
    val hairline = LaraTheme.tokens.hairline
    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .windowInsetsPadding(windowInsets)
            .padding(horizontal = LaraGrid.margin),
    ) {
        // Whether the labels fit with their letter-spacing is known before anything is laid out.
        val measurer = rememberTextMeasurer()
        val density = LocalDensity.current
        val room = constraints.maxWidth
        val (labelStyle, close) = remember(items, room, density) {
            val tracked = LaraType.label
            fun needed(style: TextStyle) = items.sumOf { item ->
                val label = measurer.measure(item.label.uppercase(Locale.GERMAN), style, softWrap = false, maxLines = 1).size.width
                label - with(density) { (style.fontSize * style.letterSpacing.value).roundToPx() }
            }
            val style = if (needed(tracked) <= room) tracked else tracked.copy(letterSpacing = 0.em)
            // what is left between two labels; under this they stand so close that they read as one line
            val between = (room - needed(style)) / items.size.coerceAtLeast(1)
            style to (between < with(density) { CloseLabels.roundToPx() })
        }
        Layout(
            content = {
                items.forEachIndexed { index, item ->
                    MenuCell(item, index == selected, labelStyle, tick = index > 0 && close) { onSelect(index) }
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .selectableGroup()
                .drawBehind { drawRect(hairline, size = Size(size.width, 1.dp.toPx())) },
        ) { measurables, constraints ->
            // A cell asks for no more than its text. The room between the labels is what is
            // left over, so it is the first thing to give way on a narrow screen.
            val natural = measurables.map { it.maxIntrinsicWidth(Constraints.Infinity) }
            val width = constraints.maxWidth
            val spare = width - natural.sum()
            val widths = natural.toMutableList()
            if (spare >= 0) {
                for (index in widths.indices) widths[index] += spare / widths.size
            } else if (widths.isNotEmpty()) {
                // still too long: the longest label alone gives up what is missing
                val longest = widths.indices.maxBy { widths[it] }
                widths[longest] = (widths[longest] + spare).coerceAtLeast(0)
            }
            val height = max(
                64.dp.roundToPx(),
                measurables.indices.maxOfOrNull { measurables[it].maxIntrinsicHeight(widths[it]) } ?: 0,
            )
            val placeables = measurables.mapIndexed { index, measurable ->
                measurable.measure(Constraints.fixed(widths[index], height))
            }
            layout(width, height) {
                // what integer division left over goes to the two ends
                var x = (width - widths.sum()) / 2
                for (placeable in placeables) {
                    placeable.place(x, 0)
                    x += placeable.width
                }
            }
        }
    }
}

@Composable
private fun MenuCell(item: MenuItem, selected: Boolean, labelStyle: TextStyle, tick: Boolean, onClick: () -> Unit) {
    val accent = MaterialTheme.colorScheme.primary
    val color = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant
    val rule = LaraTheme.tokens.hairlineStrong
    Box(
        Modifier
            .selectable(selected = selected, role = Role.Tab, onClick = onClick)
            .drawBehind {
                if (selected) drawRect(accent, size = Size(size.width, 3.dp.toPx()))
                if (tick) {
                    // at this cell's left edge, as high as the capitals of the labels, which are the lower of the two lines
                    val line = labelStyle.lineHeight.toPx()
                    val top = size.height / 2 + 1.5.dp.toPx() + line * 0.22f
                    drawRect(rule, Offset(0f, top), Size(1.dp.toPx(), line * 0.56f))
                }
            }
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Row {
                // The square belongs to the number: it stands right after its last digit, at the
                // height of the digits' tops. The same room is kept free before the number, so
                // the number stays in the middle of its cell.
                val markRoom = MarkGap + MarkSize
                if (item.mark != null) Spacer(Modifier.width(markRoom))
                Caps(item.number, LaraType.eyebrow, color, maxLines = 1)
                if (item.mark != null) {
                    Spacer(Modifier.width(MarkGap))
                    val capTop = with(LocalDensity.current) { ((LaraType.eyebrow.lineHeight.toPx() - LaraType.eyebrow.fontSize.toPx() * 0.72f) / 2).toDp() }
                    SquareMark(
                        item.mark.tone.color(),
                        Modifier.offset(y = capTop).semantics { contentDescription = item.mark.description },
                        size = MarkSize,
                    )
                }
            }
            Spacer(Modifier.height(3.dp))
            Caps(item.label, labelStyle, color, maxLines = 1)
        }
    }
}

/** Under this much room between two labels of the menu a hairline is drawn between them. */
private val CloseLabels = 14.dp

private val MarkSize = 6.dp
private val MarkGap = 6.dp

/**
 * The way back from a page that was opened from another one: a drawn chevron and the name of
 * the place it leads to ("Einstellungen"). Stands directly under the top bar; the menu keeps
 * showing the place the page belongs to.
 *
 * @param onClickLabel what a screen reader says the tap does ("zurück")
 */
@Composable
fun BackRow(label: String, onClick: () -> Unit, modifier: Modifier = Modifier, onClickLabel: String? = null) {
    Box(modifier.fillMaxWidth().padding(start = 10.dp, end = LaraGrid.margin)) {
        Row(
            Modifier
                .heightIn(min = LaraGrid.touch)
                .clickable(onClickLabel = onClickLabel, role = Role.Button, onClick = onClick)
                .padding(end = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Mark(Marks.ChevronLeft, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(6.dp))
            Text(label, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium)
        }
    }
}
