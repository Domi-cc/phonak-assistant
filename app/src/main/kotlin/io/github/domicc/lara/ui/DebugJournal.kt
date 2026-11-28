package io.github.domicc.lara.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.IntrinsicMeasurable
import androidx.compose.ui.layout.IntrinsicMeasureScope
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.LayoutModifier
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import io.github.domicc.lara.core.screen.JournalLines
import io.github.domicc.lara.core.screen.Place
import io.github.domicc.lara.ui.kit.BracketFrame
import io.github.domicc.lara.ui.kit.ButtonSize
import io.github.domicc.lara.ui.kit.Caps
import io.github.domicc.lara.ui.kit.FrameHeading
import io.github.domicc.lara.ui.kit.Hairline
import io.github.domicc.lara.ui.kit.JournalLevel
import io.github.domicc.lara.ui.kit.JournalLine
import io.github.domicc.lara.ui.kit.LaraButton
import io.github.domicc.lara.ui.kit.Rule
import io.github.domicc.lara.ui.kit.SpareColumn
import io.github.domicc.lara.ui.kit.fadesAtFoot
import io.github.domicc.lara.ui.kit.takesSpare
import io.github.domicc.lara.ui.theme.LaraTheme
import io.github.domicc.lara.ui.theme.LaraType
import kotlin.math.max

/**
 * The two buttons that hand journal files to Android's share sheet. This is the only way
 * the journal leaves the phone. Every callback has a default that does nothing, for the pictures.
 */
class JournalActions(
    /** Today's file. */
    val onShareToday: () -> Unit = {},
    /** Every day file there is. */
    val onShareAll: () -> Unit = {},
)

/**
 * The tab "Protokoll": the live journal at the full height of the place, newest line on top,
 * every record as it is written and with its milliseconds. During a measurement this is what
 * the owner watches, and what he shares afterwards.
 *
 * @param journal the journal's newest lines, newest first
 * @param liveScan the scan of the live test runs
 */
@Composable
fun DebugProtokollContent(journal: List<JournalLines.Line>, onTab: (DebugTab) -> Unit, actions: JournalActions, liveScan: Boolean = false) {
    // a heading that leaves fewer lines than this is not worth its room
    DebugWithJournal(DebugTab.PROTOKOLL, onTab, journal, actions, liveScan, leastLines = 16, tools = null)
}

/**
 * A tab of "Debug" with the journal in it, in ONE frame: the heading of the place, the
 * tabs, [tools] if the tab has any, a bright line, and under it the journal with its share
 * buttons, as many of its newest lines as there is room for. The journal scrolls on its own.
 *
 * The tab shares out the height between the bars itself, in this order:
 * - The tabs and the head of the journal always stand, and the journal keeps [leastLines]
 *   lines.
 * - [tools] get what is left; when they need more, they scroll in it (never in less than a
 *   third of the height, so with the keyboard open the marker field can be brought into view).
 * - The heading "Debug" is shown only when everything else fits with it. On a short screen,
 *   or with large type, it gives way: the menu and the eyebrow above still say where one is,
 *   and the instrument keeps its buttons and its lines.
 *
 * Needs the exact height of the room between the bars: a page that does not scroll.
 *
 * @param journal the journal's newest lines, newest first
 * @param liveScan the scan of the live test runs
 */
@Composable
internal fun DebugWithJournal(
    tab: DebugTab,
    onTab: (DebugTab) -> Unit,
    journal: List<JournalLines.Line>,
    actions: JournalActions,
    liveScan: Boolean,
    leastLines: Int,
    tools: (@Composable () -> Unit)?,
) {
    BracketFrame(PageFrame.padding(bottom = 8.dp), eyebrow = Place.DEBUG.eyebrow) {
        Layout(
            content = {
                // 0: the heading, which may be left out
                Column {
                    Spacer(Modifier.height(12.dp))
                    FrameHeading(Place.DEBUG.label)
                    Spacer(Modifier.height(8.dp))
                }
                // 1: the tabs
                Column {
                    Spacer(Modifier.height(12.dp))
                    DebugTabs(tab, onTab, liveScan)
                }
                // 2: the tools
                val scroll = rememberScrollState()
                Box(Modifier.fadesAtFoot(MaterialTheme.colorScheme.surface) { scroll.canScrollForward }.verticalScroll(scroll)) {
                    Column { tools?.invoke() }
                }
                // 3: the journal; its list takes what this column is given beyond its head
                Layout(
                    content = {
                        if (tools != null) Hairline(rule = Rule.Bright) else Spacer(Modifier.height(12.dp))
                        JournalHead(actions)
                        Spacer(Modifier.height(4.dp))
                        JournalList(journal, Modifier.fillsSpare())
                    },
                    measurePolicy = SpareColumn,
                )
            },
            modifier = Modifier.takesSpare().then(ExactHeight),
        ) { measurables, constraints ->
            val width = constraints.maxWidth
            val height = constraints.maxHeight
            val each = Constraints(minWidth = width, maxWidth = width)
            val tabs = measurables[1].measure(each)
            val journalLeast = measurables[3].minIntrinsicHeight(width) + (LaraType.monoBody.lineHeight * leastLines).roundToPx()
            val toolsNeed = measurables[2].maxIntrinsicHeight(width)
            val headingNeeds = measurables[0].minIntrinsicHeight(width)
            val heading = if (headingNeeds + tabs.height + toolsNeed + journalLeast <= height) measurables[0].measure(each) else null
            val above = (heading?.height ?: 0) + tabs.height
            val forTools = max(height - above - journalLeast, height / 3).coerceAtMost((height - above).coerceAtLeast(0))
            val toolsPlaced = measurables[2].measure(each.copy(maxHeight = forTools))
            val pane = measurables[3].measure(Constraints.fixed(width, (height - above - toolsPlaced.height).coerceAtLeast(0)))
            layout(width, height) {
                var y = 0
                heading?.let {
                    it.place(0, y)
                    y += it.height
                }
                tabs.place(0, y)
                y += tabs.height
                toolsPlaced.place(0, y)
                pane.place(0, y + toolsPlaced.height)
            }
        }
    }
}

