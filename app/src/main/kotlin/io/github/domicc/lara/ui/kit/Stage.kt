package io.github.domicc.lara.ui.kit

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.CacheDrawScope
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import io.github.domicc.lara.ui.theme.LaraGrid
import io.github.domicc.lara.ui.theme.LaraTheme
import io.github.domicc.lara.ui.theme.LaraType
import io.github.domicc.lara.ui.theme.StageColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * What the [Stage] shows. Every text comes from the caller, as it would be written in a
 * sentence; the stage sets the capitals and the quotation marks. A corner label made of
 * parts joined by " · " breaks only between its parts.
 *
 * None of these is a data class, on purpose: a sentence here can be the title of an
 * appointment, and titles must not get into a log by way of a `toString`. A caller should
 * `remember` the state it passes, or the stage is laid out again with every recomposition.
 */
@Immutable
sealed interface StageState {
    /** Top left, first line, in the stage's own mint ("Nächste Ansage"). */
    val caption: String?

    /** Top left, second line ("in 18 Minuten"). */
    val detail: String?

    /** Bottom left, after the small square: where the sentence comes from ("Termin · Beginn 14:30"). */
    val source: String?

    /** Bottom right: what comes after, or when this ends ("Danach 15:00"). */
    val note: String?

    /**
     * The next thing Lara will say on her own.
     *
     * @param sentence what she will say, without quotation marks ("In 10 Minuten: Zahnarzt")
     * @param time when, large at the top right ("14:20")
     */
    class Next(
        val sentence: String,
        val time: String,
        override val caption: String? = null,
        override val detail: String? = null,
        override val source: String? = null,
        override val note: String? = null,
    ) : StageState

    /**
     * Something is going into the ear: a session is open, or Lara is speaking outside one.
     * Rings leave the plate.
     *
     * @param clock how long the session has run ("0:12"); null when no session is open and
     * there is nothing to count
     * @param said the last thing that went into the ear, without quotation marks ("Taste 1
     * kurz"); null while nothing has been said yet
     * @param waiting what stands there instead while [said] is null ("Sitzung läuft.")
     */
    class Session(
        val clock: String?,
        val said: String?,
        val waiting: String,
        override val caption: String? = null,
        override val detail: String? = null,
        override val source: String? = null,
        override val note: String? = null,
    ) : StageState

    /**
     * No sentence to show: nothing is planned, or what is planned could not be found out.
     *
     * @param text said plainly, not as a quotation ("Keine Ansage in den nächsten 24 Stunden.",
     * "Der Kalender des Telefons ließ sich nicht lesen.")
     * @param tone [Tone.Off] when nothing is the matter. With [Tone.Attention] or [Tone.Fault]
     * the text is a warning: it stands in the full text colour, and the detail line and the
     * small square take the tone's colour.
     */
    class Empty(
        val text: String,
        val tone: Tone = Tone.Off,
        override val caption: String? = null,
        override val detail: String? = null,
        override val source: String? = null,
        override val note: String? = null,
    ) : StageState

    /**
     * The hearing aid is chosen but not connected. Not a fault: it lies in its charger every
     * night. The plate is dark, the sentence is plain and ends in an amber full stop.
     *
     * @param sentence without the full stop ("Hörgerät nicht verbunden")
     * @param line the reassurance under it ("Liegt es im Ladegerät, ist das in Ordnung.")
     * @param time the announcement that will not be heard, if there is one ("14:20")
     */
    class Calm(
        val sentence: String,
        val line: String,
        val time: String? = null,
        override val caption: String? = null,
        override val detail: String? = null,
        override val source: String? = null,
        override val note: String? = null,
    ) : StageState
}

