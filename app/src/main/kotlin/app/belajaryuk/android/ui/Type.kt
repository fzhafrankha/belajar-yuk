package app.belajaryuk.android.ui

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import app.belajaryuk.android.R

// Instrument Sans (SIL OFL 1.1, licenses/InstrumentSans-OFL.txt) is one variable file; minSdk 26 honours the weight axis.
private fun instrument(weight: Int) =
    Font(R.font.instrument_sans, FontWeight(weight), variationSettings = FontVariation.Settings(FontVariation.weight(weight)))

val InstrumentSans = FontFamily(instrument(400), instrument(500), instrument(600))

private fun style(size: Int, line: Int, weight: Int) =
    TextStyle(fontFamily = InstrumentSans, fontSize = size.sp, lineHeight = line.sp, fontWeight = FontWeight(weight), letterSpacing = 0.sp)

/** Scale 12/14/16/20/28, plus 40 and 72 for large headings and the timer. Weights 400 and 500; 600 is only the primary button label. */
val BelajarTypography = Typography(
    displayLarge = style(72, 76, 500).copy(letterSpacing = (-2).sp),
    displayMedium = style(40, 44, 500).copy(letterSpacing = (-0.8).sp),
    displaySmall = style(28, 32, 500),
    headlineLarge = style(28, 32, 500),
    headlineMedium = style(28, 32, 500),
    headlineSmall = style(20, 28, 500),
    titleLarge = style(20, 28, 500),
    titleMedium = style(16, 24, 500),
    titleSmall = style(14, 20, 500),
    bodyLarge = style(16, 24, 400),
    bodyMedium = style(14, 20, 400),
    bodySmall = style(12, 16, 400),
    labelLarge = style(14, 20, 500),
    labelMedium = style(12, 16, 500),
    labelSmall = style(12, 16, 500),
)
