package io.github.domicc.lara.ui.kit

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import io.github.domicc.lara.ui.theme.LaraTheme
import io.github.domicc.lara.ui.theme.LaraType
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * A quantity that has real steps, set by dragging: the loudness of the announcements, which
 * Android keeps as "step 18 of 25". Shown as it is kept, never as a percentage: above the
 * slider stands a label, the step as a large figure and "von 25", so the value is always
 * readable as text.
 *
 * The slider is the dashboard's thin bar with a small upright rectangle to drag. The part
 * still to go is clearly visible, because it shows how far one can drag. It is Material's
 * slider underneath (dragging, keys, a screen reader's "more" and "less"), 48 dp high to
 * touch, and it only ever rests on a step.
 *
 * Nothing is remembered here: [step] is what is shown, and every step the finger reaches is
 * handed to [onStep]. While a finger drags, the thumb follows the finger. At every other
 * moment it stands on [step], also when the caller did not take over what the finger, a tap
 * or a screen reader asked for (Android may refuse a loudness).
 *
 * A tap on the track jumps straight to the step under the finger and counts as a release,
 * as Material's slider does.
 *
 * @param last the highest step; the lowest is [first]
 * @param onRelease called when the finger lets go: the moment to play a sample
 * @param label what the figure counts, shown in capitals above it ("Stufe")
 * @param of the word between the step and the highest step ("von")
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StepSlider(
    step: Int,
    last: Int,
    onStep: (Int) -> Unit,
    modifier: Modifier = Modifier,
    first: Int = 0,
    onRelease: () -> Unit = {},
    enabled: Boolean = true,
    label: String = "Stufe",
    of: String = "von",
) {
    val scheme = MaterialTheme.colorScheme
    val tokens = LaraTheme.tokens
    val active = if (enabled) scheme.primary else tokens.disabled
    val remaining = if (enabled) tokens.sliderTrack else tokens.hairlineQuiet
    Column(modifier.fillMaxWidth()) {
        // Not spoken: the slider below says "Stufe 18 von 25" as its state.
        Column(Modifier.clearAndSetSemantics { }) {
            Caps(label, LaraType.label, tokens.textLabel, spoken = false)
            Row {
                Text(
                    step.toString(),
                    modifier = Modifier.alignByBaseline(),
                    color = if (enabled) scheme.onSurface else scheme.onSurfaceVariant,
                    style = MaterialTheme.typography.displayMedium,
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    "$of $last",
                    modifier = Modifier.alignByBaseline(),
                    color = scheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
        // a slider keeps its range for as long as it lives; another range is another slider
        key(first, last) {
            val state = rememberSliderState(
                value = step.toFloat(),
                steps = (last - first - 1).coerceAtLeast(0),
                trackRange = first.toFloat()..last.toFloat(),
            )
            // the last step handed to the caller, so that none is handed over twice
            val reported = remember { intArrayOf(step) }
            // The caller's step is the truth. Both values are read here, so this runs again
            // whenever the thumb moved or a drag began or ended, by whatever means; and
            // whenever no finger is dragging, the thumb is put back on the caller's step.
            val thumbAt = state.value
            val dragging = state.isDragging
            SideEffect {
                if (!dragging) {
                    if (thumbAt != step.toFloat()) state.value = step.toFloat()
                    reported[0] = step
                }
            }
            Slider(
                state = state,
                onValueChange = { value ->
                    state.value = value
                    val reached = value.roundToInt()
                    if (reached != reported[0]) {
                        reported[0] = reached
                        onStep(reached)
                    }
                },
                modifier = Modifier.fillMaxWidth().semantics { stateDescription = "$label $step $of $last" },
                enabled = enabled,
                onValueChangeFinished = onRelease,
                thumb = {
                    // 4 x 24 dp to see, the full 48 dp of the row to hold
                    Box(Modifier.size(width = 4.dp, height = 48.dp), contentAlignment = Alignment.Center) {
                        Box(Modifier.size(width = 4.dp, height = 24.dp).background(active))
                    }
                },
                track = { sliderState ->
                    // drawn here in full: Material's own track has gaps beside the thumb, round
                    // ends and a dot at the far end, none of which the dashboard's bar has
                    Canvas(Modifier.fillMaxWidth().height(6.dp)) {
                        drawRect(remaining)
                        drawRect(active, size = Size(size.width * sliderState.coercedValueAsFraction, size.height))
                    }
                },
            )
        }
    }
}

/**
 * The dashboard's ring: a thick arc that is open at the bottom, a dashed circle inside it,
 * and in the middle a figure with a short caption. Only for a real proportion, a part of a
 * whole ("9 von 14 Ansagen erzeugt"); a quantity that is set by hand is a [StepSlider].
 *
 * The figure does not grow with the font scale and is made smaller if it would cross the
 * dashed circle. A caption that does not fit inside stands under the ring.
 *
 * @param fraction the part, from 0 to 1
 * @param figure what stands in the middle ("9", "64 %")
 * @param caption what the figure counts ("von 14")
 * @param figureSize the height of the figure's type. Rings that stand next to each other get
 * the same, chosen for the longest of their figures, so that their figures are equally large.
 */
@Composable
fun RingGauge(
    fraction: Float,
    figure: String,
    caption: String,
    modifier: Modifier = Modifier,
    diameter: Dp = 128.dp,
    figureSize: Dp = 32.dp,
) {
    val scheme = MaterialTheme.colorScheme
    val tokens = LaraTheme.tokens
    val part = fraction.coerceIn(0f, 1f)
    val density = LocalDensity.current
    // the dashboard's proportions: stroke 7 on a diameter of 128.5, dashed circle at 0.78 of the arc's radius
    val stroke = diameter * (7f / 128f)
    val dashedRadius = (diameter - stroke) / 2 * 0.78f
    // what a line of text may take inside the dashed circle
    val inside = dashedRadius * 2 - 16.dp

    val base = MaterialTheme.typography.displaySmall
    val measurer = rememberTextMeasurer()
    val figureStyle = with(density) {
        val fixed = base.copy(fontSize = figureSize.toSp(), lineHeight = (figureSize * 1.125f).toSp(), letterSpacing = (-0.04).em)
        val natural = measurer.measure(figure, fixed, maxLines = 1, softWrap = false).size.width
        val room = inside.toPx()
        if (natural <= room) fixed else fixed.copy(fontSize = fixed.fontSize * (room / natural), lineHeight = fixed.lineHeight * (room / natural))
    }

    Layout(
        content = {
            Canvas(Modifier.size(diameter)) {
                val line = stroke.toPx()
                val arc = Size(size.width - line, size.height - line)
                val corner = Offset(line / 2, line / 2)
                drawCircle(scheme.surfaceContainerLow, radius = size.minDimension / 2 - line)
                // open for 80 degrees at the bottom; the ends are cut straight
                drawArc(tokens.hairlineQuiet, 130f, 280f, false, corner, arc, style = Stroke(line, cap = StrokeCap.Butt))
                if (part > 0f) {
                    drawArc(scheme.primary, 130f, 280f * part, false, corner, arc, style = Stroke(line, cap = StrokeCap.Butt))
                }
                // sixty dashes that close exactly
                val radius = dashedRadius.toPx()
                val pitch = (2 * PI * radius / 60).toFloat()
                val dash = pitch * 0.6f
                drawCircle(
                    tokens.dash,
                    radius = radius,
                    style = Stroke(1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, pitch - dash))),
                )
            }
            Text(figure, color = scheme.onSurface, style = figureStyle, maxLines = 1, softWrap = false)
            Text(caption, color = scheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
        },
        modifier = modifier.semantics(mergeDescendants = true) {
            progressBarRangeInfo = ProgressBarRangeInfo(part, 0f..1f)
        },
    ) { measurables, constraints ->
        val ring = measurables[0].measure(Constraints())
        val number = measurables[1].measure(Constraints())
        val captionWidth = measurables[2].maxIntrinsicWidth(Constraints.Infinity)
        val captionHeight = measurables[2].maxIntrinsicHeight(captionWidth)
        // the chord of the dashed circle at the caption's lower edge, when figure and caption stand centred together
        val below = (number.height + captionHeight) / 2f
        val radius = dashedRadius.toPx()
        val chord = if (below < radius) 2 * sqrt(radius * radius - below * below) - 8.dp.toPx() else 0f
        if (captionWidth <= chord) {
            val caption = measurables[2].measure(Constraints())
            layout(ring.width, ring.height) {
                ring.place(0, 0)
                val top = (ring.height - number.height - caption.height) / 2
                number.place((ring.width - number.width) / 2, top)
                caption.place((ring.width - caption.width) / 2, top + number.height)
            }
        } else {
            val widest = if (constraints.hasBoundedWidth) max(constraints.maxWidth, ring.width) else Constraints.Infinity
            val caption = measurables[2].measure(Constraints(maxWidth = widest))
            val width = max(ring.width, caption.width)
            val gap = 4.dp.roundToPx()
            layout(width, ring.height + gap + caption.height) {
                val x = (width - ring.width) / 2
                ring.place(x, 0)
                number.place(x + (ring.width - number.width) / 2, (ring.height - number.height) / 2)
                caption.place((width - caption.width) / 2, ring.height + gap)
            }
        }
    }
}

/**
 * The dashboard's thin bar: 6 dp high, square ends, filled from the left. Read-only; the
 * number it shows is always printed next to it.
 *
 * @param fraction from 0 to 1
 */
@Composable
fun ThinBar(fraction: Float, modifier: Modifier = Modifier) {
    val part = fraction.coerceIn(0f, 1f)
    val track = LaraTheme.tokens.hairlineQuiet
    val fill = MaterialTheme.colorScheme.primary
    Canvas(
        modifier.fillMaxWidth().height(6.dp).semantics { progressBarRangeInfo = ProgressBarRangeInfo(part, 0f..1f) },
    ) {
        drawRect(track)
        drawRect(fill, size = Size(size.width * part, size.height))
    }
}
