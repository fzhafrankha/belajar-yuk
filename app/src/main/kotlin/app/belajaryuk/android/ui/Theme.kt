package app.belajaryuk.android.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Palette (soft): docs/figma-prompt.md. Amber (timers) and green (finished session) stay out of the schemes:
// Material uses secondary and tertiary as button and chip fills.
private val LightIndigo = Color(0xFF5559B5)
private val LightBackground = Color(0xFFF8F6F2)
private val LightCard = Color(0xFFFFFEFB)
private val LightSoftIndigo = Color(0xFFECEDF7)
private val LightLine = Color(0xFFE4E0D8)
private val LightMuted = Color(0xFF666879)
private val LightText = Color(0xFF2A2C3D)
private val LightRed = Color(0xFFC0605A)

private val DarkIndigo = Color(0xFFAAAEEC)
private val DarkBackground = Color(0xFF181A24)
private val DarkCard = Color(0xFF20222E)
private val DarkSoftIndigo = Color(0xFF2D3049)
private val DarkLine = Color(0xFF3A3D52)
private val DarkMuted = Color(0xFFABADBF)
private val DarkText = Color(0xFFECEBF2)
private val DarkRed = Color(0xFFE49A93)

/** Timer colour on the always-dark lock screen; never a button. */
val DarkAmber = Color(0xFFE9BF8C)

/** Amber for lines and markers on light backgrounds (palette: amber text on light); dark mode uses [DarkAmber]. */
val AmberOnLight = Color(0xFF86592A)

/** For a finished session only; text, never a button. */
val doneGreen: Color
    @Composable get() =
        if (MaterialTheme.colorScheme.background == DarkColors.background) Color(0xFF8CCBAA) else Color(0xFF3E8C6C)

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
    MaterialTheme(
        colorScheme = if (dark) DarkColors else LightColors,
        typography = BelajarTypography,
        content = content,
    )
