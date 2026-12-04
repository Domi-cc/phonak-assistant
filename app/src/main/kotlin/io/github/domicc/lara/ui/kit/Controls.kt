package io.github.domicc.lara.ui.kit

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.domicc.lara.ui.theme.LaraGrid
import io.github.domicc.lara.ui.theme.LaraTheme
import io.github.domicc.lara.ui.theme.LaraType
import kotlin.math.max

/** How large a [LaraButton] is. Every size is at least 48 dp high to the finger. */
enum class ButtonSize {
    /** 52 dp, label in 15 sp: a button that stands alone across the screen. */
    Regular,

    /** 48 dp, label in 13 sp: buttons in pairs ([ButtonPair]), a button beside a text field. */
    Compact,

    /** 36 dp to see inside 48 dp to hit, label in 13 sp: the button at the end of a [TitleRow]. */
    Small,
}

/**
 * A button: a rectangle with slightly softened corners and a label in the monospace face, in
 * sentence case. Higher when its label needs two lines. As wide as its label unless the
 * caller says otherwise (`Modifier.fillMaxWidth()`, a weight, a [ButtonPair]).
 *
 * At most ONE filled button in a group; everything else is outlined. The filled one is what
 * the owner most likely came for.
 *
 * A button never answers by changing its own label: what became of the press is said by an
 * [AnswerLine] under it.
 *
 * @param enabled a button that cannot do anything right now keeps its place and turns grey;
 * say why in a line next to it
 */
@Composable
fun LaraButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    filled: Boolean = false,
    enabled: Boolean = true,
    size: ButtonSize = ButtonSize.Regular,
) {
    val scheme = MaterialTheme.colorScheme
    val face = if (filled) {
        ButtonFace(fill = scheme.primary, border = null, label = scheme.onPrimary)
    } else {
        ButtonFace(fill = LaraTheme.tokens.fill, border = scheme.outline, label = scheme.primary)
    }
    FacedButton(label, onClick, modifier, face, enabled, size)
}

/** The three colours of a button. The red block brings its own. */
@Immutable
internal data class ButtonFace(val fill: Color, val border: Color?, val label: Color)

