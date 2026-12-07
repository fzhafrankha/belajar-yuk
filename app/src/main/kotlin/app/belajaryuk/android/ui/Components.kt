package app.belajaryuk.android.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp

// Shared pieces of the soft redesign (spec: docs/superpowers/specs/2026-12-soft-redesign.md). Screens use these and do not copy them.

/** Hairline under a row or field: the outline colour at 1 dp. */
fun Modifier.bottomHairline(color: Color? = null): Modifier = composed {
    val line = color ?: MaterialTheme.colorScheme.outline
    drawBehind {
        val w = 1.dp.toPx()
        drawLine(line, Offset(0f, size.height - w / 2), Offset(size.width, size.height - w / 2), w)
    }
}

/** One list row: at least 56 dp tall, no card, a hairline under it. Clickable rows pass [onClick] through [Modifier.clickable] before this. */
@Composable
fun HairlineRow(
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    Row(
        modifier.fillMaxWidth().heightIn(min = 56.dp).bottomHairline().padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

/** A field with a label above the value and a 1 dp line under it (2 dp primary when focused), in place of a boxed field. */
@Composable
fun UnderlinedFieldFrame(
    label: String,
    focused: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val line = if (focused) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
    Column(
        modifier.fillMaxWidth().heightIn(min = 56.dp).bottomHairline(line).padding(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        content()
    }
}

/**
 * Ruler axis for 0..100: a hairline with a tick every 10 (tall at 0, 50, 100), a taller target tick,
 * an optional forecast band [low]..[high] and an optional actual dot. [band] is primary when on track and amber when it may fall short.
 * The caller supplies the spoken description; the canvas itself says nothing.
 */
@Composable
fun RuleAxis(
    modifier: Modifier = Modifier,
    target: Float? = null,
    low: Float? = null,
    high: Float? = null,
    actual: Float? = null,
    band: Color = MaterialTheme.colorScheme.primary,
) {
    val line = MaterialTheme.colorScheme.outline
    val tick = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
    val targetColor = MaterialTheme.colorScheme.onSurface
    val dot = MaterialTheme.colorScheme.onSurface
    Canvas(modifier.fillMaxWidth().height(24.dp)) {
        val pad = 1.dp.toPx()
        val width = size.width - 2 * pad
        fun x(percent: Float) = pad + width * percent.coerceIn(0f, 100f) / 100f
        val mid = 8.dp.toPx()
        drawLine(line, Offset(pad, mid), Offset(size.width - pad, mid), 2.dp.toPx())
        for (i in 0..10) {
            val major = i % 5 == 0
            drawLine(tick, Offset(x(i * 10f), mid + 4.dp.toPx()), Offset(x(i * 10f), mid + (if (major) 10 else 7).dp.toPx()), 1.dp.toPx())
        }
        if (low != null && high != null) {
            drawRoundRect(band, Offset(x(low), mid - 3.dp.toPx()), Size((x(high) - x(low)).coerceAtLeast(3.dp.toPx()), 6.dp.toPx()), CornerRadius(1.dp.toPx()))
        }
        target?.let { drawLine(targetColor, Offset(x(it), mid - 7.dp.toPx()), Offset(x(it), mid + 7.dp.toPx()), 2.dp.toPx()) }
        actual?.let { drawCircle(dot, 4.dp.toPx(), Offset(x(it), mid)) }
    }
}

/**
 * Content that scrolls above one pinned bottom bar for the screen's single primary button, so the button stays reachable at 150% font.
 * Insets are already applied once in MainActivity.
 */
@Composable
fun ScreenWithBottomBar(
    bottomBar: @Composable ColumnScope.() -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(start = 24.dp, end = 24.dp, top = 24.dp, bottom = 16.dp),
    verticalArrangement: Arrangement.Vertical = Arrangement.spacedBy(16.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier.fillMaxSize()) {
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(contentPadding),
            verticalArrangement = verticalArrangement,
            content = content,
        )
        Column(
            Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.background).topHairline().padding(horizontal = 24.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            content = bottomBar,
        )
    }
}

private fun Modifier.topHairline(): Modifier = composed {
    val line = MaterialTheme.colorScheme.outline
    drawBehind { drawLine(line, Offset(0f, 0f), Offset(size.width, 0f), 1.dp.toPx()) }
}

/** The timer must not grow past 1.5x the system font scale, or it stops fitting a 360 dp screen. */
@Composable
fun CappedFontScale(max: Float = 1.5f, content: @Composable () -> Unit) {
    val density = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(density.density, minOf(density.fontScale, max)), content = content)
}

/** The primary button label is the only place that uses weight 600. */
val PrimaryLabel: androidx.compose.ui.text.TextStyle
    @Composable get() = MaterialTheme.typography.labelLarge.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
