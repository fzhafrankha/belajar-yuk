package app.belajaryuk.android.ui

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import app.belajaryuk.core.Block
import app.belajaryuk.core.CoreConfig
import app.belajaryuk.core.GraphFunction
import app.belajaryuk.core.GraphPoint
import app.belajaryuk.core.GraphView
import app.belajaryuk.core.graphFunction
import app.belajaryuk.core.graphLines
import app.belajaryuk.core.graphPick
import app.belajaryuk.core.graphTicks
import app.belajaryuk.core.graphView
import app.belajaryuk.core.sampleGraph
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.log10

private const val CACHE_SIZE = 16 // graphs kept sampled, so panning a note does not evaluate every formula again
private const val LABEL_SP = 10f
private const val CURVE_WIDTH_DP = 2f
private const val AXIS_WIDTH_DP = 1f
private const val GRID_ALPHA = 0.15f
private const val LABEL_ALPHA = 0.7f
private const val LABEL_GAP_DP = 2f
private const val MAX_TICK_DECIMALS = 6
private const val OFFSCREEN_HEIGHTS = 10f // a value further out than this many block heights is drawn at that distance
private const val POINT_RADIUS_DP = 5f
private const val POINT_LABEL_SP = 12f
private const val POINT_LABEL_GAP_DP = 6f // between the point and its label
private const val POINT_LABEL_PAD_DP = 4f
private const val VALUE_DIGITS = 3 // significant digits in the label of a point
private const val MAX_VALUE_DECIMALS = 6
private const val MAX_PLAIN_DIGITS = 12 // a value with more whole digits is written with a power of ten
private val CURVE_ALPHAS = floatArrayOf(1f, 0.7f, 0.45f) // the first function in the accent, the others in ink

internal class Tick(val value: Double, val label: String)

internal class GraphShape(
    val bad: Boolean,
    val view: GraphView,
    val functions: List<GraphFunction>, // in the order of curves
    val curves: List<DoubleArray>,
    val xTicks: List<Tick>,
    val yTicks: List<Tick>,
)

/** The sampled curves and scale of each graph by its formulas, range and decimal separator. */
internal class GraphCache {
    private data class Key(val text: String, val points: List<Float>, val locale: Locale)

    private val built = object : LinkedHashMap<Key, GraphShape>(CACHE_SIZE, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Key, GraphShape>?) = size > CACHE_SIZE
    }

    fun shape(text: String, points: List<Float>): GraphShape {
        val locale = Locale.getDefault()
        return built.getOrPut(Key(text, points, locale)) { build(text, points, locale) }
    }

    private fun build(text: String, points: List<Float>, locale: Locale): GraphShape {
        val lines = graphLines(text)
        val parsed = lines.map(::graphFunction)
        val functions = parsed.filterNotNull()
        val view = graphView(points, functions)
        val numbers = NumberFormat.getNumberInstance(locale).apply {
            isGroupingUsed = false
            maximumFractionDigits = MAX_TICK_DECIMALS
        }
        fun ticks(min: Double, max: Double) = graphTicks(min, max).map { Tick(it, numbers.format(it)) }
        return GraphShape(
            bad = parsed.any { it == null },
            view = view,
            functions = functions,
            curves = functions.map { sampleGraph(it, view.xMin, view.xMax, CoreConfig.NOTE_GRAPH_SAMPLES).toDoubleArray() },
            xTicks = ticks(view.xMin, view.xMax),
            yTicks = ticks(view.yMin, view.yMax),
        )
    }
}

/** A tapped point and the graph it was read from, so that it goes away when the formulas or the range change. */
internal class GraphProbe(val block: String, val text: String, val points: List<Float>, val point: GraphPoint) {
    private var label: Pair<Locale, String>? = null // kept, because a mark is drawn on every frame of a pan

    fun label(locale: Locale): String {
        val kept = label
        if (kept != null && kept.first == locale) return kept.second
        return graphPointLabel(point, locale).also { label = locale to it }
    }
}

/** The point of a line of [block] nearest to the canvas point [p]; null when no line passes within [touch]. */
internal fun GraphCache.probe(block: Block, p: Offset, touch: Float): GraphProbe? {
    if (!(block.w > 0f && block.h > 0f)) return null
    val shape = shape(block.text, block.points)
    val tapX = (p.x - block.x) / block.w.toDouble()
    val tapY = (p.y - block.y) / block.h.toDouble()
    val point = graphPick(shape.functions, shape.view, block.w.toDouble(), block.h.toDouble(), tapX, tapY, touch.toDouble()) ?: return null
    return GraphProbe(block.id, block.text, block.points, shape.rounded(point, block, touch))
}

