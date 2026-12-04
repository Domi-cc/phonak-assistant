package io.github.domicc.lara.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// The app speaks the visual language of the owner's dashboard for Lara: a near-black, slightly
// green ground, one mint accent, thin lines, no cards. The dark values are measured from
// screenshots of that dashboard. The dashboard has no light mode; the light values are derived
// by swapping the two ends (its text colour becomes the paper, its ground the ink) and
// replacing mint, which is unreadable on paper, by a deep teal of the same hue.
//
// Never Material You: the colours do not follow the wallpaper.

/** The dashboard's colours in Material 3's roles. Dark leads. */
internal val LaraDarkColors = darkColorScheme(
    primary = Color(0xFF8EDDD2),
    onPrimary = Color(0xFF070D0F),
    primaryContainer = Color(0xFF0B1818),
    onPrimaryContainer = Color(0xFF8EDDD2),
    inversePrimary = Color(0xFF0B6559),
    secondary = Color(0xFFA1B5B8),
    onSecondary = Color(0xFF070D0F),
    secondaryContainer = Color(0xFF263337),
    onSecondaryContainer = Color(0xFFEDECE5),
    tertiary = Color(0xFFE3BA73),
    onTertiary = Color(0xFF070D0F),
    tertiaryContainer = Color(0xFF21221B),
    onTertiaryContainer = Color(0xFFE3BA73),
    error = Color(0xFFE96658),
    onError = Color(0xFF1B0F12),
    errorContainer = Color(0xFF281613),
    onErrorContainer = Color(0xFFF2AA8D),
    background = Color(0xFF070D0F),
    onBackground = Color(0xFFEDECE5),
    surface = Color(0xFF070D0F),
    onSurface = Color(0xFFEDECE5),
    surfaceVariant = Color(0xFF263337),
    onSurfaceVariant = Color(0xFFA1B5B8),
    outline = Color(0xFF428078),
    outlineVariant = Color(0xFF355355),
    inverseSurface = Color(0xFFEDECE5),
    inverseOnSurface = Color(0xFF070D0F),
    // the tint is the surface itself: nothing gets lighter because it is "raised"
    surfaceTint = Color(0xFF070D0F),
    scrim = Color(0xFF000000),
    surfaceDim = Color(0xFF070D0F),
    surfaceBright = Color(0xFF1A3133),
    surfaceContainerLowest = Color(0xFF070D0F),
    surfaceContainerLow = Color(0xFF0A1316),
    surfaceContainer = Color(0xFF0B1818),
    surfaceContainerHigh = Color(0xFF15292B),
    surfaceContainerHighest = Color(0xFF263337),
    // The "fixed" roles are the same in both schemes. No part of Material reads them today;
    // they are set so that nothing can ever come out in Material's own purple.
    primaryFixed = Color(0xFF8EDDD2),
    primaryFixedDim = Color(0xFF76C9BF),
    onPrimaryFixed = Color(0xFF070D0F),
    onPrimaryFixedVariant = Color(0xFF0B6559),
    secondaryFixed = Color(0xFFCDD2CA),
    secondaryFixedDim = Color(0xFFA1B5B8),
    onSecondaryFixed = Color(0xFF070D0F),
    onSecondaryFixedVariant = Color(0xFF3F5357),
    tertiaryFixed = Color(0xFFEFE0BF),
    tertiaryFixedDim = Color(0xFFE3BA73),
    onTertiaryFixed = Color(0xFF3A2700),
    onTertiaryFixedVariant = Color(0xFF7A5200),
)

