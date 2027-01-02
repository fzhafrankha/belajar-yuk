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

    private val square = GraphView(-10.0, 10.0, -10.0, 10.0)

    // A 200 x 200 block over -10..10 both ways: one unit of the graph is 10 block units, x = 0 is 100, y = 0 is 100.
    private fun pick(functions: List<GraphFunction>, x: Double, y: Double, reach: Double = 24.0) =
        graphPick(functions, square, 200.0, 200.0, x / 200.0, y / 200.0, reach)

    @Test
    fun `a tap on a line gives the exact point of the formula`() {
        val point = pick(listOf(fn("x^2")), 120.0, 60.0)!! // x = 2, y = 4
        assertEquals(0, point.curve)
        assertEquals(2.0, point.x, 0.01)
        assertEquals(4.0, point.y, 0.05)
        assertEquals(point.x * point.x, point.y, 1e-9)
    }

    @Test
    fun `a tap near a line snaps to it and a tap far from every line gives nothing`() {
        val near = pick(listOf(fn("x")), 130.0, 75.0)!! // 5 units off the line y = x
        assertEquals(near.x, near.y, 1e-9)
        assertNull(pick(listOf(fn("x")), 20.0, 20.0)) // the opposite corner
        assertNull(pick(listOf(fn("x")), 130.0, 130.0, reach = 5.0))
    }

    @Test
    fun `the nearer of two lines wins and keeps its number`() {
        val lines = listOf(fn("x"), fn("-x"))
        assertEquals(1, pick(lines, 150.0, 140.0)!!.curve)
        assertEquals(0, pick(lines, 150.0, 60.0)!!.curve)
    }

    @Test
    fun `a gap in the formula is not a point`() {
        val root = listOf(fn("sqrt(x)"))
        assertNull(pick(root, 40.0, 100.0)) // left of zero there is no line
        val right = pick(root, 140.0, 80.0)!! // x = 4, y = 2: and right of zero there is
        assertEquals(4.0, right.x, 0.05)
        assertEquals(2.0, right.y, 0.05)
        assertNull(pick(listOf(fn("1/0")), 100.0, 100.0))
    }

    @Test
    fun `a view or size that cannot be scaled gives nothing and never throws`() {
        val f = listOf(fn("x"))
        assertNull(graphPick(f, GraphView(0.0, 0.0, -1.0, 1.0), 200.0, 200.0, 0.5, 0.5, 24.0))
        assertNull(graphPick(f, square, 0.0, 200.0, 0.5, 0.5, 24.0))
        assertNull(graphPick(f, square, 200.0, 200.0, Double.NaN, 0.5, 24.0))
        assertNull(graphPick(emptyList(), square, 200.0, 200.0, 0.5, 0.5, 24.0))
        assertNull(graphPick(f, GraphView(-1e308, 1e308, -1e308, 1e308), 200.0, 200.0, 0.5, 0.5, 24.0))
    }

    @Test
    fun `a tap around the gap of one over x gives no point in the gap`() {
        val f = listOf(fn("1/x"))
        for (tapX in listOf(90.0, 98.0, 100.0, 102.0, 110.0)) {
            for (tapY in listOf(20.0, 90.0, 100.0, 110.0, 180.0)) {
                val point = pick(f, tapX, tapY)
                if (point != null) {
                    assertTrue(point.x != 0.0 && point.y.isFinite(), "x=${point.x} y=${point.y}")
                    assertEquals(1.0, point.x * point.y, 1e-9)
                }
            }
        }
        // x = 0 lies inside the reach and is a gap, yet the branch beside it is found.
        val branch = pick(f, 104.0, 20.0)!! // a point of the branch x > 0, high up
        assertTrue(branch.x > 0.0)
    }

    @Test
    fun `a tap at the left or right edge stays inside the x range`() {
        val f = listOf(fn("x"))
        for (tapX in listOf(0.0, 1.0)) {
            val point = graphPick(f, square, 200.0, 200.0, tapX, 1.0 - tapX, 24.0)!!
            assertTrue(point.x in square.xMin..square.xMax, "x=${point.x}")
        }
        assertEquals(-10.0, graphPick(f, square, 200.0, 200.0, 0.0, 1.0, 24.0)!!.x, 1e-9)
        assertEquals(10.0, graphPick(f, square, 200.0, 200.0, 1.0, 0.0, 24.0)!!.x, 1e-9)
        // A tap farther outside the view than the reach finds nothing rather than a point beyond the range.
        assertNull(graphPick(f, square, 200.0, 200.0, 2.0, 2.0, 24.0))
    }

    @Test
    fun `three formulas pick the nearest and keep their number`() {
        val lines = listOf(fn("x"), fn("0"), fn("-x"))
        assertEquals(0, pick(lines, 150.0, 60.0)!!.curve) // near y = x at x = 5
        assertEquals(1, pick(lines, 150.0, 98.0)!!.curve) // near y = 0
        assertEquals(2, pick(lines, 150.0, 140.0)!!.curve) // near y = -x
    }

    @Test
    fun `a reach of zero needs a tap exactly on the line`() {
        val f = listOf(fn("x"))
        val exact = pick(f, 100.0, 100.0, reach = 0.0)!! // the origin
        assertEquals(0.0, exact.x, 1e-12)
        assertEquals(0.0, exact.y, 1e-12)
        assertNull(pick(f, 100.0, 101.0, reach = 0.0))
        assertNull(pick(f, 140.0, 100.0, reach = 0.0))
    }

    @Test
    fun `a very steep line is still found`() {
        // y = 1000 x crosses the tap height at x = 0.001, between the samples of the first rounds.
        val point = pick(listOf(fn("1000*x")), 100.0, 90.0)!!
        assertEquals(0.001, point.x, 1e-5)
        assertNull(pick(listOf(fn("1000*x")), 140.0, 90.0))
    }

    @Test
    fun `a point where the line leaves the view is not offered`() {
        val point = pick(listOf(fn("x^2")), 135.0, 2.0)!! // beside the top edge, where x^2 passes 10 at x = 3.16
        assertTrue(point.y <= square.yMax, "${point.y}")
        assertTrue(point.x <= 3.17, "${point.x}")
    }

    // The default 280 x 220 block with automatic y, taps in dp from the top left, reach 24 dp.
    private fun pickInBlock(functions: List<GraphFunction>, x: Double, y: Double): GraphPoint? {
        val view = graphView(emptyList(), functions)
        return graphPick(functions, view, 280.0, 220.0, x / 280.0, y / 220.0, 24.0)
    }

    private fun distanceInBlock(functions: List<GraphFunction>, point: GraphPoint, x: Double, y: Double): Double {
        val view = graphView(emptyList(), functions)
        val px = (point.x - view.xMin) / (view.xMax - view.xMin) * 280.0
        val py = (view.yMax - point.y) / (view.yMax - view.yMin) * 220.0
        return kotlin.math.hypot(px - x, py - y)
    }

    @Test
    fun `a tap near the steep branch of one over x squared snaps to the nearest branch`() {
        val f = listOf(fn("1/x^2"))
        val point = pickInBlock(f, 149.72, 70.89)!!
        assertEquals(0.623, point.x, 0.02)
        assertTrue(distanceInBlock(f, point, 149.72, 70.89) < 1.1)
    }

    @Test
    fun `a tap on an oscillating line snaps to the nearest wave`() {
        val f = listOf(fn("sin(3x)"))
        val point = pickInBlock(f, 140.05, 86.69)!!
        assertEquals(0.085, point.x, 0.02)
        assertTrue(distanceInBlock(f, point, 140.05, 86.69) < 1.2)
    }

    @Test
    fun `the nearest branch keeps its formula number when two formulas compete`() {
        val f = listOf(fn("ln(x-100)"), fn("1/x^2")) // the first is nothing but gaps, so the view is the same as for one formula
        val point = pickInBlock(f, 149.72, 70.89)!!
        assertEquals(1, point.curve)
        assertEquals(0.623, point.x, 0.02)
    }

    @Test
    fun `tan with two branches in reach returns the nearer branch`() {
        // Branches cross y = 0 at x = 0 and x = pi; both are inside the 24 dp reach of a tap between them.
        val f = listOf(fn("tan(x)"))
        val view = graphView(emptyList(), f)
        fun tap(x: Double) = (x - view.xMin) / (view.xMax - view.xMin) * 280.0 to (view.yMax - 0.0) / (view.yMax - view.yMin) * 220.0
        val nearZero = tap(1.4)
        assertTrue(pickInBlock(f, nearZero.first, nearZero.second)!!.x in -Math.PI / 2..Math.PI / 2)
        val nearPi = tap(1.75)
        assertTrue(pickInBlock(f, nearPi.first, nearPi.second)!!.x in Math.PI / 2..3 * Math.PI / 2)
    }
}
