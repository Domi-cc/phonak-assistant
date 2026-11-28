package io.github.domicc.lara.ui.kit

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import io.github.domicc.lara.ui.theme.AlertColors
import io.github.domicc.lara.ui.theme.LaraTheme
import io.github.domicc.lara.ui.theme.LaraType
import java.util.Locale

/**
 * The red block: the dashboard's alarm, as a block and not as a screen, so that the menu and
 * the rows below it stay usable. A full 1 dp frame instead of corner brackets, a strip of
 * capitals at the top and at the bottom, and everything between them centred: a ring with a
 * warning sign, a kicker, the heading in capitals with a red exclamation mark, a short bar,
 * what is wrong in one sentence, what to do about it, and up to two buttons.
 *
 * For a REAL fault only: no hearing aid chosen, a permission missing, the assistant role
 * missing, the listener not running. A hearing aid that is chosen but not connected is not
 * one: it lies in its charger every night, and that is a [CalmBlock] or the calm state of
 * the [Stage]. The block does not blink, pulse or shake.
 *
 * The caller places it 8 dp from the screen's edges, where the stage would stand.
 *
 * @param heading two or three words, without the exclamation mark ("Lara ist stumm")
 * @param lead what is wrong, in one sentence
 * @param body what to do about it
 * @param kicker the line of capitals above the heading: what it means for the owner right now
 * @param topStart the two ends of the upper strip; the right one is the fact that matters
 * @param action the one filled button: the remedy
 * @param secondAction an outlined button under it
 * @param hint a last line of capitals under the buttons ("Schließt sich von selbst")
 * @param warning what a screen reader says for the warning sign
 */