/** The same construction on paper. */
internal val LaraLightColors = lightColorScheme(
    primary = Color(0xFF0B6559),
    onPrimary = Color(0xFFEDECE5),
    primaryContainer = Color(0xFF8EDDD2),
    onPrimaryContainer = Color(0xFF070D0F),
    inversePrimary = Color(0xFF8EDDD2),
    secondary = Color(0xFF3F5357),
    onSecondary = Color(0xFFEDECE5),
    secondaryContainer = Color(0xFFCDD2CA),
    onSecondaryContainer = Color(0xFF070D0F),
    tertiary = Color(0xFF7A5200),
    onTertiary = Color(0xFFEDECE5),
    tertiaryContainer = Color(0xFFEFE0BF),
    onTertiaryContainer = Color(0xFF3A2700),
    error = Color(0xFFA93226),
    onError = Color(0xFFF6E7E2),
    errorContainer = Color(0xFFF3D9CE),
    onErrorContainer = Color(0xFF7E2A1E),
    background = Color(0xFFEDECE5),
    onBackground = Color(0xFF070D0F),
    surface = Color(0xFFEDECE5),
    onSurface = Color(0xFF070D0F),
    surfaceVariant = Color(0xFFCDD2CA),
    onSurfaceVariant = Color(0xFF3F5357),
    outline = Color(0xFF4F7F7A),
    outlineVariant = Color(0xFF93A7A2),
    inverseSurface = Color(0xFF070D0F),
    inverseOnSurface = Color(0xFFEDECE5),
    surfaceTint = Color(0xFFEDECE5),
    scrim = Color(0xFF000000),
    surfaceDim = Color(0xFFD9D9D0),
    surfaceBright = Color(0xFFF6F5EF),
    surfaceContainerLowest = Color(0xFFF6F5EF),
    surfaceContainerLow = Color(0xFFE8E7DF),
    surfaceContainer = Color(0xFFE3E2DA),
    surfaceContainerHigh = Color(0xFFD9D9D0),
    surfaceContainerHighest = Color(0xFFCDD2CA),
    // The "fixed" roles are the same in both schemes. No part of Material reads them today;
    // they are set so that nothing can ever come out in Material's own purple.
    primaryFixed = Color(0xFF8EDDD2),
    primaryFixedDim = Color(0xFF76C9BF),
    onPrimaryFixed = Color(0xFF070D0F),
    onPrimaryFixedVariant = Color(0xFF0B6559),
    secondaryFixed = Color(0xFFCDD2CA),
    secondaryFixedDim = Color(0xFFA1B5B8),
    onSecondaryFixed = Color(0xFF070D0F),
    onSecondaryFixedVariant = Color(0xFF3F5357),
    tertiaryFixed = Color(0xFFEFE0BF),
    tertiaryFixedDim = Color(0xFFE3BA73),
    onTertiaryFixed = Color(0xFF3A2700),
    onTertiaryFixedVariant = Color(0xFF7A5200),
)

/**
 * The colours of the dashboard that Material 3 has no role for. Read them through
 * [LaraTheme.tokens].
 *
 * Where a Material role holds the same value it is named, so that nobody defines it twice:
 * the accent is `primary`, body text in the second rank is `onSurfaceVariant`, the outline of
 * a control is `outline`, red is `error`.
 */
@Immutable
data class LaraTokens(
    /** The numbered line above a heading ("02 / INS HÖRGERÄT"): a little more saturated than the accent. */
    val eyebrow: Color,
    /** The four corner brackets of a section. */
    val bracket: Color,
    /** The standard 1 dp line between groups (the same value as `outlineVariant`). Decoration: spacing separates, not the line. */
    val hairline: Color,
    /** The line under the top bar. */
    val hairlineStrong: Color,
    /** The line that closes the stage. */
    val hairlineBright: Color,
    /** Quiet hairline: the track of a bar or a ring that is only read, never dragged. */
    val hairlineQuiet: Color,
    /** The part of a slider's track that is still to go. Visible on purpose (above 3:1): it shows how far one can drag. */
    val sliderTrack: Color,
    /**
     * A control that cannot be used right now: its label, its thumb, the filled part of its
     * track. About 3:1 against the ground, so that it reads as quieter than every control
     * that can be used.
     */
    val disabled: Color,
    /** The dashed circle inside a ring. */
    val dash: Color,
    /** Tracked capitals that name a group ("ZUSTAND"). */
    val textLabel: Color,
    /** The fill of a chip, an outlined button, a switch. */
    val fill: Color,
    val monogramBorder: Color,
    val monogramFill: Color,
    /** Attention without alarm (the same value as `tertiary`): skipped, waiting, not connected. */
    val amber: Color,
    val amberBorder: Color,
    val amberFill: Color,
    /** The faint lift of the ground at the top of the screen. */
    val groundLift: Color,
    val stage: StageColors,
    val alert: AlertColors,
)