/**
 * The stage of the start screen. On the dashboard a figure stands here; the app is a voice in
 * an ear, so here stands the sentence that voice says next, in quotation marks, with its time.
 * No figure is drawn or hinted at. Wherever quotation marks appear in the app, the words
 * reach the ear.
 *
 * Behind the sentence is the dashboard's scenery: a tall glow, a ring of arcs around the
 * sentence, a horizon with a floor grid, and a plate. All of that is atmosphere. NO state can
 * be read only from it: what is the case is said by the sentence, the corner labels and the
 * time. The one live sign is the pair of rings that leave the plate while something goes into
 * the ear, and the words say that too.
 *
 * Size. Reaches from bracket line to bracket line (inside a [BracketFrame]:
 * `Modifier.toBracketLine()`). At least 300 dp high; it grows with the font scale and with a
 * sentence of up to three lines. On a screen that has height left over it should take that
 * height, up to a square as on the dashboard: `Modifier.takesSpare(upToWidth = 1f)` on the
 * stage and `Modifier.takesSpare()` on the frame around it. At 300 dp it is a letterbox; with
 * 430 dp and more the ring has the dashboard's proportion. From 360 dp on the sentence is set
 * one step larger, if it then still fits in two lines: the largest room does not get the
 * smallest sentence.
 *
 * Everything is drawn from the size the stage really has. A corner label takes two lines at
 * most (at the top left: the caption one, the detail two); when the two labels at the foot do
 * not fit side by side, the right one goes under the left. The ring is one piece or it is not
 * there: its radius is chosen so that it runs clear of the sentence and of every label, a
 * sentence that is too wide for it is set in two lines if that brings it inside, and an arc
 * that would still run into a label ends short of it. When less than most of the arc would
 * be left, no arc is drawn at all. The grid ends above the labels at the foot.
 *
 * When a real fault is up, the start screen shows an [AlertBlock] in the stage's place and
 * not the stage.
 *
 * @param moving whether the rings may move; when not, two rings stand still
 */
@Composable
fun Stage(state: StageState, modifier: Modifier = Modifier, moving: Boolean = motionEnabled()) {
    // The sentence grows with the stage: on a tall screen the stage becomes a square, and a
    // sentence in the type of the low stage would be the smallest thing in the largest room.
    BoxWithConstraints(modifier, propagateMinConstraints = true) {
        val measurer = rememberTextMeasurer()
        val large = MaterialTheme.typography.headlineMedium.copy(fontSize = 34.sp, lineHeight = 39.sp)
        val words = when (state) {
            is StageState.Next -> "„${state.sentence}“"
            is StageState.Session -> state.said?.let { "„$it“" } ?: state.waiting
            is StageState.Empty -> state.text
            is StageState.Calm -> state.sentence + "."
        }
        val roomy = minHeight >= RoomyFrom && constraints.hasBoundedWidth &&
            // only a sentence that stays within two lines: a long title keeps the smaller type
            remember(words, constraints.maxWidth, large) {
                measurer.measure(words, large.copy(lineBreak = LineBreak.Heading), constraints = Constraints(maxWidth = constraints.maxWidth * 7 / 10)).lineCount <= 2
            }
        StageBody(state, if (roomy) large else MaterialTheme.typography.headlineMedium, moving)
    }
}

/** From this height on the stage sets its sentence one step larger. */
private val RoomyFrom = 360.dp