@Composable
fun AlertBlock(
    heading: String,
    lead: String,
    modifier: Modifier = Modifier,
    body: String? = null,
    kicker: String? = null,
    topStart: String? = null,
    topEnd: String? = null,
    bottomStart: String? = null,
    bottomEnd: String? = null,
    action: String? = null,
    onAction: () -> Unit = {},
    secondAction: String? = null,
    onSecondAction: () -> Unit = {},
    hint: String? = null,
    warning: String = "Warnung",
) {
    val colors = LaraTheme.tokens.alert
    Column(
        modifier
            .fillMaxWidth()
            .background(colors.ground)
            .drawWithCache {
                // a wide, flat glow behind ring and heading: 62 % of the width, 44 % of the height, at 40 % from the top
                val radius = size.height * 0.44f
                val centre = Offset(size.width / 2, size.height * 0.40f)
                val brush = Brush.radialGradient(
                    0f to colors.glow.copy(alpha = 0.95f),
                    0.45f to colors.glow.copy(alpha = 0.35f),
                    0.78f to colors.glow.copy(alpha = 0f),
                    center = centre,
                    radius = radius,
                )
                val wide = if (radius > 0f) size.width * 0.62f / radius else 1f
                onDrawBehind {
                    if (colors.glow.alpha > 0f) {
                        scale(scaleX = wide, scaleY = 1f, pivot = centre) { drawCircle(brush, radius = radius, center = centre) }
                    }
                }
            }
            .border(1.dp, colors.frame),
    ) {
        if (topStart != null || topEnd != null) {
            AlertStrip(topStart, topEnd, colors)
            Box(Modifier.fillMaxWidth().height(1.dp).background(colors.rule))
        }
        Column(
            Modifier.fillMaxWidth().padding(start = 15.dp, top = 14.dp, end = 15.dp, bottom = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            WarningRing(colors, warning)
            if (kicker != null) {
                Spacer(Modifier.height(8.dp))
                Caps(kicker, LaraType.subEyebrow, colors.kicker, textAlign = TextAlign.Center)
            }
            Spacer(Modifier.height(8.dp))
            Text(
                buildAnnotatedString {
                    append(heading.uppercase(Locale.GERMAN))
                    withStyle(SpanStyle(color = colors.bang)) { append("!") }
                },
                modifier = Modifier.semantics {
                    heading()
                    text = AnnotatedString(heading)
                    // a block that appears is said without being asked for
                    liveRegion = LiveRegionMode.Polite
                },
                color = colors.text,
                style = LaraType.alertHeading.copy(lineBreak = LineBreak.Heading),
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(14.dp))
            Box(Modifier.size(width = 84.dp, height = 3.dp).background(colors.bar))
            Spacer(Modifier.height(14.dp))
            // centred copy in lines of about equal length: no last line with one word on it
            Text(lead, color = colors.lead, style = LaraType.alertLead.copy(lineBreak = LineBreak.Heading), textAlign = TextAlign.Center)
            if (body != null) {
                Spacer(Modifier.height(6.dp))
                Text(
                    body,
                    color = colors.secondary,
                    style = MaterialTheme.typography.bodyMedium.copy(lineBreak = LineBreak.Heading),
                    textAlign = TextAlign.Center,
                )
            }
            if (action != null) {
                Spacer(Modifier.height(18.dp))
                FacedButton(
                    action,
                    onAction,
                    Modifier.fillMaxWidth(),
                    ButtonFace(fill = colors.accent, border = null, label = colors.onAccent),
                )
            }
            if (secondAction != null) {
                Spacer(Modifier.height(if (action != null) 12.dp else 18.dp))
                FacedButton(
                    secondAction,
                    onSecondAction,
                    Modifier.fillMaxWidth(),
                    ButtonFace(fill = colors.panel, border = colors.panelBorder, label = colors.panelLabel),
                )
            }
            if (hint != null) {
                Spacer(Modifier.height(12.dp))
                Caps(hint, LaraType.note, colors.hint, textAlign = TextAlign.Center)
            }
        }
        if (bottomStart != null || bottomEnd != null) {
            Box(Modifier.fillMaxWidth().height(1.dp).background(colors.rule))
            AlertStrip(bottomStart, bottomEnd, colors)
        }
    }
}

/** One of the two strips of the red block: capitals at both ends, the right one brighter. */
@Composable
private fun AlertStrip(start: String?, end: String?, colors: AlertColors) {
    Ends(
        Modifier.fillMaxWidth().heightIn(min = 40.dp).padding(horizontal = 12.dp, vertical = 6.dp),
        start = { if (start != null) Caps(start, LaraType.label, colors.label) },
        end = { if (end != null) Caps(end, LaraType.label, colors.labelStrong) },
    )
}

/** The warning sign in its ring, with two flat halos around it. No blur, and nothing moves. */
@Composable
private fun WarningRing(colors: AlertColors, description: String) {
    Box(
        Modifier
            .size(104.dp)
            .drawBehind {
                val unit = size.minDimension / 104f
                drawCircle(colors.haloOuter, radius = 52 * unit)
                drawCircle(colors.haloInner, radius = 40 * unit)
                drawCircle(colors.ringFill, radius = 29 * unit)
                drawCircle(colors.ringLine, radius = 29 * unit, style = Stroke(1.dp.toPx()))
            },
        contentAlignment = Alignment.Center,
    ) {
        // the triangle's centre of weight lies below the middle of its box: lifted by 2 dp it sits in the ring
        Mark(Marks.Warning, contentDescription = description, modifier = Modifier.offset(y = (-2).dp), tint = colors.icon, size = 34.dp)
    }
}

/**
 * The calm block: something is not as usual, and that is all right. Made for the hearing aid
 * that is chosen but not connected, on the screens that have no stage: an amber outline, an
 * amber square with a line of capitals, what is the case, and why it need not worry. No ring,
 * no capitals in the heading, no exclamation mark.
 *
 * @param title what is the case ("Hörgerät nicht verbunden")
 * @param text what follows from it and why it may be fine ("Ansagen fallen aus, bis es wieder
 * da ist. Liegt es im Ladegerät, ist das in Ordnung.")
 * @param kicker the line of capitals beside the square
 * @param action an outlined button, if there is something sensible to do
 */
@Composable
fun CalmBlock(
    title: String,
    text: String,
    modifier: Modifier = Modifier,
    kicker: String? = null,
    action: String? = null,
    onAction: () -> Unit = {},
) {
    val tokens = LaraTheme.tokens
    Column(
        modifier
            .fillMaxWidth()
            .background(tokens.amberFill)
            .border(1.dp, tokens.amberBorder)
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        if (kicker != null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SquareMark(tokens.amber)
                Spacer(Modifier.width(8.dp))
                Caps(kicker, LaraType.label, tokens.amber)
            }
            Spacer(Modifier.height(8.dp))
        }
        Text(
            title,
            modifier = Modifier.semantics { heading() },
            color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.titleMedium,
        )
        Spacer(Modifier.height(2.dp))
        Text(text, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
        if (action != null) {
            Spacer(Modifier.height(14.dp))
            LaraButton(action, onAction, Modifier.fillMaxWidth())
        }
    }
}