/** What the stage on the start screen is drawn with. All of it is atmosphere except [label]. */
@Immutable
data class StageColors(
    /** Centre of the tall glow behind the sentence; transparent on paper. */
    val glow: Color,
    val arc: Color,
    val dash: Color,
    val gridFar: Color,
    val gridNear: Color,
    val horizonEdge: Color,
    val horizonCentre: Color,
    /** The haze above the horizon; transparent on paper. */
    val haze: Color,
    val plateRim: Color,
    /** The stacked strokes that stand in for a blur around the plate; transparent on paper. */
    val plateGlow: Color,
    val plateFill: Color,
    val plateInner: Color,
    /** The rim of a plate that is not lit: the hearing aid is not connected. */
    val plateResting: Color,
    /** The fill of that plate. Opaque: no line shows through a plate that is not lit. */
    val plateRestingFill: Color,
    /** The first line of a corner label. */
    val label: Color,
)

/**
 * The red variant: the same construction with every colour swapped for a red or salmon
 * counterpart. For faults that stop the app doing its job, and for nothing else.
 */
@Immutable
data class AlertColors(
    val ground: Color,
    /** Centre of the red glow behind the heading; transparent on paper. */
    val glow: Color,
    val frame: Color,
    val rule: Color,
    val text: Color,
    val lead: Color,
    val secondary: Color,
    /** The capitals in the two strips. */
    val label: Color,
    /** The right-hand capitals in a strip: the fact that matters. */
    val labelStrong: Color,
    val kicker: Color,
    /** The fill of the one filled button. */
    val accent: Color,
    val onAccent: Color,
    val panel: Color,
    val panelBorder: Color,
    val panelLabel: Color,
    /** The exclamation mark after the heading. */
    val bang: Color,
    /** The short bar under the heading. */
    val bar: Color,
    val icon: Color,
    val ringLine: Color,
    val ringFill: Color,
    val haloInner: Color,
    val haloOuter: Color,
    /** The weakest line of the block, in capitals under the buttons. */
    val hint: Color,
)

internal val LaraTokensDark = LaraTokens(
    eyebrow = Color(0xFF82E3D4),
    bracket = Color(0xFF669F98),
    hairline = Color(0xFF355355),
    hairlineStrong = Color(0xFF426263),
    hairlineBright = Color(0xFF53817F),
    hairlineQuiet = Color(0xFF263337),
    sliderTrack = Color(0xFF53817F),
    disabled = Color(0xFF5C6F71),
    dash = Color(0xFF355355),
    textLabel = Color(0xFFADC6C8),
    fill = Color(0xFF0B1818),
    monogramBorder = Color(0xFF76C9BF),
    monogramFill = Color(0xFF0B1214),
    amber = Color(0xFFE3BA73),
    amberBorder = Color(0xFF806C46),
    amberFill = Color(0xFF141715),
    groundLift = Color(0xFF0A1618),
    stage = StageColors(
        glow = Color(0xFF1A3133),
        arc = Color(0xFF3A6D6B),
        dash = Color(0xFF355355),
        gridFar = Color(0xFF122124),
        gridNear = Color(0xFF1E3938),
        horizonEdge = Color(0xFF2D3D3D),
        horizonCentre = Color(0xFF7CA39D),
        haze = Color(0x1A7CA39D),
        plateRim = Color(0xFFA0FEF0),
        plateGlow = Color(0xFF39706C),
        plateFill = Color(0xB8142829),
        plateInner = Color(0xFF38706B),
        plateResting = Color(0xFF426263),
        plateRestingFill = Color(0xFF0D1A1C),
        label = Color(0xFF76C9BF),
    ),
    alert = AlertColors(
        ground = Color(0xFF1B0F12),
        glow = Color(0xFF511F1F),
        frame = Color(0xFFE96658),
        rule = Color(0xFF431F21),
        text = Color(0xFFF6E7E2),
        lead = Color(0xFFF0C0B3),
        secondary = Color(0xFFB58E88),
        label = Color(0xFFCA8A81),
        labelStrong = Color(0xFFFFB2A3),
        kicker = Color(0xFFDB8B7E),
        accent = Color(0xFFF2AA8D),
        onAccent = Color(0xFF29130E),
        panel = Color(0xFF281613),
        panelBorder = Color(0xFF79463C),
        panelLabel = Color(0xFFF6C1AE),
        bang = Color(0xFFFF765E),
        bar = Color(0xFFF16E56),
        icon = Color(0xFFFF9B81),
        ringLine = Color(0xFFBE7967),
        ringFill = Color(0xFF38181A),
        haloInner = Color(0xFF5E2320),
        haloOuter = Color(0xFF35181A),
        hint = Color(0xFFA97D77),
    ),
)

