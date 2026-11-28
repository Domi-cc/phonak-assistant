package io.github.domicc.lara.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

/**
 * Almost nothing is rounded. The dashboard's lines meet at right angles; only its buttons
 * (4 dp) and its monogram box (2 dp) soften the corner.
 */
internal val LaraShapes = Shapes(
    // the monogram box, a check box, a text field
    extraSmall = RoundedCornerShape(2.dp),
    // chips, segments, switches
    small = RoundedCornerShape(0.dp),
    // buttons. Material's own buttons are pills unless told otherwise: pass `shape = shapes.medium`.
    medium = RoundedCornerShape(4.dp),
    large = RoundedCornerShape(0.dp),
    // dialogs and sheets
    extraLarge = RoundedCornerShape(0.dp),
)

/**
 * The app's look: the visual language of the dashboard the owner has for Lara.
 *
 * Material 3 gets the colours in its roles, the type scale and the shapes; what Material has
 * no role for is in [LaraTheme.tokens] and [LaraType]. The composables of
 * `io.github.domicc.lara.ui.kit` expect to be called inside this theme.
 *
 * @param dark dark leads; the light scheme is the same construction on paper
 */
@Composable
fun LaraTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val colors = if (dark) LaraDarkColors else LaraLightColors
    CompositionLocalProvider(LocalLaraTokens provides if (dark) LaraTokensDark else LaraTokensLight) {
        MaterialTheme(colorScheme = colors, typography = LaraTypography, shapes = LaraShapes) {
            CompositionLocalProvider(
                // Material sets the content colour only inside its own surfaces; the kit draws on the bare ground
                LocalContentColor provides colors.onSurface,
                // Every text of the app is German, whatever language the phone is set to, so the
                // screens are laid out from left to right on every phone.
                LocalLayoutDirection provides LayoutDirection.Ltr,
                content = content,
            )
        }
    }
}

/** Access to what [LaraTheme] provides beyond Material's roles. */
object LaraTheme {
    val tokens: LaraTokens
        @Composable
        @ReadOnlyComposable
        get() = LocalLaraTokens.current
}

/** The grid every screen stands on. */
object LaraGrid {
    /** From the screen's edge to the line the corner brackets and the rules stand on. */
    val margin = 16.dp

    /** From that line to the text. */
    val inset = 8.dp

    /** The smallest thing a finger is asked to hit. */
    val touch = 48.dp
}
