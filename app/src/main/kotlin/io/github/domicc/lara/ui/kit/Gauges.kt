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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import io.github.domicc.lara.ui.theme.LaraTheme
import io.github.domicc.lara.ui.theme.LaraType
import kotlin.math.roundToInt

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
 * @param figure what stands in place of the step's number while there is no step to show
 * (a short dash); the thumb then stands at [step] all the same, so pass [first]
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
    figure: String = step.toString(),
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
                    figure,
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
                modifier = Modifier.fillMaxWidth().semantics { stateDescription = "$label $figure $of $last" },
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