internal val LaraTokensLight = LaraTokens(
    eyebrow = Color(0xFF0B6559),
    bracket = Color(0xFF3F7A72),
    hairline = Color(0xFF93A7A2),
    hairlineStrong = Color(0xFF879D98),
    hairlineBright = Color(0xFF4F7F7A),
    hairlineQuiet = Color(0xFFCDD2CA),
    sliderTrack = Color(0xFF4F7F7A),
    disabled = Color(0xFF7C8E8A),
    dash = Color(0xFF93A7A2),
    textLabel = Color(0xFF3F5357),
    fill = Color(0xFFE3E2DA),
    monogramBorder = Color(0xFF0B6559),
    monogramFill = Color(0xFFF6F5EF),
    amber = Color(0xFF7A5200),
    amberBorder = Color(0xFF7A5200),
    amberFill = Color(0xFFE6E1D4),
    groundLift = Color(0xFFF6F5EF),
    stage = StageColors(
        glow = Color.Transparent,
        arc = Color(0xFF3F7A72),
        dash = Color(0xFF93A7A2),
        gridFar = Color(0xFFDADBD2),
        gridNear = Color(0xFFC3CAC2),
        horizonEdge = Color(0xFFB4BFB9),
        horizonCentre = Color(0xFF4F7F7A),
        haze = Color.Transparent,
        plateRim = Color(0xFF0B6559),
        plateGlow = Color.Transparent,
        plateFill = Color(0xFFF6F5EF),
        plateInner = Color(0xFF4F7F7A),
        plateResting = Color(0xFF879D98),
        plateRestingFill = Color(0xFFE8E7DF),
        label = Color(0xFF19665C),
    ),
    alert = AlertColors(
        ground = Color(0xFFF6E7E2),
        glow = Color.Transparent,
        frame = Color(0xFFA93226),
        rule = Color(0xFFE0B9AD),
        text = Color(0xFF1B0F12),
        lead = Color(0xFF3D1A14),
        secondary = Color(0xFF6B3F37),
        label = Color(0xFF7E3A2E),
        labelStrong = Color(0xFFA93226),
        kicker = Color(0xFFA93226),
        accent = Color(0xFFA93226),
        onAccent = Color(0xFFF6E7E2),
        panel = Color(0xFFF3D9CE),
        panelBorder = Color(0xFFA9614F),
        panelLabel = Color(0xFF7E2A1E),
        bang = Color(0xFFA93226),
        bar = Color(0xFFA93226),
        icon = Color(0xFFA93226),
        ringLine = Color(0xFFA9614F),
        ringFill = Color(0xFFF6E7E2),
        haloInner = Color(0xFFEBC6BA),
        haloOuter = Color(0xFFF1D8CF),
        hint = Color(0xFF6B3F37),
    ),
)

/** Dark by default, so that a composable shown without [LaraTheme] around it is at least in the leading scheme. */
internal val LocalLaraTokens = staticCompositionLocalOf { LaraTokensDark }
