package app.belajaryuk.android.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Palette: docs/figma-prompt.md. Amber (timers) and green (finished session) stay out of the schemes:
// Material uses secondary and tertiary as button and chip fills.
private val LightIndigo = Color(0xFF3B3E9E)
private val LightBackground = Color(0xFFF6F5F1)
private val LightCard = Color(0xFFFFFFFF)
private val LightSoftIndigo = Color(0xFFE6E7F8)
private val LightLine = Color(0xFFDAD7CD)
private val LightMuted = Color(0xFF5A5D73)
private val LightText = Color(0xFF1A1C2E)
private val LightRed = Color(0xFFC93C3C)

private val DarkIndigo = Color(0xFF9196FA)
private val DarkBackground = Color(0xFF0D0F1F)
private val DarkCard = Color(0xFF171A30)
private val DarkSoftIndigo = Color(0xFF23265A)
private val DarkLine = Color(0xFF2E3358)
private val DarkMuted = Color(0xFFA2A6C4)
private val DarkText = Color(0xFFEDEDF7)
private val DarkRed = Color(0xFFF2766F)

/** Timer colour on the always-dark lock screen; never a button. */
val DarkAmber = Color(0xFFF5B14C)

/** Amber for lines and markers on light backgrounds (palette: amber text on light); dark mode uses [DarkAmber]. */
val AmberOnLight = Color(0xFF8F5600)

/** For a finished session only; text, never a button. */
val doneGreen: Color
    @Composable get() =
        if (MaterialTheme.colorScheme.background == DarkColors.background) Color(0xFF4CC38A) else Color(0xFF1B7F57)

// Every surface role is set, or Material's default lavender shows through in cards, dialogs and menus.
val LightColors = lightColorScheme(
    primary = LightIndigo,
    onPrimary = Color.White,
    primaryContainer = LightSoftIndigo,
    onPrimaryContainer = LightText,
    secondary = LightIndigo,
    onSecondary = Color.White,
    secondaryContainer = LightSoftIndigo,
    onSecondaryContainer = LightText,
    tertiary = LightIndigo,
    onTertiary = Color.White,
    tertiaryContainer = LightSoftIndigo,
    onTertiaryContainer = LightText,
    background = LightBackground,
    onBackground = LightText,
    surface = LightCard,
    onSurface = LightText,
    surfaceVariant = LightCard,
    onSurfaceVariant = LightMuted,
    surfaceTint = LightIndigo,
    surfaceBright = LightCard,
    surfaceDim = LightBackground,
    surfaceContainerLowest = LightCard,
    surfaceContainerLow = LightCard,
    surfaceContainer = LightCard,
    surfaceContainerHigh = LightCard,
    surfaceContainerHighest = LightCard,
    outline = LightLine,
    outlineVariant = LightLine,
    error = LightRed,
    onError = Color.White,
)

val DarkColors = darkColorScheme(
    primary = DarkIndigo,
    onPrimary = DarkBackground,
    primaryContainer = DarkSoftIndigo,
    onPrimaryContainer = DarkText,
    secondary = DarkIndigo,
    onSecondary = DarkBackground,
    secondaryContainer = DarkSoftIndigo,
    onSecondaryContainer = DarkText,
    tertiary = DarkIndigo,
    onTertiary = DarkBackground,
    tertiaryContainer = DarkSoftIndigo,
    onTertiaryContainer = DarkText,
    background = DarkBackground,
    onBackground = DarkText,
    surface = DarkCard,
    onSurface = DarkText,
    surfaceVariant = DarkCard,
    onSurfaceVariant = DarkMuted,
    surfaceTint = DarkIndigo,
    surfaceBright = DarkCard,
    surfaceDim = DarkBackground,
    surfaceContainerLowest = DarkCard,
    surfaceContainerLow = DarkCard,
    surfaceContainer = DarkCard,
    surfaceContainerHigh = DarkCard,
    surfaceContainerHighest = DarkCard,
    outline = DarkLine,
    outlineVariant = DarkLine,
    error = DarkRed,
    onError = DarkBackground,
)

@Composable
fun BelajarTheme(dark: Boolean, content: @Composable () -> Unit) =
    MaterialTheme(colorScheme = if (dark) DarkColors else LightColors, content = content)