@Composable
internal fun FacedButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier,
    face: ButtonFace,
    enabled: Boolean = true,
    size: ButtonSize = ButtonSize.Regular,
) {
    val tokens = LaraTheme.tokens
    val shape = MaterialTheme.shapes.medium
    val fill = if (enabled) face.fill else Color.Transparent
    val border = if (enabled) face.border else tokens.hairline
    val visible = when (size) {
        ButtonSize.Regular -> 52.dp
        ButtonSize.Compact -> 48.dp
        ButtonSize.Small -> 36.dp
    }
    // what the touch area has above and below the rectangle one sees
    val slack = ((LaraGrid.touch - visible) / 2).coerceAtLeast(0.dp)
    Box(
        modifier
            .defaultMinSize(minWidth = LaraGrid.touch, minHeight = max(visible, LaraGrid.touch))
            .clip(shape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .drawBehind {
                val top = slack.toPx()
                val rect = Size(this.size.width, this.size.height - 2 * top)
                val corner = CornerRadius(4.dp.toPx())
                drawRoundRect(fill, Offset(0f, top), rect, corner)
                if (border != null) {
                    val line = 1.dp.toPx()
                    drawRoundRect(
                        border,
                        Offset(line / 2, top + line / 2),
                        Size(rect.width - line, rect.height - line),
                        CornerRadius(corner.x - line / 2),
                        style = Stroke(line),
                    )
                }
            }
            .padding(horizontal = 12.dp, vertical = slack + 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            color = if (enabled) face.label else tokens.disabled,
            style = if (size == ButtonSize.Regular) MaterialTheme.typography.labelLarge else MaterialTheme.typography.labelMedium,
            textAlign = TextAlign.Center,
        )
    }
}

private fun max(a: Dp, b: Dp): Dp = if (a > b) a else b

/**
 * Two buttons that belong together ("Zählsitzung starten", "Ansage jetzt"). Side by side
 * and equally high when both labels fit on one line: equally wide if each fits into its
 * half, otherwise each as wide as its label needs plus an equal share of what is left.
 * Under each other across the full width when they do not fit side by side. So a label is
 * never squeezed into two lines, and never broken inside a word, because its neighbour takes
 * half of the screen.
 *
 * Takes exactly the two buttons, usually in [ButtonSize.Compact].
 */
@Composable
fun ButtonPair(modifier: Modifier = Modifier, gap: Dp = 12.dp, content: @Composable () -> Unit) {
    Layout(content = content, modifier = modifier.fillMaxWidth()) { measurables, constraints ->
        val width = constraints.maxWidth
        val between = gap.roundToPx()
        val half = (width - between) / 2
        val natural = measurables.map { it.maxIntrinsicWidth(Constraints.Infinity) }
        val spare = width - between - natural.sum()
        if (measurables.size == 2 && spare >= 0) {
            val widths = if (natural.all { it <= half }) listOf(half, half) else listOf(natural[0] + spare / 2, width - between - natural[0] - spare / 2)
            val height = measurables.indices.maxOf { measurables[it].minIntrinsicHeight(widths[it]) }
            val placeables = measurables.mapIndexed { index, measurable -> measurable.measure(Constraints.fixed(widths[index], height)) }
            layout(width, height) {
                placeables[0].place(0, 0)
                placeables[1].place(width - widths[1], 0)
            }
        } else {
            val placeables = measurables.map { it.measure(Constraints.fixedWidth(width)) }
            layout(width, placeables.sumOf { it.height } + between * (placeables.size - 1).coerceAtLeast(0)) {
                var y = 0
                for (placeable in placeables) {
                    placeable.place(0, y)
                    y += placeable.height + between
                }
            }
        }
    }
}

/**
 * One line of text to type: the marker for the journal. A rectangle in the fill of the
 * outlined buttons; its outline turns to the accent colour while it has the cursor. As high
 * as the button that stands beside it.
 *
 * The text is the caller's: it keeps the `TextFieldState` (`rememberTextFieldState()`), reads
 * `state.text` and empties it with `state.clearText()`.
 *
 * @param placeholder what the empty field says it is for ("Marker fürs Protokoll")
 * @param onDone the keyboard's "done" key: usually the same as the button beside the field
 */
@Composable
fun LaraTextField(
    state: TextFieldState,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    enabled: Boolean = true,
    size: ButtonSize = ButtonSize.Compact,
    onDone: (() -> Unit)? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val tokens = LaraTheme.tokens
    val shape = MaterialTheme.shapes.extraSmall
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val style = MaterialTheme.typography.bodyLarge
    BasicTextField(
        state = state,
        modifier = modifier.defaultMinSize(minWidth = 96.dp, minHeight = if (size == ButtonSize.Regular) 52.dp else 48.dp),
        enabled = enabled,
        textStyle = style.copy(color = if (enabled) scheme.onSurface else tokens.disabled),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        onKeyboardAction = { performDefault -> if (onDone != null) onDone() else performDefault() },
        lineLimits = TextFieldLineLimits.SingleLine,
        interactionSource = interaction,
        cursorBrush = SolidColor(scheme.primary),
        decorator = { field ->
            Box(
                Modifier
                    .background(tokens.fill, shape)
                    .border(1.dp, if (!enabled) tokens.hairline else if (focused) scheme.primary else scheme.outline, shape)
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (state.text.isEmpty() && placeholder != null) {
                    Text(
                        placeholder,
                        color = if (enabled) scheme.onSurfaceVariant else tokens.disabled,
                        style = style,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                field()
            }
        },
    )
}

/**
 * A setting that is on or off: its name, one line that says what it does, and at the right a
 * square switch with the word AN or AUS beside it, so that the state can be read and is not
 * only a position or a colour. The whole row is the switch; a tap anywhere on it toggles.
 * Nothing slides: the square jumps to the other side.
 *
 * @param detail one line of explanation under the title
 */
@Composable
fun ToggleRow(
    title: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    detail: String? = null,
    enabled: Boolean = true,
    onWord: String = "An",
    offWord: String = "Aus",
) {
    val scheme = MaterialTheme.colorScheme
    val tokens = LaraTheme.tokens
    val lit = checked && enabled
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .toggleable(value = checked, enabled = enabled, role = Role.Switch, onValueChange = onChange)
            .semantics { stateDescription = if (checked) onWord else offWord }
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = if (enabled) scheme.onSurface else scheme.onSurfaceVariant, style = MaterialTheme.typography.titleMedium)
            if (detail != null) Detail(detail)
        }
        Spacer(Modifier.width(12.dp))
        // as wide as the longer of the two words, so that nothing shifts when the switch is thrown
        val wordWidth = with(LocalDensity.current) {
            (LaraType.label.fontSize * (0.68f * max(onWord.length, offWord.length))).toDp()
        }
        Box(Modifier.widthIn(min = wordWidth), contentAlignment = Alignment.CenterEnd) {
            // not spoken: the row already says "an" or "aus" as the state of a switch
            Caps(
                if (checked) onWord else offWord,
                LaraType.label,
                if (lit) scheme.primary else if (enabled) scheme.onSurfaceVariant else tokens.disabled,
                maxLines = 1,
                spoken = false,
            )
        }
        Spacer(Modifier.width(10.dp))
        Box(
            Modifier
                .size(width = 48.dp, height = 26.dp)
                .background(tokens.fill)
                .border(1.dp, if (enabled) scheme.outline else tokens.hairline)
                .padding(4.dp),
            contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart,
        ) {
            // filled when on, hollow when off; a quiet grey instead of mint while it cannot be used
            Box(
                Modifier
                    .size(16.dp)
                    .then(
                        if (checked) {
                            Modifier.background(if (enabled) scheme.primary else tokens.disabled)
                        } else {
                            Modifier.border(1.dp, if (enabled) scheme.onSurfaceVariant else tokens.disabled)
                        },
                    ),
            )
        }
    }
}