/** The point at the x that the label of [point] shows, so that x and y agree; [point] itself when that one is out of view or farther than [reach]. */
private fun GraphShape.rounded(point: GraphPoint, block: Block, reach: Float): GraphPoint {
    val x = roundGraphValue(point.x).toDouble()
    val y = functions[point.curve].at(x)
    if (x !in view.xMin..view.xMax || y.isNaN() || y !in view.yMin..view.yMax) return point
    val moved = hypot((x - point.x) / (view.xMax - view.xMin) * block.w, (y - point.y) / (view.yMax - view.yMin) * block.h)
    return if (moved <= reach) GraphPoint(point.curve, x, y) else point
}

/** Whether [block] is still the graph the point was read from. */
internal fun GraphProbe.on(block: Block): Boolean = this.block == block.id && text == block.text && points == block.points

/** Whether that graph is still among [blocks]. */
internal fun GraphProbe.onAny(blocks: List<Block>): Boolean = blocks.any { !it.deleted && on(it) }

/** [value] to three significant digits, at most [MAX_VALUE_DECIMALS] decimals; whole digits are rounded away only above [MAX_PLAIN_DIGITS]. */
private fun roundGraphValue(value: Double): BigDecimal {
    val decimals = (VALUE_DIGITS - 1 - floor(log10(abs(value)))).coerceIn(0.0, MAX_VALUE_DECIMALS.toDouble()).toInt()
    // A BigDecimal has no negative zero, so nothing is written as "-0".
    val plain = BigDecimal(value).setScale(decimals, RoundingMode.HALF_EVEN)
    return if (plain.wholeDigits() > MAX_PLAIN_DIGITS) plain.round(MathContext(VALUE_DIGITS, RoundingMode.HALF_EVEN)) else plain
}

private fun BigDecimal.wholeDigits() = precision() - scale()

/** [value] as [roundGraphValue] rounds it; a long one as "1.23e+12". */
internal fun formatGraphValue(value: Double, locale: Locale): String {
    val rounded = roundGraphValue(value)
    val numbers = NumberFormat.getNumberInstance(locale).apply {
        isGroupingUsed = false
        maximumFractionDigits = MAX_VALUE_DECIMALS
    }
    if (rounded.wholeDigits() <= MAX_PLAIN_DIGITS) return numbers.format(rounded)
    val exponent = rounded.wholeDigits() - 1
    return "${numbers.format(rounded.movePointLeft(exponent))}e+${numbers.format(exponent)}"
}

/** "(x; y)": a semicolon, because the decimal mark may be a comma. */
internal fun graphPointLabel(point: GraphPoint, locale: Locale): String = "(${formatGraphValue(point.x, locale)}; ${formatGraphValue(point.y, locale)})"

/**
 * Where the label of a point [at] goes in [block]: above and to the right, or on the other side where the block ends.
 * A [chip] larger than the block is scaled down to fit, both sides by the same factor.
 */
internal fun graphLabelRect(at: Offset, chip: Size, block: Rect, away: Float): Rect {
    val size = chip * minOf(1f, block.width / chip.width, block.height / chip.height)
    val x = if (at.x + away + size.width <= block.right) at.x + away else at.x - away - size.width
    val y = if (at.y - away - size.height >= block.top) at.y - away - size.height else at.y + away
    val corner = Offset(
        x.coerceIn(block.left, maxOf(block.left, block.right - size.width)),
        y.coerceIn(block.top, maxOf(block.top, block.bottom - size.height)),
    )
    return Rect(corner, size)
}