@Composable
private fun StageBody(state: StageState, sentenceStyle: TextStyle, moving: Boolean) {
    val scheme = MaterialTheme.colorScheme
    val tokens = LaraTheme.tokens
    val colors = tokens.stage
    val calm = state is StageState.Calm
    val session = state is StageState.Session

    // read in the layer of each ring only: a moving ring recomposes nothing and redraws nothing
    val phase: State<Float>? = if (session && moving) {
        rememberInfiniteTransition(label = "stage").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(1600, easing = LinearEasing)),
            label = "rings",
        )
    } else {
        null
    }
    val lit = !calm

    val sentence: AnnotatedString
    val sentenceColor: Color
    val quoted: Boolean
    val line: String?
    val time: String?
    // what the detail line and the small square say with their colour
    var warn: Color? = null
    when (state) {
        is StageState.Next -> {
            sentence = AnnotatedString("„${state.sentence}“")
            sentenceColor = scheme.onSurface
            quoted = true
            line = null
            time = state.time
        }
        is StageState.Session -> {
            sentence = AnnotatedString(state.said?.let { "„$it“" } ?: state.waiting)
            sentenceColor = if (state.said != null) scheme.onSurface else scheme.onSurfaceVariant
            quoted = state.said != null
            line = null
            time = state.clock
        }
        is StageState.Empty -> {
            sentence = AnnotatedString(state.text)
            sentenceColor = if (state.tone == Tone.Off || state.tone == Tone.Ok) scheme.onSurfaceVariant else scheme.onSurface
            quoted = false
            line = null
            time = null
            if (state.tone == Tone.Attention || state.tone == Tone.Fault) warn = state.tone.color()
        }
        is StageState.Calm -> {
            sentence = buildAnnotatedString {
                append(state.sentence)
                withStyle(SpanStyle(color = tokens.amber)) { append(".") }
            }
            sentenceColor = scheme.onSurface
            quoted = false
            line = state.line
            time = state.time
            warn = tokens.amber
        }
    }
    val labelLine = with(LocalDensity.current) { LaraType.label.lineHeight.toDp() }
    val lineStyle = MaterialTheme.typography.bodyMedium

    val spoken = listOfNotNull(state.caption, state.detail, time, sentence.text, line, state.source, state.note)
        .joinToString(", ")

    // written when the stage is placed, read when its scenery is drawn
    var geometry by remember { mutableStateOf<StageGeometry?>(null) }

    Layout(
        content = {
            // 0: top left
            Column {
                state.caption?.let { Caps(it, LaraType.label, colors.label, maxLines = 1) }
                state.detail?.let { Caps(it, LaraType.label, warn ?: scheme.onSurfaceVariant, maxLines = 2) }
            }
            // 1: top right
            Box {
                if (time != null) {
                    Text(
                        time,
                        color = if (calm) scheme.onSurfaceVariant else scheme.primary,
                        style = LaraType.monoDisplay,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
            // 2: the sentence
            Words(sentence, sentenceColor, sentenceStyle, line, quoted, divideWords = false)
            // 3: bottom left
            Row {
                state.source?.let {
                    Box(Modifier.height(labelLine), contentAlignment = Alignment.Center) { SquareMark(warn ?: scheme.primary, size = 5.dp) }
                    Spacer(Modifier.width(FootMarkGap))
                    Caps(it, LaraType.label, scheme.onSurfaceVariant, maxLines = 2)
                }
            }
            // 4: bottom right
            Box {
                state.note?.let { Caps(it, LaraType.label, scheme.onSurfaceVariant, textAlign = TextAlign.End, maxLines = 2) }
            }
            // 5: the sentence once more, with its words divided. Only one of the two is ever laid out.
            Words(sentence, sentenceColor, sentenceStyle, line, quoted, divideWords = true)
            // 6, 7: the two rings that leave the plate, half a cycle apart
            if (session) {
                Ring(colors.plateRim, phase, ahead = 0f, still = 1.05f to 0.45f)
                Ring(colors.plateRim, phase, ahead = 0.5f, still = 1.11f to 0.22f)
            }
        },
        modifier = Modifier
            .fillMaxWidth()
            .clipToBounds()
            // Brushes, strokes and the pieces of the arcs are built once for a geometry and kept.
            // Nothing in here changes while a session runs: the moving rings are layers of their own.
            .drawWithCache {
                val scenery = geometry?.let { Scenery(it, colors, lit, this) }
                onDrawBehind { scenery?.run { draw() } }
            }
            // one thing for a screen reader, read in the order a sentence would have
            .clearAndSetSemantics { text = AnnotatedString(spoken) },
    ) { measurables, constraints ->
        val width = if (constraints.hasBoundedWidth) constraints.maxWidth else 416.dp.roundToPx()
        val edge = LaraGrid.inset.roundToPx()
        val gap = 16.dp.roundToPx()
        val inner = width - 2 * edge

        // the time is never cut; the label beside it gets what is left
        val clock = measurables[1].measure(Constraints(maxWidth = inner))
        val besideClock = if (clock.width > 0) inner - clock.width - gap else inner
        val topLeft = measurables[0].measure(Constraints(maxWidth = besideClock.coerceAtLeast(inner / 3)))

        // The two labels at the foot stand side by side when each can have a width in which none
        // of its words is broken and it takes two lines at most. Otherwise the right one goes
        // under the left.
        val left = measurables[3]
        val right = measurables[4]
        val leftNatural = left.maxIntrinsicWidth(Constraints.Infinity)
        val rightNatural = right.maxIntrinsicWidth(Constraints.Infinity)
        val forBoth = if (leftNatural > 0 && rightNatural > 0) inner - gap else inner
        val twoLines = 2 * LaraType.label.lineHeight.roundToPx() + 2
        fun holds(label: Measurable, at: Int) =
            at >= label.minIntrinsicWidth(Constraints.Infinity) && label.minIntrinsicHeight(at) <= twoLines
        val sideBySide: Pair<Int, Int>? = when {
            leftNatural + rightNatural <= forBoth -> leftNatural to rightNatural
            rightNatural <= forBoth / 2 && holds(left, forBoth - rightNatural) -> forBoth - rightNatural to rightNatural
            leftNatural <= forBoth / 2 && holds(right, forBoth - leftNatural) -> leftNatural to forBoth - leftNatural
            holds(left, forBoth / 2) && holds(right, forBoth / 2) -> forBoth / 2 to forBoth / 2
            else -> null
        }
        val indent = (5.dp + FootMarkGap).roundToPx()
        val bottomLeft = left.measure(Constraints(maxWidth = sideBySide?.first ?: inner))
        val bottomRight = right.measure(Constraints(maxWidth = sideBySide?.second ?: (inner - indent)))
        val footHeight = if (sideBySide != null) max(bottomLeft.height, bottomRight.height) else bottomLeft.height + bottomRight.height

        // The sentence keeps a tenth of the width free on each side, 44 dp at most. A word that
        // is longer than that leaves may use the room up to 12 dp from the edges, and only a
        // word that is too long even for that is divided.
        val usual = (width * 0.105f).roundToInt().coerceIn(16.dp.roundToPx(), 44.dp.roundToPx())
        val least = 12.dp.roundToPx()
        val longestWord = measurables[2].minIntrinsicWidth(Constraints.Infinity)
        val side = if (longestWord > width - 2 * usual) max(least, (width - longestWord) / 2) else usual
        val divide = longestWord > width - 2 * least
        val wordsMeasurable = measurables[if (divide) 5 else 2]
        val wide = width - 2 * side

        // From the top: 12 dp, the labels, 12 dp, the room of the sentence, the horizon.
        // From the bottom: 9 dp, the labels, 34 dp up to the middle of the plate, 42 dp up to the horizon.
        val topPad = 12.dp.roundToPx()
        val bottomPad = 9.dp.roundToPx()
        val roomTop = topPad + max(topLeft.height, clock.height) + 12.dp.roundToPx()
        val floor = 42.dp.roundToPx() + 34.dp.roundToPx() + footHeight + bottomPad
        fun heightFor(words: Int) = max(max(StageMinHeight.roundToPx(), roomTop + words + 16.dp.roundToPx() + floor), constraints.minHeight)

        // The ring: round the middle of the sentence's room, and no larger than the stage
        // above it, the plate's rim below it and the width allow.
        fun largestRing(height: Int): Float {
            val horizon = height - floor
            return minOf((roomTop + horizon) / 2f - 6.dp.toPx(), (horizon - roomTop) / 2f + 52.dp.toPx(), width / 2f - 6.dp.toPx())
        }
        val aroundX = 12.dp.toPx()
        val aroundY = 4.dp.toPx()
        fun ringAround(boxWidth: Int, boxHeight: Int): Float {
            val x = boxWidth / 2f + aroundX
            val y = boxHeight / 2f + aroundY
            return sqrt(x * x + y * y)
        }

        // First the sentence as wide as it may be. If no ring goes round that, and it would
        // stand inside the ring in two lines, it is set in two lines.
        var wordsWidth = wide
        val natural = wordsMeasurable.maxIntrinsicWidth(Constraints.Infinity)
        val atFullWidth = wordsMeasurable.minIntrinsicHeight(wide)
        if (!divide && ringAround(min(natural, wide), atFullWidth) > largestRing(heightFor(atFullWidth))) {
            val oneLine = wordsMeasurable.minIntrinsicHeight(natural)
            val inTwo = oneLine + sentenceStyle.lineHeight.roundToPx() + if (line != null) lineStyle.lineHeight.roundToPx() else 0
            val ring = largestRing(heightFor(inTwo))
            val y = inTwo / 2f + aroundY
            if (ring > y) {
                val inside = (2 * (sqrt(ring * ring - y * y) - aroundX)).toInt()
                if (inside in longestWord until wide && wordsMeasurable.minIntrinsicHeight(inside) <= inTwo) wordsWidth = inside
            }
        }
        val words = wordsMeasurable.measure(Constraints(maxWidth = wordsWidth))

        val height = heightFor(words.height)
        val horizon = height - floor
        val plateY = horizon + 42.dp.roundToPx()
        val wordsY = roomTop + (horizon - roomTop - words.height) / 2
        val footTop = height - bottomPad - footHeight

        val topLeftAt = Offset(edge.toFloat(), topPad.toFloat())
        val clockAt = Offset((width - edge - clock.width).toFloat(), topPad.toFloat())
        val wordsAt = Offset((width - words.width) / 2f, wordsY.toFloat())
        val bottomLeftAt = Offset(edge.toFloat(), (height - bottomPad - if (sideBySide != null) bottomLeft.height else footHeight).toFloat())
        val bottomRightAt = if (sideBySide != null) {
            Offset((width - edge - bottomRight.width).toFloat(), (height - bottomPad - bottomRight.height).toFloat())
        } else {
            Offset((edge + indent).toFloat(), (height - bottomPad - bottomRight.height).toFloat())
        }

        fun around(at: Offset, placeable: Placeable, x: Int, y: Int): Rect? =
            if (placeable.width == 0 || placeable.height == 0) {
                null
            } else {
                Rect(at.x - x, at.y - y, at.x + placeable.width + x, at.y + placeable.height + y)
            }
        val keepClear = listOfNotNull(
            around(topLeftAt, topLeft, 8.dp.roundToPx(), 6.dp.roundToPx()),
            around(clockAt, clock, 8.dp.roundToPx(), 4.dp.roundToPx()),
            around(wordsAt, words, 10.dp.roundToPx(), 2.dp.roundToPx()),
            around(bottomLeftAt, bottomLeft, 6.dp.roundToPx(), 2.dp.roundToPx()),
            around(bottomRightAt, bottomRight, 6.dp.roundToPx(), 2.dp.roundToPx()),
        )
        val centre = Offset(width / 2f, (roomTop + horizon) / 2f)
        // One piece or nothing. The largest of a few radii at which the solid arc touches nothing;
        // failing that, the radius that leaves the longest piece, if that is still most of the
        // arc: it then ends short of the label it would have run into. Never two pieces.
        val largest = largestRing(height)
        val smallest = ringAround(words.width, words.height)
        var solid: ArcPiece? = null
        if (largest >= smallest) {
            var longest: ArcPiece? = null
            for (step in 0..6) {
                val radius = largest - (largest - smallest) * step / 6f
                val piece = longestOpenPiece(centre, radius, SolidStart, SolidSweep, keepClear) ?: continue
                if (piece.sweep >= SolidSweep - 1.5f) {
                    solid = piece
                    break
                }
                if (longest == null || piece.sweep > longest.sweep) longest = piece
            }
            if (solid == null) solid = longest?.takeIf { it.sweep >= max(120f, 0.6f * SolidSweep) }
        }
        // The dashed arcs lie inside the solid one. A piece of them is drawn when it is long
        // enough to read as part of a circle; a shorter one would be a stray mark.
        val dashed = solid?.let { ring ->
            listOf(160f, -20f).mapNotNull { start ->
                longestOpenPiece(centre, ring.radius * 0.805f, start, 90f, keepClear)?.takeIf { it.sweep >= 45f }
            }
        }.orEmpty()
        val plateSize = Size(0.867f * width, 44.dp.toPx())
        val arranged = StageGeometry(
            horizon = horizon.toFloat(),
            plate = plateY.toFloat(),
            plateSize = plateSize,
            // the grid ends above the row of labels at the foot, or at the lower edge when there is none
            gridEnd = if (footHeight > 0) footTop - 4.dp.toPx() else height.toFloat(),
            centre = centre,
            solid = solid,
            dashed = dashed,
        )
        val rings = measurables.drop(6).map { it.measure(Constraints.fixed(plateSize.width.roundToInt(), plateSize.height.roundToInt())) }

        layout(width, height) {
            geometry = arranged
            for (ring in rings) ring.place(((width - ring.width) / 2f).roundToInt(), (plateY - ring.height / 2f).roundToInt())
            topLeft.place(topLeftAt.x.roundToInt(), topLeftAt.y.roundToInt())
            clock.place(clockAt.x.roundToInt(), clockAt.y.roundToInt())
            words.place(wordsAt.x.roundToInt(), wordsAt.y.roundToInt())
            bottomLeft.place(bottomLeftAt.x.roundToInt(), bottomLeftAt.y.roundToInt())
            bottomRight.place(bottomRightAt.x.roundToInt(), bottomRightAt.y.roundToInt())
        }
    }
}

/**
 * The sentence in the middle of the stage, and for the calm state the line under it.
 *
 * @param quoted the sentence stands in quotation marks. When it is too long for three lines
 * it is shortened here, so that it still ends in "…" and the closing mark.
 * @param divideWords for a sentence with a word that is longer than a line. What Lara says is
 * German whatever language the phone is set to, so such a word is divided by German rules and
 * not cut where the line happens to end. Not the default: with it on, Android also divides
 * words that would have fitted on the next line ("In 10 Minu-ten").
 */
@Composable
private fun Words(sentence: AnnotatedString, color: Color, style: TextStyle, line: String?, quoted: Boolean, divideWords: Boolean) {
    // how many letters of a sentence that does not fit are kept; found by laying it out
    var keep by remember(sentence) { mutableIntStateOf(Int.MAX_VALUE) }
    var laidOutAt by remember(sentence) { mutableIntStateOf(-1) }
    val shown = if (keep >= sentence.length) {
        sentence
    } else {
        AnnotatedString(sentence.text.take(keep).trimEnd().trimEnd(',', ':', ';', '.', '-') + "…“")
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            shown,
            color = color,
            style = style.copy(
                lineBreak = LineBreak.Heading,
                hyphens = if (divideWords) Hyphens.Auto else Hyphens.None,
                localeList = German,
            ),
            textAlign = TextAlign.Center,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
            onTextLayout = { result ->
                val at = result.layoutInput.constraints.maxWidth
                val startAgain = at != laidOutAt && keep != Int.MAX_VALUE
                laidOutAt = at
                if (startAgain) {
                    // another width: from the whole sentence again
                    keep = Int.MAX_VALUE
                } else if (quoted && result.hasVisualOverflow) {
                    // two letters less with every pass, until "…" and the closing mark fit as well
                    val visible = result.getLineEnd(result.lineCount - 1, visibleEnd = true)
                    keep = (min(keep, visible) - 2).coerceAtLeast(1)
                }
            },
        )
        if (line != null) {
            Spacer(Modifier.height(8.dp))
            Text(
                line,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                // lines of about equal length: no last line with one word on it
                style = MaterialTheme.typography.bodyMedium.copy(lineBreak = LineBreak.Heading),
                textAlign = TextAlign.Center,
            )
        }
    }
}

/**
 * One of the two rings that leave the rim of the plate while something goes into the ear:
 * it grows by a ninth and fades out. A layer of its own, as large as the plate: while it
 * moves, only the layer's scale and opacity change and nothing is drawn again.
 *
 * @param ahead how far this ring is ahead in the cycle, from 0 to 1
 * @param still the scale and the opacity the ring stands at when nothing may move
 */
@Composable
private fun Ring(color: Color, phase: State<Float>?, ahead: Float, still: Pair<Float, Float>) {
    Box(
        Modifier
            .graphicsLayer {
                val at = phase?.let { (it.value + ahead) % 1f }
                val grown = if (at == null) still.first else 1f + 0.11f * at
                scaleX = grown
                scaleY = grown
                alpha = if (at == null) still.second else 0.55f * (1f - at)
            }
            .drawBehind { drawOval(color, style = Stroke(1.dp.toPx())) },
    )
}

private val StageMinHeight = 300.dp

private val FootMarkGap = 8.dp

private val German = LocaleList("de")

/** The solid arc: from just right of six o'clock, clockwise over nine and twelve, to one o'clock. */
private const val SolidStart = 78f
private const val SolidSweep = 212f

/** A piece of a circle round the middle of the stage. Angles in degrees, clockwise from three o'clock. */
private data class ArcPiece(val radius: Float, val start: Float, val sweep: Float)

/** Where the scenery stands, in pixels of the stage. Worked out from the texts' real sizes. */
private data class StageGeometry(
    val horizon: Float,
    /** The middle of the plate. */
    val plate: Float,
    val plateSize: Size,
    val gridEnd: Float,
    /** The middle of the glow and of the ring. */
    val centre: Offset,
    val solid: ArcPiece?,
    val dashed: List<ArcPiece>,
)

/**
 * The longest piece of an arc that runs through none of [clear]; null when there is none.
 * Found by walking along the arc in whole degrees, once when the stage is laid out.
 */
private fun longestOpenPiece(centre: Offset, radius: Float, start: Float, sweep: Float, clear: List<Rect>): ArcPiece? {
    var best: ArcPiece? = null
    var from = Float.NaN
    var angle = 0f
    while (true) {
        val radians = (start + angle) * (PI.toFloat() / 180f)
        val point = centre + Offset(radius * cos(radians), radius * sin(radians))
        val open = angle <= sweep && clear.none { it.contains(point) }
        if (open && from.isNaN()) from = angle
        if (!open && !from.isNaN()) {
            val length = min(angle, sweep) - from
            if (best == null || length > best.sweep) best = ArcPiece(radius, start + from, length)
            from = Float.NaN
        }
        if (angle > sweep) break
        angle += 1f
    }
    return best
}

/**
 * The scenery of the stage, ready to be drawn: everything that costs something to make is
 * made here, once for a geometry. Back to front; no layer and no blur.
 *
 * @param lit false for the plate of the calm state: no glow, a dim rim, an opaque fill
 */
private class Scenery(private val at: StageGeometry, private val colors: StageColors, private val lit: Boolean, scope: CacheDrawScope) {
    private val line = with(scope) { 1.dp.toPx() }
    private val glowRadius = 0.6f * scope.size.height
    private val glow = Brush.radialGradient(
        0f to colors.glow,
        0.45f to colors.glow.copy(alpha = 0.55f),
        1f to colors.glow.copy(alpha = 0f),
        center = at.centre,
        radius = glowRadius.coerceAtLeast(1f),
    )
    private val gridFade: Brush
    private val gridSpread = with(scope) { 96.dp.toPx() / 177.dp.toPx() }
    private val vanishing = Offset(at.centre.x, at.horizon - with(scope) { 81.dp.toPx() })
    private val across: List<Pair<Float, Float>>
    private val hazeHeight = with(scope) { 22.dp.toPx() }
    private val haze = Brush.verticalGradient(listOf(colors.haze.copy(alpha = 0f), colors.haze), startY = at.horizon - hazeHeight, endY = at.horizon)
    private val horizon = Brush.horizontalGradient(listOf(colors.horizonEdge, colors.horizonCentre, colors.horizonEdge))
    private val dashes = with(scope) { PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 2.dp.toPx())) }
    private val plateGlow: List<Pair<Float, Float>>
    private val innerPlate = with(scope) { Size(at.plateSize.width * (0.717f / 0.867f), 27.dp.toPx()) }

    init {
        with(scope) {
            // the grid's lines get brighter towards the viewer and fade out over their last 12 dp
            val length = (at.gridEnd - at.horizon).coerceAtLeast(1f)
            val fadeFrom = (1f - 12.dp.toPx() / length).coerceIn(0f, 1f)
            gridFade = Brush.verticalGradient(
                0f to colors.gridFar,
                fadeFrom to colors.gridNear,
                1f to colors.gridNear.copy(alpha = 0f),
                startY = at.horizon,
                endY = at.gridEnd,
            )
            across = listOf(11.dp to 0.55f, 25.dp to 0.70f, 42.dp to 0.85f, 63.dp to 1f).map { (below, alpha) ->
                val y = at.horizon + below.toPx()
                y to alpha * ((at.gridEnd - y) / 12.dp.toPx()).coerceIn(0f, 1f)
            }
            // The plate's glow: fifteen strokes on top of each other, each 1 dp wider on both
            // sides than the one before, with opacities chosen so that together they fall off
            // smoothly from the rim outwards, the way the dashboard's blur does.
            val reach = 15
            fun wanted(distance: Int): Float {
                val tail = exp(-reach / 6.5f)
                return 0.95f * (exp(-distance / 6.5f) - tail) / (1f - tail)
            }
            val strokes = mutableListOf<Pair<Float, Float>>()
            var below = 0f
            for (ring in reach downTo 1) {
                val together = wanted(ring - 1)
                strokes += 2 * ring.dp.toPx() to 1f - (1f - together) / (1f - below)
                below = together
            }
            plateGlow = strokes
        }
    }

    fun DrawScope.draw() {
        val width = size.width
        val height = size.height
        val middle = at.centre.x

        // 1. The glow behind the sentence: an ellipse, not a spotlight. Nothing on paper.
        if (colors.glow.alpha > 0f && glowRadius > 0f) {
            scale(scaleX = 0.49f * width / glowRadius, scaleY = 1f, pivot = at.centre) {
                drawCircle(glow, radius = glowRadius, center = at.centre)
            }
        }

        // 2. The floor: lines that run to a point 81 dp above the horizon, and four across.
        //    It ends above the labels at the foot; nothing of it stands between or beside them.
        clipRect(top = at.horizon, bottom = at.gridEnd) {
            val spread = gridSpread * (height - vanishing.y)
            for (k in -6..6) {
                drawLine(gridFade, vanishing, Offset(middle + k * spread, height), line)
            }
            for ((y, alpha) in across) {
                if (alpha > 0f) drawLine(colors.gridNear.copy(alpha = colors.gridNear.alpha * alpha), Offset(0f, y), Offset(width, y), line)
            }
        }

        // 3. Haze above the horizon, and the horizon itself, brightest in the middle.
        if (colors.haze.alpha > 0f) {
            drawRect(haze, topLeft = Offset(0f, at.horizon - hazeHeight), size = Size(width, hazeHeight))
        }
        drawRect(horizon, topLeft = Offset(0f, at.horizon - line), size = Size(width, 2 * line))

        // 4. The ring around the sentence. Its pieces were chosen when the stage was laid out.
        fun arc(piece: ArcPiece, color: Color, stroke: Stroke) = drawArc(
            color,
            piece.start,
            piece.sweep,
            false,
            at.centre - Offset(piece.radius, piece.radius),
            Size(2 * piece.radius, 2 * piece.radius),
            style = stroke,
        )
        at.solid?.let { arc(it, colors.arc, Stroke(line)) }
        for (piece in at.dashed) arc(piece, colors.dash, Stroke(line, pathEffect = dashes))

        // 5. The plate.
        val centre = Offset(middle, at.plate)
        fun oval(size: Size, color: Color, stroke: Float? = null) = drawOval(
            color,
            topLeft = centre - Offset(size.width / 2, size.height / 2),
            size = size,
            style = if (stroke == null) Fill else Stroke(stroke),
        )
        if (lit && colors.plateGlow.alpha > 0f) {
            for ((wide, alpha) in plateGlow) oval(at.plateSize, colors.plateGlow.copy(alpha = alpha), wide)
        }
        oval(at.plateSize, if (lit) colors.plateFill else colors.plateRestingFill)
        oval(at.plateSize, if (lit) colors.plateRim else colors.plateResting, line)
        oval(innerPlate, if (lit) colors.plateInner else colors.plateResting.copy(alpha = 0.6f), line)
    }
}
