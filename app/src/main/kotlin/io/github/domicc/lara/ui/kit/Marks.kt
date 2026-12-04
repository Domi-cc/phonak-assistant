package io.github.domicc.lara.ui.kit

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * The few signs the app draws itself. The monospace face has no arrow, check mark, cross,
 * warning sign or triangle (Android would borrow them from another face, in another weight),
 * and an icon library is not worth four signs. All are thin lines on a 24 dp square, in the
 * weight of the dashboard's own lines.
 */
object Marks {
    /** "This row opens something." */
    val ChevronRight: ImageVector = lineMark("ChevronRight", 1.5f) {
        moveTo(9f, 6f)
        lineTo(15f, 12f)
        lineTo(9f, 18f)
    }

    /** "Back to where this page was opened from." */
    val ChevronLeft: ImageVector = lineMark("ChevronLeft", 1.5f) {
        moveTo(15f, 6f)
        lineTo(9f, 12f)
        lineTo(15f, 18f)
    }

    /** The tick in a check box. */
    val Check: ImageVector = lineMark("Check", 2.5f) {
        moveTo(5f, 12.5f)
        lineTo(10f, 17.5f)
        lineTo(19f, 7f)
    }

    /** A triangle with an exclamation mark made of two strokes: something is wrong. */
    val Warning: ImageVector = lineMark(
        "Warning",
        2f,
        StrokeJoin.Round,
        {
            moveTo(12f, 4f)
            lineTo(21f, 20f)
            lineTo(3f, 20f)
            close()
        },
        {
            moveTo(12f, 9.5f)
            lineTo(12f, 14.5f)
        },
        {
            moveTo(12f, 16.5f)
            lineTo(12f, 18f)
        },
    )
}

private fun lineMark(
    name: String,
    width: Float,
    join: StrokeJoin = StrokeJoin.Miter,
    vararg strokes: PathBuilder.() -> Unit,
): ImageVector {
    val builder = ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    )
    for (stroke in strokes) {
        builder.path(
            stroke = SolidColor(Color.Black),
            strokeLineWidth = width,
            strokeLineCap = StrokeCap.Butt,
            strokeLineJoin = join,
            pathBuilder = stroke,
        )
    }
    return builder.build()
}

private fun lineMark(name: String, width: Float, stroke: PathBuilder.() -> Unit): ImageVector =
    lineMark(name, width, StrokeJoin.Miter, stroke)

/**
 * One of the [Marks], in the colour of the text around it unless told otherwise.
 *
 * @param contentDescription what a screen reader says for it; null when the text next to it
 * already says everything
 */
@Composable
fun Mark(
    mark: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = LocalContentColor.current,
    size: Dp = 24.dp,
) {
    Icon(imageVector = mark, contentDescription = contentDescription, modifier = modifier.size(size), tint = tint)
}

/**
 * The dashboard's status dot: a filled circle in the colour of its [tone], hollow for
 * [Tone.Off], so that "not in use" differs from the others by shape and not only by colour.
 *
 * @param contentDescription only where no word stands next to the dot
 */
@Composable
fun StatusDot(tone: Tone, modifier: Modifier = Modifier, contentDescription: String? = null, size: Dp = 8.dp) {
    val color = tone.color()
    val described = if (contentDescription == null) {
        Modifier
    } else {
        Modifier.semantics {
            this.contentDescription = contentDescription
            role = Role.Image
        }
    }
    Canvas(modifier.size(size).then(described)) {
        if (tone == Tone.Off) {
            val line = 1.dp.toPx()
            drawCircle(color, radius = (this.size.minDimension - line) / 2, style = Stroke(line))
        } else {
            drawCircle(color)
        }
    }
}

/**
 * The small square that opens a line which reports something: the label at the foot of the
 * stage, an answer line, the mark on a menu item.
 */
@Composable
fun SquareMark(color: Color, modifier: Modifier = Modifier, size: Dp = 6.dp) {
    Box(modifier.size(size).background(color))
}
