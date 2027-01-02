package app.belajaryuk.core

import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import net.objecthunter.exp4j.Expression
import net.objecthunter.exp4j.ExpressionBuilder

/** One typed formula y = f(x), ready to evaluate. */
class GraphFunction internal constructor(private val expression: Expression) {
    /** f([x]); `NaN` where the formula has no finite value (division by zero, sqrt of a negative, overflow). */
    fun at(x: Double): Double {
        val y = try {
            expression.setVariable("x", x).evaluate()
        } catch (_: RuntimeException) {
            // exp4j reports division by zero and similar as exceptions; here they are gaps in the line.
            return Double.NaN
        }
        return if (y.isFinite()) y else Double.NaN
    }
}

data class GraphView(val xMin: Double, val xMax: Double, val yMin: Double, val yMax: Double)

// Names exp4j 0.4.8 knows, so that nothing else reaches its parser. School notation differs for two:
// `log` is base 10 (exp4j `log10`) and `ln` is natural (exp4j `log`).
private val KNOWN_FUNCTIONS = setOf(
    "abs", "acos", "asin", "atan", "cbrt", "ceil", "cos", "cosh", "exp", "floor", "ln", "log", "log10", "log2",
    "sin", "sinh", "sqrt", "tan", "tanh", "signum", "expm1", "log1p",
)
private val EXP4J_NAMES = mapOf("ln" to "log", "log" to "log10")
private val CONSTANTS = setOf("x", "pi", "e")
private const val OPERATORS = "+-*/^"

private sealed interface Token {
    data class Number(val text: String) : Token
    data class Name(val text: String) : Token
    data class Symbol(val char: Char) : Token
}

private fun tokenize(text: String): List<Token>? {
    val tokens = ArrayList<Token>()
    var i = 0
    while (i < text.length) {
        val c = text[i]
        val start = i
        when {
            c.isDigit() || c == '.' -> {
                while (i < text.length && (text[i].isDigit() || text[i] == '.')) i++
                tokens += Token.Number(text.substring(start, i))
            }
            c.isLetter() -> {
                while (i < text.length && text[i].isLetterOrDigit()) i++
                tokens += Token.Name(text.substring(start, i))
            }
            c in OPERATORS || c == '(' || c == ')' -> {
                tokens += Token.Symbol(c)
                i++
            }
            else -> return null
        }
    }
    return tokens
}

private fun isFunction(token: Token?, next: Token?) =
    token is Token.Name && token.text in KNOWN_FUNCTIONS && next == Token.Symbol('(')

/** The formula in exp4j's syntax, or null when it holds anything but numbers, x, pi, e, known functions and `+ - * / ^ ( )`. */
private fun normalize(line: String): String? {
    if (line.length > CoreConfig.NOTE_GRAPH_MAX_CHARS) return null
    val text = line.lowercase().filterNot { it.isWhitespace() }.removePrefix("y=")
        .replace(',', '.').replace("π", "pi")
    if (text.isEmpty()) return null
    // shortcut: a run of letters and digits is one name, so "xsin(x)" or "x2" is rejected rather than split; add splitting if users type it.
    val tokens = tokenize(text) ?: return null
    // validate() accepts "()" and "sin()", so empty parentheses are refused here.
    if (tokens.zipWithNext().any { (a, b) -> a == Token.Symbol('(') && b == Token.Symbol(')') }) return null
    val out = StringBuilder()
    for ((i, token) in tokens.withIndex()) {
        val next = tokens.getOrNull(i + 1)
        when (token) {
            is Token.Number -> out.append(token.text)
            is Token.Name -> {
                if (!isFunction(token, next) && token.text !in CONSTANTS) return null
                out.append(if (isFunction(token, next)) EXP4J_NAMES[token.text] ?: token.text else token.text)
            }
            is Token.Symbol -> out.append(token.char)
        }
        val endsValue = token is Token.Number || token is Token.Symbol && token.char == ')' ||
            token is Token.Name && !isFunction(token, next)
        val startsValue = next == Token.Symbol('(') || next is Token.Name
        if (endsValue && startsValue) out.append('*')
    }
    return out.toString()
}

