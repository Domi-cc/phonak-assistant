package io.github.domicc.lara.ui.kit

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import io.github.domicc.lara.ui.theme.LaraTheme

/**
 * What a dot, a chip, a value or a line says about its subject, apart from its words.
 *
 * A tone is never the only carrier of a state: the word next to it says the same.
 */
enum class Tone {
    /** In order: mint. */
    Ok,

    /** Worth a look, nothing is broken: amber. Skipped, waiting, the hearing aid in its charger. */
    Attention,

    /** Broken, the app cannot do its job: red. */
    Fault,

    /** Not in use, neither good nor bad: grey, and a hollow dot. */
    Off,
}

@Composable
@ReadOnlyComposable
internal fun Tone.color(): Color = when (this) {
    Tone.Ok -> MaterialTheme.colorScheme.primary
    Tone.Attention -> LaraTheme.tokens.amber
    Tone.Fault -> MaterialTheme.colorScheme.error
    Tone.Off -> MaterialTheme.colorScheme.onSurfaceVariant
}

/** The colour of a value that stands next to a toned dot: plain text unless something is the matter. */
@Composable
@ReadOnlyComposable
internal fun Tone.valueColor(): Color = when (this) {
    Tone.Attention -> LaraTheme.tokens.amber
    Tone.Fault -> MaterialTheme.colorScheme.error
    Tone.Ok, Tone.Off -> MaterialTheme.colorScheme.onSurface
}
