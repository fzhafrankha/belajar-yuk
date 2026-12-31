package app.belajaryuk.core

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class GraphTest {
    private fun fn(line: String): GraphFunction = assertNotNull(graphFunction(line), line)

    @Test
    fun `normalizes typed formulas`() {
        assertEquals(2.0, fn("y = 0,5x+1").at(2.0))
        assertEquals(8.0, fn("2(x+1)").at(3.0))
        assertEquals(0.0, fn("3sin(x)").at(0.0))
        assertEquals(1.0, fn("ln(x)").at(Math.E), 1e-9)
        assertEquals(Math.PI, fn("π*x").at(1.0), 1e-12)
    }

    @Test
    fun `log is base ten and ln is natural`() {
        assertEquals(2.0, fn("log(100)").at(0.0), 1e-9)
        assertEquals(1.0, fn("ln(e)").at(0.0), 1e-9)
        assertEquals(3.0, fn("log10(1000)").at(0.0), 1e-9)
        assertEquals(3.0, fn("log2(8)").at(0.0), 1e-9)
        assertEquals(2.0, fn("2log(x)").at(10.0), 1e-9)
        assertEquals(2.0, fn("LOG(x)").at(100.0), 1e-9)
    }

    @Test
    fun `rejects what is not a formula`() {
        for (bad in listOf("", "y=", "x^2; drop", "System.exit(0)", "foo(x)")) {
            assertNull(graphFunction(bad), bad)
        }
        assertNull(graphFunction("x+".repeat(CoreConfig.NOTE_GRAPH_MAX_CHARS) + "1"))
    }

    @Test
    fun `rejects malformed formulas`() {
        for (bad in listOf("x+", "2x^", "x^", "*x", "x**2", "()", "sin()", "(x", "x)", "+", "x+*2", "2^*x", "sin", "sin x", "x(", "(+)")) {
            assertNull(graphFunction(bad), bad)
        }
    }

    @Test
    fun `keeps valid formulas valid`() {
        assertEquals(-3.0, fn("-x").at(3.0))
        assertEquals(0.5, fn("2^-1").at(0.0))
        assertEquals(0.25, fn("x^-2").at(2.0))
        assertEquals(6.0, fn("2(x+1)").at(2.0))
        assertEquals(0.0, fn("3sin(x)").at(0.0))
        assertEquals(2.5, fn("0,5x+1").at(3.0))
        assertEquals(4.0, fn("y=x^2").at(2.0))
        assertEquals(-3.0, fn("-(x+1)").at(2.0))
        assertEquals(5.0, fn("+x").at(5.0))
        assertEquals(3.0, fn("2--1").at(0.0))
        assertEquals(1.0, fn("sin(x)^2+cos(x)^2").at(0.7), 1e-9)
    }

    @Test
    fun `gaps are NaN`() {
        val v = sampleGraph(fn("1/x"), -1.0, 1.0, 5)
        assertEquals(5, v.size)
        assertTrue(v[2].isNaN())
        assertTrue(v.filterIndexed { i, _ -> i != 2 }.all { it.isFinite() })
        assertTrue(fn("sqrt(x)").at(-1.0).isNaN())
    }

    @Test
    fun view() {
        val parabola = graphView(emptyList(), listOf(fn("x^2-4")))
        assertEquals(-10.0, parabola.xMin)
        assertEquals(10.0, parabola.xMax)
        assertTrue(parabola.yMin <= -4.0)
        assertTrue(parabola.yMax >= 80.0)
        assertTrue(graphView(emptyList(), listOf(fn("1/x"))).yMax <= 10.0)
        val flat = graphView(emptyList(), listOf(fn("3")))
        assertTrue(flat.yMax - flat.yMin >= 2.0)

        val sameX = graphView(listOf(5f, 5f, 0f, 1f), listOf(fn("x")))
        assertEquals(-10.0, sameX.xMin)
        assertEquals(10.0, sameX.xMax)

        assertEquals(GraphView(-2.0, 2.0, -1.0, 1.0), graphView(listOf(-2f, 2f, -1f, 1f), listOf(fn("x"))))

        val autoY = graphView(listOf(-2f, 2f, 0f, 0f), listOf(fn("x")))
        assertEquals(-2.0, autoY.xMin)
        assertEquals(2.0, autoY.xMax)
        assertTrue(autoY.yMin < -2.0 && autoY.yMax > 2.0)
    }

    @Test
    fun ticks() {
        val t = graphTicks(-10.0, 10.0)
        assertTrue(t.any { abs(it) < 1e-9 })
        assertTrue(t.all { v -> listOf(2.0, 5.0).any { abs(v / it - Math.round(v / it)) < 1e-9 } })
        val unit = graphTicks(0.0, 1.0)
        assertTrue(unit.any { abs(it - 0.2) < 1e-9 })
        assertTrue(unit.any { abs(it - 0.4) < 1e-9 })
    }

    @Test
    fun `ticks never throw or explode on degenerate ranges`() {
        assertTrue(graphTicks(0.0, 1e-320).isEmpty())
        assertTrue(graphTicks(0.0, 1e-323).isEmpty())
        assertTrue(graphTicks(-1e308, 1e308).isEmpty())
        assertTrue(graphTicks(1e300, 1e300 * 1.0000001).size <= 100)
        assertTrue(graphTicks(1e15, 1e15 + 1).size <= 100)
        assertTrue(graphTicks(0.0, 1.0).isNotEmpty())
    }

    @Test
    fun `extreme formulas give a view and ticks without throwing`() {
        for ((line, points) in listOf("exp(-2680x^2)" to emptyList(), "x^316" to listOf(0f, 0.1f, 0f, 0f), "10^-323*sin(x)" to emptyList(), "10^20" to emptyList())) {
            val view = graphView(points, listOf(fn(line)))
            graphTicks(view.xMin, view.xMax)
            val ticks = graphTicks(view.yMin, view.yMax)
            assertTrue(ticks.size <= 100, line)
        }
    }

    @Test
    fun lines() {
        assertEquals(listOf("a", "b", "c"), graphLines("a\n\n b \nc\nd"))
    }
}