/** A graph block: axes at zero (or the nearest edge), scale, one line per formula, the tapped point [probe], and a note when a formula is not understood. */
internal fun DrawScope.drawGraph(block: Block, style: BlockStyle, measurer: TextMeasurer, cache: GraphCache, probe: GraphProbe? = null) {
    val u = style.unit
    val left = block.x * u
    val top = block.y * u
    val width = block.w * u
    val height = block.h * u
    val right = left + width
    val bottom = top + height
    // A block without a positive size (a synced or hand-made one) has nothing to draw, and coerceIn would throw on it.
    if (!(width.isFinite() && height.isFinite() && width > 0f && height > 0f)) return
    val shape = cache.shape(block.text, block.points)
    val view = shape.view
    // A view without a finite positive span cannot be scaled: only the frame and the note are drawn.
    val xSpan = view.xMax - view.xMin
    val ySpan = view.yMax - view.yMin
    val scaled = xSpan.isFinite() && ySpan.isFinite() && xSpan > 0.0 && ySpan > 0.0

    fun px(x: Double) = left + ((x - view.xMin) / (view.xMax - view.xMin) * width).toFloat()
    fun py(y: Double) = top + ((view.yMax - y) / (view.yMax - view.yMin) * height).toFloat()
    fun curveColor(index: Int) = if (index == 0) style.primary else style.ink.copy(alpha = CURVE_ALPHAS[index.coerceAtMost(CURVE_ALPHAS.size - 1)])

    val pad = CoreConfig.NOTE_TEXT_PADDING * u
    val labelStyle = TextStyle(fontSize = LABEL_SP.sp, color = style.ink.copy(alpha = LABEL_ALPHA))
    drawRoundRect(style.outline, Offset(left, top), Size(width, height), CornerRadius(CORNER_DP * u), style = Stroke(u))
    clipRect(left, top, right, bottom) {
        if (scaled) {
            val axisX = px(0.0).coerceIn(left, right)
            val axisY = py(0.0).coerceIn(top, bottom)
            val gap = LABEL_GAP_DP * u
            for (tick in shape.xTicks) {
                val x = px(tick.value)
                drawLine(style.outline.copy(alpha = GRID_ALPHA), Offset(x, top), Offset(x, bottom), u)
            }
            for (tick in shape.yTicks) {
                val y = py(tick.value)
                drawLine(style.outline.copy(alpha = GRID_ALPHA), Offset(left, y), Offset(right, y), u)
            }
            drawLine(style.outline, Offset(left, axisY), Offset(right, axisY), AXIS_WIDTH_DP * u)
            drawLine(style.outline, Offset(axisX, top), Offset(axisX, bottom), AXIS_WIDTH_DP * u)
            for (tick in shape.xTicks) {
                val layout = measurer.measure(tick.label, labelStyle)
                val x = (px(tick.value) - layout.size.width / 2f).coerceIn(left, maxOf(left, right - layout.size.width))
                val below = axisY + gap
                val y = if (below + layout.size.height <= bottom) below else axisY - gap - layout.size.height
                drawText(layout, topLeft = Offset(x, y))
            }
            for (tick in shape.yTicks) {
                if (tick.value == 0.0) continue
                val layout = measurer.measure(tick.label, labelStyle)
                val before = axisX - gap - layout.size.width
                val x = if (before >= left) before else axisX + gap
                val y = (py(tick.value) - layout.size.height / 2f).coerceIn(top, maxOf(top, bottom - layout.size.height))
                drawText(layout, topLeft = Offset(x, y))
            }
            shape.curves.forEachIndexed { index, curve ->
                drawCurve(curve, view, left, top, width, height, curveColor(index), u)
            }
            if (probe != null) {
                val at = Offset(px(probe.point.x), py(probe.point.y))
                drawCircle(curveColor(probe.point.curve), POINT_RADIUS_DP * u, at)
                val layout = measurer.measure(probe.label(Locale.getDefault()), TextStyle(fontSize = POINT_LABEL_SP.sp, color = style.ink))
                val inset = POINT_LABEL_PAD_DP * u
                val chip = Size(layout.size.width + 2 * inset, layout.size.height + 2 * inset)
                val placed = graphLabelRect(at, chip, Rect(left, top, right, bottom), POINT_LABEL_GAP_DP * u)
                scale(placed.width / chip.width, placed.topLeft) {
                    drawRoundRect(style.placeholder, placed.topLeft, chip, CornerRadius(inset))
                    drawText(layout, topLeft = placed.topLeft + Offset(inset, inset))
                }
            }
        }
        val note = when {
            shape.bad -> style.graphBad
            block.text.isBlank() -> style.graphEmpty
            else -> null
        }
        if (note != null) {
            val noteStyle = TextStyle(fontSize = LABEL_SP.sp, color = style.ink)
            drawText(measurer, note, Offset(left + pad, top + pad), noteStyle, TextOverflow.Clip, size = Size(maxOf(0f, width - 2 * pad), maxOf(0f, height - 2 * pad)))
        }
    }
}

/** One line through [curve], its samples spread over [width]; a gap (`NaN`) or a jump taller than the block starts a new piece, so 1/x does not join its two branches. */
private fun DrawScope.drawCurve(curve: DoubleArray, view: GraphView, left: Float, top: Float, width: Float, height: Float, color: Color, u: Float) {
    if (curve.size < 2) return
    val path = Path()
    var pen = false
    var lastY = 0f
    for (i in curve.indices) {
        val value = curve[i]
        if (value.isNaN()) {
            pen = false
            continue
        }
        val x = left + width * i / (curve.size - 1)
        val raw = top + ((view.yMax - value) / (view.yMax - view.yMin) * height).toFloat()
        if (!raw.isFinite()) {
            pen = false
            continue
        }
        val y = raw.coerceIn(top - OFFSCREEN_HEIGHTS * height, top + (OFFSCREEN_HEIGHTS + 1) * height)
        if (pen && abs(y - lastY) <= height) path.lineTo(x, y) else path.moveTo(x, y)
        pen = true
        lastY = y
    }
    drawPath(path, color, style = Stroke(CURVE_WIDTH_DP * u, cap = StrokeCap.Round, join = StrokeJoin.Round))
}