/** The function typed on [line] ("y = 0,5x+1", "2(x+1)", "3sin(x)"), or null when it is not a formula in x. */
fun graphFunction(line: String): GraphFunction? {
    val text = normalize(line) ?: return null
    return try {
        // build() does not check operands ("x+" builds); validate() does, with x set.
        val expression = ExpressionBuilder(text).variable("x").build().setVariable("x", 1.0)
        if (expression.validate().isValid) GraphFunction(expression) else null
    } catch (_: RuntimeException) {
        null
    }
}

/** The non-blank trimmed lines of [text], at most [CoreConfig.NOTE_GRAPH_MAX_LINES]. */
fun graphLines(text: String): List<String> =
    text.lines().map { it.trim() }.filter { it.isNotEmpty() }.take(CoreConfig.NOTE_GRAPH_MAX_LINES)

/** [samples] values of [f] spread over [xMin]..[xMax] including both ends; `NaN` marks a gap. */
fun sampleGraph(f: GraphFunction, xMin: Double, xMax: Double, samples: Int): List<Double> {
    if (samples <= 0) return emptyList()
    if (samples == 1) return listOf(f.at(xMin))
    return List(samples) { f.at(xMin + (xMax - xMin) * it / (samples - 1)) }
}

/** [points] is empty or `[xMin, xMax, yMin, yMax]`; an unusable x range becomes the default and `yMin == yMax` means automatic y. */
fun graphView(points: List<Float>, functions: List<GraphFunction>): GraphView {
    val given = points.take(4).map { it.toDouble() }.takeIf { it.size == 4 && it.all(Double::isFinite) }
    val range = given?.takeIf { it[0] < it[1] }
    val xMin = range?.get(0) ?: CoreConfig.NOTE_GRAPH_X_MIN
    val xMax = range?.get(1) ?: CoreConfig.NOTE_GRAPH_X_MAX
    if (given != null && given[2] < given[3]) return GraphView(xMin, xMax, given[2], given[3])

    val values = functions
        .flatMap { sampleGraph(it, xMin, xMax, CoreConfig.NOTE_GRAPH_SAMPLES) }
        .filter { it.isFinite() }.sorted()
    if (values.isEmpty()) return GraphView(xMin, xMax, -CoreConfig.NOTE_GRAPH_FLAT_HALF_RANGE, CoreConfig.NOTE_GRAPH_FLAT_HALF_RANGE)
    fun percentile(p: Double) = values[(p * (values.size - 1)).roundToInt()]
    val low = percentile(CoreConfig.NOTE_GRAPH_Y_LOW_PERCENTILE)
    val high = percentile(CoreConfig.NOTE_GRAPH_Y_HIGH_PERCENTILE)
    if (high - low <= 0.0) {
        return GraphView(xMin, xMax, low - CoreConfig.NOTE_GRAPH_FLAT_HALF_RANGE, high + CoreConfig.NOTE_GRAPH_FLAT_HALF_RANGE)
    }
    val pad = (high - low) * CoreConfig.NOTE_GRAPH_Y_PADDING
    val yMin = low - pad
    val yMax = high + pad
    if (!(yMin.isFinite() && yMax.isFinite() && yMax > yMin)) {
        return GraphView(xMin, xMax, -CoreConfig.NOTE_GRAPH_FLAT_HALF_RANGE, CoreConfig.NOTE_GRAPH_FLAT_HALF_RANGE)
    }
    return GraphView(xMin, xMax, yMin, yMax)
}

/** A point on the line of formula number [curve] (counted among the understood formulas). */
data class GraphPoint(val curve: Int, val x: Double, val y: Double)