/**
 * "Protokoll · neueste oben" at the left, "Heute teilen" and "Alle teilen" at the right.
 * Where the two do not fit side by side, the label is "Protokoll" alone if that fits
 * beside the buttons; otherwise the whole label stands above them, across the full width.
 */
@Composable
private fun JournalHead(actions: JournalActions) {
    val tokens = LaraTheme.tokens
    Layout(
        content = {
            Caps("Protokoll · neueste oben", LaraType.label, tokens.textLabel, heading = true)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LaraButton("Heute teilen", actions.onShareToday, Modifier.weight(1f), size = ButtonSize.Compact)
                LaraButton("Alle teilen", actions.onShareAll, Modifier.weight(1f), size = ButtonSize.Compact)
            }
            // the short label; only one of the two labels is ever laid out
            Caps("Protokoll", LaraType.label, tokens.textLabel, heading = true)
        },
        modifier = Modifier.padding(top = 4.dp),
    ) { measurables, constraints ->
        val width = constraints.maxWidth
        val gap = 16.dp.roundToPx()
        val natural = measurables[1].maxIntrinsicWidth(Constraints.Infinity)
        val beside = listOf(measurables[0], measurables[2]).firstOrNull { it.maxIntrinsicWidth(Constraints.Infinity) + gap + natural <= width }
        if (beside != null) {
            val label = beside.measure(Constraints(maxWidth = width - gap - natural))
            val buttons = measurables[1].measure(Constraints.fixedWidth(natural))
            val height = maxOf(label.height, buttons.height)
            layout(width, height) {
                label.place(0, (height - label.height) / 2)
                buttons.place(width - buttons.width, (height - buttons.height) / 2)
            }
        } else {
            val label = measurables[0].measure(Constraints(maxWidth = width))
            val buttons = measurables[1].measure(Constraints.fixedWidth(width))
            val between = 4.dp.roundToPx()
            layout(width, label.height + between + buttons.height) {
                label.place(0, 0)
                buttons.place(0, label.height + between)
            }
        }
    }
}

/** The lines, newest on top. Scrolls on its own: the journal is long, and only its top is watched. */
@Composable
private fun JournalList(journal: List<JournalLines.Line>, modifier: Modifier) {
    if (journal.isEmpty()) {
        Box(modifier) {
            Text("Noch keine Zeile.", color = MaterialTheme.colorScheme.onSurfaceVariant, style = LaraType.monoBody)
        }
        return
    }
    val list = rememberLazyListState()
    LazyColumn(modifier.fadesAtFoot(MaterialTheme.colorScheme.surface) { list.canScrollForward }, state = list) {
        items(journal) { line ->
            JournalLine(
                line.time,
                line.type,
                Modifier.padding(vertical = 1.dp),
                fields = line.fields,
                level = when (line.kind) {
                    JournalLines.Kind.PLAIN -> JournalLevel.Plain
                    JournalLines.Kind.MARKER -> JournalLevel.Marker
                    JournalLines.Kind.SKIPPED -> JournalLevel.Warning
                    JournalLines.Kind.BAD -> JournalLevel.Error
                },
            )
        }
    }
}

/**
 * For the part of a frame that shares out a fixed height itself: it is exactly as high as
 * the frame has left over. (A frame offers what is left over as a least height; something
 * that scrolls inside needs it as its height.)
 */
private object ExactHeight : LayoutModifier {
    override fun MeasureScope.measure(measurable: Measurable, constraints: Constraints): MeasureResult {
        val placeable = measurable.measure(Constraints.fixed(constraints.maxWidth, constraints.minHeight))
        return layout(placeable.width, placeable.height) { placeable.place(0, 0) }
    }
}

/** The list of the journal is exactly as high as its column has left over, and scrolls in that. */
private fun Modifier.fillsSpare(): Modifier = takesSpare().then(FillsSpare)

private object FillsSpare : LayoutModifier {

    override fun MeasureScope.measure(measurable: Measurable, constraints: Constraints): MeasureResult {
        val placeable = measurable.measure(Constraints.fixed(constraints.maxWidth, constraints.minHeight))
        return layout(placeable.width, placeable.height) { placeable.place(0, 0) }
    }

    // By itself the list needs no height: that is how [DebugWithJournal] finds out what the
    // head of the journal needs. (A lazy list cannot be asked.)
    override fun IntrinsicMeasureScope.minIntrinsicHeight(measurable: IntrinsicMeasurable, width: Int): Int = 0

    override fun IntrinsicMeasureScope.maxIntrinsicHeight(measurable: IntrinsicMeasurable, width: Int): Int = 0

    override fun IntrinsicMeasureScope.minIntrinsicWidth(measurable: IntrinsicMeasurable, height: Int): Int = 0

    override fun IntrinsicMeasureScope.maxIntrinsicWidth(measurable: IntrinsicMeasurable, height: Int): Int = 0
}