/**
 * A row that is ticked or not: a calendar that is announced, an option out of many that may
 * all hold at once. A square box with a drawn tick; the whole row is the check box.
 *
 * @param detail one line under the title (the account a calendar belongs to)
 */
@Composable
fun CheckRow(
    title: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    detail: String? = null,
    enabled: Boolean = true,
) {
    val scheme = MaterialTheme.colorScheme
    val box = MaterialTheme.shapes.extraSmall
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .toggleable(value = checked, enabled = enabled, role = Role.Checkbox, onValueChange = onChange)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(20.dp)
                .then(
                    if (checked) {
                        Modifier.background(scheme.primary, box)
                    } else {
                        Modifier.background(LaraTheme.tokens.fill, box).border(1.dp, scheme.outline, box)
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (checked) Mark(Marks.Check, contentDescription = null, tint = scheme.onPrimary, size = 16.dp)
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = scheme.onSurface, style = MaterialTheme.typography.bodyLarge)
            if (detail != null) {
                Text(detail, color = scheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

/**
 * A choice of one out of three or four, as joined rectangles: the chosen one filled, the
 * others outlined. Also the tabs of a screen that has several pages.
 *
 * In one row when the labels fit side by side (with 4 dp to the lines between them at the
 * least), each as wide as its label plus an equal share of what is left. When they do not
 * fit, four go into two rows of two, and if that does not fit either, all stand under each
 * other.
 *
 * In one row a segment is 40 dp high to see and 48 dp to hit. In several rows every segment
 * is 48 dp high to see as well, so that no row's touch area reaches into its neighbour's.
 *
 * @param tabs the options are pages of a screen, not values of a setting: a screen reader
 * then calls them tabs
 */
@Composable
fun SegmentedChoice(
    options: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    tabs: Boolean = false,
) {
    val scheme = MaterialTheme.colorScheme
    val fill = LaraTheme.tokens.fill
    // written when the segments are placed, read when they are drawn
    var severalRows by remember { mutableStateOf(false) }
    Layout(
        content = {
            options.forEachIndexed { index, option ->
                val chosen = index == selected
                Box(
                    Modifier
                        .selectable(
                            selected = chosen,
                            role = if (tabs) Role.Tab else Role.RadioButton,
                            onClick = { onSelect(index) },
                        )
                        .drawBehind {
                            // in one row, 4 dp of the touch area above and below stay empty
                            val line = 1.dp.toPx()
                            val top = if (severalRows) 0f else SegmentSlack.toPx()
                            val face = Size(size.width, size.height - 2 * top)
                            drawRect(if (chosen) scheme.primary else fill, Offset(0f, top), face)
                            drawRect(
                                scheme.outline,
                                Offset(line / 2, top + line / 2),
                                Size(face.width - line, face.height - line),
                                style = Stroke(line),
                            )
                        }
                        .padding(horizontal = 4.dp, vertical = SegmentSlack + 4.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        option,
                        color = if (chosen) scheme.onPrimary else scheme.primary,
                        style = MaterialTheme.typography.labelMedium,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        },
        modifier = modifier.fillMaxWidth().selectableGroup(),
    ) { measurables, constraints ->
        val width = constraints.maxWidth
        val count = measurables.size
        val line = 1.dp.roundToPx()
        val touch = LaraGrid.touch.roundToPx()
        // never narrower than a finger needs
        val natural = measurables.map { max(it.maxIntrinsicWidth(Constraints.Infinity), touch) }
        // neighbours share their line, so every cell after the first starts one line early
        val inRow = natural.sum() - line * (count - 1)
        val columns = when {
            count == 0 -> 1
            inRow <= width -> count
            count == 4 && 2 * natural.max() - line <= width -> 2
            else -> 1
        }
        val widths = if (columns == count && count > 0) {
            val spare = (width - inRow) / count
            natural.mapIndexed { index, it ->
                // the last cell takes what integer division left over, so the row ends at the edge
                if (index == count - 1) width - (natural.dropLast(1).sumOf { n -> n + spare } - line * (count - 1)) else it + spare
            }
        } else {
            List(count) { (width + line * (columns - 1)) / columns }
        }
        val rows = measurables.indices.chunked(columns)
        val rowHeights = rows.map { row -> max(touch, row.maxOf { measurables[it].maxIntrinsicHeight(widths[it]) }) }
        val placeables = measurables.mapIndexed { index, measurable ->
            measurable.measure(Constraints.fixed(widths[index], rowHeights[index / columns]))
        }
        // rows share their line, and nothing else: each keeps its whole height to itself
        val height = rowHeights.sum() - line * (rows.size - 1)
        layout(width, height) {
            severalRows = rows.size > 1
            var y = 0
            rows.forEachIndexed { rowIndex, row ->
                var x = 0
                for (index in row) {
                    placeables[index].place(x, y)
                    x += placeables[index].width - line
                }
                y += rowHeights[rowIndex] - line
            }
        }
    }
}

/**
 * A setting with a few values to choose from: its name, the values as a [SegmentedChoice],
 * and under them one or two lines that say what the values mean. The explanation stands
 * under the choice, so that name and choice are read as one.
 *
 * @param detail what the values mean; written as parts joined by " · " it breaks between them first
 */
@Composable
fun ChoiceRow(
    title: String,
    options: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    detail: String? = null,
) {
    val scheme = MaterialTheme.colorScheme
    Column(modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Text(title, color = scheme.onSurface, style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(2.dp))
        SegmentedChoice(options, selected, onSelect)
        if (detail != null) {
            Spacer(Modifier.height(2.dp))
            Detail(detail)
        }
    }
}

/** What the touch area of a segment in a single row has above and below its visible rectangle. */
private val SegmentSlack = 4.dp