/**
 * The point on a line of [functions] nearest to a tap, within [reach]. The tap is [tapX] and [tapY], fractions of the
 * block (0 at the left and top); [width], [height] and [reach] are in the same units, so distance counts the same both ways.
 * Null when no line passes within [reach] or the view cannot be scaled.
 */
fun graphPick(functions: List<GraphFunction>, view: GraphView, width: Double, height: Double, tapX: Double, tapY: Double, reach: Double): GraphPoint? {
    val xSpan = view.xMax - view.xMin
    val ySpan = view.yMax - view.yMin
    val usable = listOf(xSpan, ySpan, width, height, tapX, tapY, reach).all(Double::isFinite) && xSpan > 0.0 && ySpan > 0.0 && width > 0.0 && height > 0.0 && reach >= 0.0
    if (!usable) return null
    val tapU = tapX * width
    val tapV = tapY * height
    val around = reach / width * xSpan
    val centre = view.xMin + tapX * xSpan
    var best: GraphPoint? = null
    var bestDistance = Double.MAX_VALUE
    functions.forEachIndexed { index, f ->
        var lo = max(view.xMin, centre - around)
        var hi = min(view.xMax, centre + around)
        if (lo > hi) return@forEachIndexed // the tap is farther than [reach] to the side of the view
        var found: GraphPoint? = null
        var foundDistance = Double.MAX_VALUE
        repeat(CoreConfig.NOTE_GRAPH_PICK_ROUNDS) { round ->
            val steps = if (round == 0) CoreConfig.NOTE_GRAPH_PICK_FIRST_STEPS else CoreConfig.NOTE_GRAPH_PICK_STEPS
            val step = (hi - lo) / steps
            for (i in 0..steps) {
                val x = lo + step * i
                val y = f.at(x)
                if (y.isNaN() || y < view.yMin || y > view.yMax) continue // the line is not drawn there
                val distance = hypot((x - view.xMin) / xSpan * width - tapU, (view.yMax - y) / ySpan * height - tapV)
                if (distance < foundDistance) {
                    foundDistance = distance
                    found = GraphPoint(index, x, y)
                }
            }
            val at = found ?: return@forEachIndexed
            lo = max(view.xMin, at.x - step)
            hi = min(view.xMax, at.x + step)
        }
        // A tie keeps the earlier formula.
        if (found != null && foundDistance <= reach && foundDistance < bestDistance) {
            best = found
            bestDistance = foundDistance
        }
    }
    return best
}

/**
 * Scale values inside [min]..[max], a step of 1, 2 or 5 times a power of ten, about [CoreConfig.NOTE_GRAPH_TICKS] of them.
 * Empty when the range cannot carry a scale: not finite, empty, too small or too large for a step, or more than [MAX_TICKS] values.
 */
fun graphTicks(min: Double, max: Double): List<Double> {
    if (!min.isFinite() || !max.isFinite() || max <= min) return emptyList()
    val raw = (max - min) / CoreConfig.NOTE_GRAPH_TICKS
    // Past these limits a step is subnormal or overflows, and the values are noise.
    if (raw !in MIN_TICK_SPAN..MAX_TICK_SPAN) return emptyList()
    val magnitude = 10.0.pow(floor(log10(raw)))
    val step = listOf(1.0, 2.0, 5.0, 10.0).map { it * magnitude }.firstOrNull { it >= raw * (1 - 1e-9) } ?: return emptyList()
    if (!step.isFinite() || step <= 0.0) return emptyList()
    val first = ceil(min / step - 1e-9)
    val last = floor(max / step + 1e-9)
    if (!first.isFinite() || !last.isFinite() || last < first || last - first >= MAX_TICKS) return emptyList()
    return (first.toLong()..last.toLong()).map { it * step }
}

private const val MAX_TICKS = 100
private const val MIN_TICK_SPAN = 1e-300
private const val MAX_TICK_SPAN = 1e300
