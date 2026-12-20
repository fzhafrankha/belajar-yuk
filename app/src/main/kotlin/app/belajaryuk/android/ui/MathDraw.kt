package app.belajaryuk.android.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import app.belajaryuk.core.CoreConfig
import app.belajaryuk.core.latexLine
import ru.noties.jlatexmath.JLatexMathDrawable

/** Built equations by line, size and colour; null for a line the renderer refused. */
internal class MathCache {
    private val built = HashMap<Triple<String, Float, Int>, JLatexMathDrawable?>()

    fun get(latex: String, textSize: Float, color: Int): JLatexMathDrawable? {
        val key = Triple(latex, textSize, color)
        if (key !in built) built[key] = build(latex, textSize, color)
        return built[key]
    }

    // Throwable: the LaTeX comes from a model or a person, and deeply nested input overflows the parser's stack.
    private fun build(latex: String, textSize: Float, color: Int) = if (latex.length > CoreConfig.NOTE_MATH_MAX_CHARS) {
        null
    } else {
        try {
            JLatexMathDrawable.builder(latex).textSize(textSize).color(color).build()
        } catch (e: Throwable) {
            null
        }
    }
}

/** A block's text: lines with `$...$` as equations, shrunk to the block's width, the others as plain text. */
internal fun DrawScope.drawNoteText(measurer: TextMeasurer, math: MathCache, text: String, topLeft: Offset, style: TextStyle, size: Size) {
    val lines = text.split('\n')
    if (lines.none { latexLine(it) != null }) {
        drawText(measurer, text, topLeft, style, TextOverflow.Clip, size = size)
        return
    }
    clipRect(topLeft.x, topLeft.y, topLeft.x + size.width, topLeft.y + size.height) {
        var y = topLeft.y
        for (line in lines) {
            val drawable = latexLine(line)?.let { math.get(it, style.fontSize.toPx(), style.color.toArgb()) }
            if (drawable == null) {
                val layout = measurer.measure(line, style, constraints = Constraints(maxWidth = size.width.toInt()))
                drawText(layout, topLeft = Offset(topLeft.x, y))
                y += layout.size.height
            } else {
                val scale = minOf(1f, size.width / drawable.intrinsicWidth)
                drawable.setBounds(0, 0, drawable.intrinsicWidth, drawable.intrinsicHeight)
                withTransform({
                    translate(topLeft.x, y)
                    scale(scale, scale, Offset.Zero)
                }) { drawIntoCanvas { drawable.draw(it.nativeCanvas) } }
                y += drawable.intrinsicHeight * scale
            }
        }
    }
}
