package io.github.domicc.lara.ui.kit

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import io.github.domicc.lara.ui.theme.LaraTheme
import io.github.domicc.lara.ui.theme.LaraType
import kotlin.math.max

/** What a read-only row keeps free above and below its text when the font scale makes the text higher than the row. */
private val RowPad = 4.dp

/**
 * One fact about the app's state, to be read and not touched: a dot, what it is about, and
 * how it stands ("Hörgerät · R-Phonak Hörgerät · verbunden").
 *
 * The label is never cut and the state word is never cut. What gives way when the line is
 * too short is the [name]: it ends in an ellipsis, and when fewer than eight of its letters
 * would be left it is not shown at all (the label already says what the row is about). When
 * even label and state do not fit on one line, the value goes under the label, and still
 * ends at the right edge where the values of the other rows end.
 *
 * A screen reader gets the row as one sentence, with the whole name.
 *
 * @param tone the dot's colour, and the value's when something is the matter
 * @param state the word that must be readable ("verbunden", "läuft · Scan spar")
 * @param name what the state is said about, shown before it ("R-Phonak Hörgerät")
 */
@Composable
fun StatusRow(tone: Tone, label: String, state: String, modifier: Modifier = Modifier, name: String? = null) {
    val valueColor = tone.valueColor()
    val spoken = listOfNotNull(label, name, state).joinToString(", ")
    Layout(
        content = {
            StatusDot(tone)
            Text(
                label,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(state.glueUnits(), color = valueColor, style = LaraType.monoValue)
            if (name != null) {
                Text(name, color = valueColor, style = LaraType.monoValue, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(Dot, color = valueColor, style = LaraType.monoValue, maxLines = 1, softWrap = false)
            }
        },
        modifier = modifier.fillMaxWidth().heightIn(min = 34.dp).clearAndSetSemantics { text = AnnotatedString(spoken) },
    ) { measurables, constraints ->
        val loose = Constraints()
        val dot = measurables[0].measure(loose)
        val afterDot = 10.dp.roundToPx()
        val gap = 12.dp.roundToPx()
        val left = dot.width + afterDot
        val room = (constraints.maxWidth - left).coerceAtLeast(0)
        val labelWidth = measurables[1].maxIntrinsicWidth(Constraints.Infinity)
        val stateWidth = measurables[2].maxIntrinsicWidth(Constraints.Infinity)
        val separatorWidth = measurables.getOrNull(4)?.maxIntrinsicWidth(Constraints.Infinity) ?: 0
        val nameWidth = measurables.getOrNull(3)?.maxIntrinsicWidth(Constraints.Infinity) ?: 0
        // the face is monospaced: all of the name, or at least eight of its letters
        val letters = name?.length ?: 0
        val leastName = if (letters <= 8) nameWidth else nameWidth * 8 / letters
        val oneLine = labelWidth + gap + stateWidth <= room
        val leftOver = if (oneLine) room - labelWidth - gap - stateWidth - separatorWidth else room - stateWidth - separatorWidth
        // a name that is cut gets a whole number of letters, so that its ellipsis ends where the dot begins
        val forName = if (letters == 0 || leftOver >= nameWidth) nameWidth else leftOver * letters / nameWidth * nameWidth / letters
        val shown = letters > 0 && forName >= leastName
        val nameShown = if (shown) measurables[3].measure(Constraints(maxWidth = forName)) else null
        val separator = if (shown) measurables[4].measure(loose) else null

        if (oneLine) {
            val labelPlaced = measurables[1].measure(loose)
            val statePlaced = measurables[2].measure(loose)
            val height = max(constraints.minHeight, maxOf(dot.height, labelPlaced.height, statePlaced.height) + 2 * RowPad.roundToPx())
            layout(constraints.maxWidth, height) {
                fun middle(placeable: Placeable) = (height - placeable.height) / 2
                dot.place(0, middle(dot))
                labelPlaced.place(left, middle(labelPlaced))
                var x = constraints.maxWidth - statePlaced.width
                statePlaced.place(x, middle(statePlaced))
                if (separator != null && nameShown != null) {
                    x -= separator.width
                    separator.place(x, middle(separator))
                    nameShown.place(x - nameShown.width, middle(nameShown))
                }
            }
        } else {
            // the value under the label, ending where the values of the other rows end
            val labelPlaced = measurables[1].measure(Constraints(maxWidth = room))
            val statePlaced = measurables[2].measure(Constraints(maxWidth = room))
            val pad = 6.dp.roundToPx()
            val height = max(constraints.minHeight, pad + labelPlaced.height + statePlaced.height + pad)
            layout(constraints.maxWidth, height) {
                dot.place(0, pad + (labelPlaced.height - dot.height) / 2)
                labelPlaced.place(left, pad)
                val y = pad + labelPlaced.height
                var x = constraints.maxWidth - statePlaced.width
                statePlaced.place(x, y)
                if (separator != null && nameShown != null) {
                    x -= separator.width
                    separator.place(x, y)
                    nameShown.place(x - nameShown.width, y)
                }
            }
        }
    }
}

/**
 * A label and its value, read-only: the label at the left in the text face, the value at the
 * right in the monospace face. No line between rows; one hairline closes the group.
 *
 * The label may wrap, the value never does. When the value needs more than the label leaves
 * it, or when [stacked] says so, the value stands under the label and may wrap there, at its
 * middle dots first.
 *
 * @param stacked for values that are sentences ("41 empfangen (davon 5 bei laufendem Live-Test)")
 */
@Composable
fun KeyValueRow(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    stacked: Boolean = false,
    tone: Tone = Tone.Ok,
) {
    Layout(
        content = {
            Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
            DotLine(value, LaraType.monoValue, tone.valueColor())
        },
        modifier = modifier.fillMaxWidth().heightIn(min = 32.dp).semantics(mergeDescendants = true) { },
    ) { measurables, constraints ->
        val width = constraints.maxWidth
        val gap = 16.dp.roundToPx()
        val labelWidth = measurables[0].maxIntrinsicWidth(Constraints.Infinity)
        val valueWidth = measurables[1].maxIntrinsicWidth(Constraints.Infinity)
        // side by side as long as the label keeps a third of the line, or all it needs
        val forLabel = width - gap - valueWidth
        if (!stacked && forLabel >= minOf(labelWidth, width / 3)) {
            val labelPlaced = measurables[0].measure(Constraints(maxWidth = forLabel))
            val valuePlaced = measurables[1].measure(Constraints())
            // on one baseline, also when the label takes two lines
            val baseline = max(labelPlaced[FirstBaseline], valuePlaced[FirstBaseline])
            val labelY = baseline - labelPlaced[FirstBaseline]
            val valueY = baseline - valuePlaced[FirstBaseline]
            val content = max(labelY + labelPlaced.height, valueY + valuePlaced.height)
            val height = max(constraints.minHeight, content + 2 * RowPad.roundToPx())
            val top = (height - content) / 2
            layout(width, height) {
                labelPlaced.place(0, top + labelY)
                valuePlaced.place(width - valuePlaced.width, top + valueY)
            }
        } else {
            val labelPlaced = measurables[0].measure(Constraints(maxWidth = width))
            val valuePlaced = measurables[1].measure(Constraints(maxWidth = width))
            val pad = 5.dp.roundToPx()
            layout(width, max(constraints.minHeight, pad + labelPlaced.height + valuePlaced.height + pad)) {
                labelPlaced.place(0, pad)
                valuePlaced.place(0, pad + labelPlaced.height)
            }
        }
    }
}

/**
 * A row with a name of its own: a device, a step of the set-up, an entry of a list. The title,
 * one or two lines about it, and behind them what the row has to say or offer: a
 * [StatusChip], a small [LaraButton], or nothing.
 *
 * With [onClick] the whole row is one button and a drawn chevron at its end says that it
 * opens something. A row that carries a button of its own takes no [onClick].
 *
 * When what stands behind does not fit beside the title (a large font scale, a narrow
 * screen), it goes under the text.
 *
 * @param dot a status dot in front, for rows that are a check ("Berechtigungen")
 * @param onClickLabel what a screen reader says the tap does ("öffnen")
 * @param trailing a chip or a small button
 */
@Composable
fun TitleRow(
    title: String,
    modifier: Modifier = Modifier,
    detail: String? = null,
    dot: Tone? = null,
    onClick: (() -> Unit)? = null,
    onClickLabel: String? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val bracket = LaraTheme.tokens.bracket
    Layout(
        content = {
            Box { if (dot != null) StatusDot(dot) }
            Text(title, color = scheme.onSurface, style = MaterialTheme.typography.titleMedium)
            Box { if (detail != null) Text(detail, color = scheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium) }
            Box { trailing?.invoke() }
            Box { if (onClick != null) Mark(Marks.ChevronRight, contentDescription = null, tint = bracket) }
        },
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .then(
                if (onClick != null) {
                    Modifier.clickable(onClickLabel = onClickLabel, role = Role.Button, onClick = onClick)
                } else {
                    Modifier
                },
            ),
    ) { measurables, constraints ->
        val loose = Constraints()
        val width = constraints.maxWidth
        val dotPlaced = measurables[0].measure(loose)
        val chevron = measurables[4].measure(loose)
        val left = if (dotPlaced.width > 0) dotPlaced.width + 12.dp.roundToPx() else 0
        val right = if (chevron.width > 0) chevron.width + 4.dp.roundToPx() else 0
        val room = (width - left - right).coerceAtLeast(0)
        val gap = 12.dp.roundToPx()
        val pad = 6.dp.roundToPx()
        val trailingWidth = measurables[3].maxIntrinsicWidth(Constraints.Infinity)
        val titleWidth = measurables[1].maxIntrinsicWidth(Constraints.Infinity)
        // Beside the text as long as the title still stands on one line. A title that is too
        // long for one line anyway may share it, if it keeps more than half. So a title is
        // never broken, least of all inside a word, only to make room for a chip or a button.
        val leftForText = room - gap - trailingWidth
        val beside = trailingWidth == 0 || titleWidth <= leftForText || (titleWidth > room && leftForText >= room * 55 / 100)
        val behind = measurables[3].measure(Constraints(maxWidth = room))
        val forText = if (beside && behind.width > 0) room - gap - behind.width else room
        val titlePlaced = measurables[1].measure(Constraints(maxWidth = forText.coerceAtLeast(0)))
        val detailPlaced = measurables[2].measure(Constraints(maxWidth = forText.coerceAtLeast(0)))
        val textHeight = titlePlaced.height + detailPlaced.height
        if (beside) {
            val height = max(constraints.minHeight, max(textHeight, behind.height) + 2 * pad)
            layout(width, height) {
                val top = (height - textHeight) / 2
                dotPlaced.place(0, (height - dotPlaced.height) / 2)
                titlePlaced.place(left, top)
                detailPlaced.place(left, top + titlePlaced.height)
                behind.place(width - right - behind.width, (height - behind.height) / 2)
                chevron.place(width - chevron.width, (height - chevron.height) / 2)
            }
        } else {
            val between = 8.dp.roundToPx()
            val height = max(constraints.minHeight, pad + textHeight + between + behind.height + pad)
            layout(width, height) {
                dotPlaced.place(0, pad + (textHeight - dotPlaced.height) / 2)
                titlePlaced.place(left, pad)
                detailPlaced.place(left, pad + titlePlaced.height)
                behind.place(left, pad + textHeight + between)
                chevron.place(width - chevron.width, (height - chevron.height) / 2)
            }
        }
    }
}

/**
 * Something Lara says, the same way everywhere: the time in the accent colour, the sentence in
 * German quotation marks, and optionally a note at the right ("Beginn 14:30"). Wherever
 * quotation marks appear in the app, the words reach the ear. The large form of this row is
 * the [Stage].
 *
 * The note goes under the sentence when the sentence would be left with less than half of
 * the row, or with less than its longest word needs.
 *
 * @param sentence without quotation marks
 */
@Composable
fun SpeechRow(time: String, sentence: String, modifier: Modifier = Modifier, note: String? = null) {
    val scheme = MaterialTheme.colorScheme
    Layout(
        content = {
            Text(time, color = scheme.primary, style = LaraType.monoValue, maxLines = 1, softWrap = false)
            Text("„$sentence“", color = scheme.onSurface, style = MaterialTheme.typography.titleMedium)
            Box { if (note != null) Text(note.glueUnits(), color = scheme.onSurfaceVariant, style = LaraType.monoBody, maxLines = 1, softWrap = false) }
        },
        modifier = modifier.fillMaxWidth().heightIn(min = 40.dp).semantics(mergeDescendants = true) { },
    ) { measurables, constraints ->
        val width = constraints.maxWidth
        val clock = measurables[0].measure(Constraints())
        val left = clock.width + 10.dp.roundToPx()
        val room = (width - left).coerceAtLeast(0)
        val gap = 12.dp.roundToPx()
        val noteWidth = measurables[2].maxIntrinsicWidth(Constraints.Infinity)
        val sentenceWidth = measurables[1].maxIntrinsicWidth(Constraints.Infinity)
        // beside the sentence while that keeps half of the row and room for its longest word
        val leftForWords = room - gap - noteWidth
        val beside = noteWidth == 0 || sentenceWidth <= leftForWords ||
            (leftForWords >= room / 2 && leftForWords >= measurables[1].minIntrinsicWidth(Constraints.Infinity))
        val pad = RowPad.roundToPx()
        if (beside) {
            val remark = measurables[2].measure(Constraints())
            val words = measurables[1].measure(Constraints(maxWidth = (room - if (remark.width > 0) gap + remark.width else 0).coerceAtLeast(0)))
            // all three on the first line's baseline
            val baseline = maxOf(clock[FirstBaseline], words[FirstBaseline], if (remark.width > 0) remark[FirstBaseline] else 0)
            val content = max(baseline - clock[FirstBaseline] + clock.height, baseline - words[FirstBaseline] + words.height)
            val height = max(constraints.minHeight, content + 2 * pad)
            val top = (height - content) / 2
            layout(width, height) {
                clock.place(0, top + baseline - clock[FirstBaseline])
                words.place(left, top + baseline - words[FirstBaseline])
                if (remark.width > 0) remark.place(width - remark.width, top + baseline - remark[FirstBaseline])
            }
        } else {
            val words = measurables[1].measure(Constraints(maxWidth = room))
            val remark = measurables[2].measure(Constraints(maxWidth = room))
            val baseline = max(clock[FirstBaseline], words[FirstBaseline])
            val content = baseline - words[FirstBaseline] + words.height + remark.height
            val height = max(constraints.minHeight, content + 2 * pad)
            val top = (height - content) / 2
            layout(width, height) {
                clock.place(0, top + baseline - clock[FirstBaseline])
                words.place(left, top + baseline - words[FirstBaseline])
                remark.place(left, top + baseline - words[FirstBaseline] + words.height)
            }
        }
    }
}

/**
 * A number at a glance with what it counts: the figure large and in the accent colour, its
 * label beside it on the same baseline ("41 Shelly-Ereignisse"). Two or three of them stand
 * next to each other only when their labels are short; otherwise under each other.
 *
 * @param figure null while there is no value: a short dash stands in its place
 */
@Composable
fun FigureWithLabel(figure: String?, label: String, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val style = MaterialTheme.typography.displaySmall.copy(fontFeatureSettings = "tnum")
    Row(modifier.semantics(mergeDescendants = true) { }) {
        Box(Modifier.alignByBaseline(), contentAlignment = Alignment.Center) {
            // without a value the room and the baseline of a figure stay, so that rows line up
            Text(figure ?: "0", color = if (figure == null) Color.Transparent else scheme.primary, style = style, maxLines = 1, softWrap = false)
            if (figure == null) Box(Modifier.size(width = 16.dp, height = 2.dp).background(scheme.primary))
        }
        Spacer(Modifier.width(12.dp))
        Text(label, modifier = Modifier.alignByBaseline(), color = scheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
    }
}

/**
 * A state in one or two words inside a thin rectangle ("Verbunden", "Angelernt", "Aktiv").
 * It reports; it cannot be tapped. That is what its square corners and its low height say
 * next to a button.
 */
@Composable
fun StatusChip(text: String, modifier: Modifier = Modifier, tone: Tone = Tone.Ok) {
    val tokens = LaraTheme.tokens
    val border = when (tone) {
        Tone.Ok -> MaterialTheme.colorScheme.outline
        Tone.Attention -> tokens.amberBorder
        Tone.Fault -> MaterialTheme.colorScheme.error
        Tone.Off -> tokens.hairline
    }
    Box(
        modifier
            .heightIn(min = 28.dp)
            .background(tokens.fill)
            .border(1.dp, border)
            .padding(horizontal = 12.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = tone.color(), style = MaterialTheme.typography.labelMedium, maxLines = 1, softWrap = false)
    }
}

/**
 * What became of the last thing the owner asked for with the control above it: a small
 * square, the time, and the outcome in plain words ("10:05:40 Gesprochen"). He cannot rely on
 * hearing whether Lara spoke, so the answer stands here and stays until the next one.
 *
 * The outcome wraps under itself, never under the time. A screen reader is told when the
 * line changes.
 *
 * @param outcome what happened ("Gesprochen", "Übersprungen: Sitzung läuft")
 * @param time when, as the journal has it; null for a line that reports nothing yet
 * @param tone amber for something that was skipped, red for something that failed, grey for
 * a line that reports nothing yet
 */
@Composable
fun AnswerLine(outcome: String, modifier: Modifier = Modifier, time: String? = null, tone: Tone = Tone.Ok) {
    val color = tone.color()
    val line = with(LocalDensity.current) { LaraType.monoBody.lineHeight.toDp() }
    Row(modifier.fillMaxWidth().semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }) {
        // the square stands in the middle of the first line, however many lines follow
        Box(Modifier.height(line), contentAlignment = Alignment.Center) { SquareMark(color) }
        Spacer(Modifier.width(8.dp))
        if (time != null) {
            Text(time, color = color, style = LaraType.monoBody, maxLines = 1, softWrap = false)
            Spacer(Modifier.width(monoLetter()))
        }
        Text(outcome.glueUnits(), modifier = Modifier.weight(1f), color = color, style = LaraType.monoBody)
    }
}

/** One letter of the monospace face in the size of a journal line: its advance is 0.6 of its size. */
@Composable
private fun monoLetter() = with(LocalDensity.current) { (LaraType.monoBody.fontSize * 0.6f).toDp() }

/**
 * One thing that happened, in plain German, for the owner and not for the measurement: the
 * time, then what it was, in parts joined by " · " ("Sitzung · 3 Tasten · „Beende“"). The
 * first part is the brightest. The parts wrap under each other, never under the time, and
 * only between two parts.
 *
 * Never the title of an appointment: what is shown here comes from the journal, and titles do
 * not get into the journal.
 */
@Composable
fun EventLine(time: String, text: String, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val parts = text.split(Dot).map { it.trim() }.filter { it.isNotEmpty() }
    Row(modifier.fillMaxWidth().clearAndSetSemantics { this.text = AnnotatedString((listOf(time) + parts).joinToString(", ")) }) {
        Text(time, color = LaraTheme.tokens.textLabel, style = LaraType.monoBody, maxLines = 1, softWrap = false)
        Spacer(Modifier.width(monoLetter()))
        DotLine(
            parts.mapIndexed { index, part ->
                buildAnnotatedString {
                    withStyle(SpanStyle(color = if (index == 0) scheme.onSurface else scheme.onSurfaceVariant)) { append(part.glueUnits()) }
                }
            },
            LaraType.monoBody,
            scheme.onSurfaceVariant,
            Modifier.weight(1f),
        )
    }
}

/** How a [JournalLine] is coloured. Which records count as what is decided by the caller. */
enum class JournalLevel {
    Plain,

    /** A note the owner wrote himself: mint, easy to find again. */
    Marker,

    /** Skipped, busy, waiting: amber. */
    Warning,

    /** Failed, lost, refused: red. */
    Error,
}

/**
 * One record of the journal as it is written: the time first, then the type and its fields,
 * which wrap under the type and never under the time. For the same thing in plain German:
 * [EventLine].
 *
 * @param time with milliseconds ("14:02:11.482"): the journal is a measuring instrument
 * @param type the record's name, as written in the file ("announce_end")
 * @param fields the rest of the record in one string ("reason=hourly result=ok ·dunkel")
 */
@Composable
fun JournalLine(
    time: String,
    type: String,
    modifier: Modifier = Modifier,
    fields: String = "",
    level: JournalLevel = JournalLevel.Plain,
) {
    val tint = when (level) {
        JournalLevel.Plain -> null
        JournalLevel.Marker -> MaterialTheme.colorScheme.primary
        JournalLevel.Warning -> LaraTheme.tokens.amber
        JournalLevel.Error -> MaterialTheme.colorScheme.error
    }
    val typeColor = tint ?: MaterialTheme.colorScheme.onSurface
    Row(modifier.fillMaxWidth().semantics(mergeDescendants = true) { }) {
        Text(
            time,
            color = tint ?: LaraTheme.tokens.textLabel,
            style = LaraType.monoBody,
            maxLines = 1,
            softWrap = false,
        )
        Spacer(Modifier.width(monoLetter()))
        Text(
            buildAnnotatedString {
                withStyle(SpanStyle(color = typeColor)) { append(type) }
                if (fields.isNotEmpty()) {
                    append(" ")
                    append(fields)
                }
            },
            modifier = Modifier.weight(1f),
            color = tint ?: MaterialTheme.colorScheme.onSurfaceVariant,
            style = LaraType.monoBody,
        )
    }
}
