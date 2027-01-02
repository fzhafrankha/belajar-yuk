package app.belajaryuk.android.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import app.belajaryuk.core.Block
import app.belajaryuk.core.BlockKind
import app.belajaryuk.core.CoreConfig
import app.belajaryuk.core.GraphPoint
import app.belajaryuk.core.put
import app.belajaryuk.core.remove
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class NoteCanvasTest {
    private fun block(id: String, x: Float, y: Float, w: Float, h: Float, kind: BlockKind = BlockKind.TEXT, deleted: Boolean = false) =
        Block(id, kind, x, y, w, h, updatedAt = 1, deleted = deleted)

    private fun near(a: Offset, b: Offset) = assertTrue((a - b).getDistance() < 1e-3f, "$a != $b")

    @Test fun screenAndCanvasRoundTrip() {
        val view = Viewport(30f, -12f, 1.5f)
        val unit = 2f
        near(Offset(30f, -12f), view.toScreen(Offset.Zero, unit))
        near(Offset(60f, -6f), view.toScreen(Offset(10f, 2f), unit))
        near(Offset(10f, 2f), view.toCanvas(Offset(60f, -6f), unit))
        val p = Offset(123f, 456f)
        near(p, view.toCanvas(view.toScreen(p, unit), unit))
    }

    @Test fun zoomKeepsThePointUnderTheFingers() {
        val view = Viewport(30f, 40f, 1f)
        val centroid = Offset(200f, 300f)
        val under = view.toCanvas(centroid, 2f)
        val zoomed = view.transform(centroid, Offset.Zero, 2f)
        assertEquals(2f, zoomed.zoom)
        near(under, zoomed.toCanvas(centroid, 2f))
    }

    @Test fun zoomIsClampedAndPanMoves() {
        assertEquals(CoreConfig.NOTE_MAX_ZOOM, Viewport().transform(Offset.Zero, Offset.Zero, 100f).zoom)
        assertEquals(CoreConfig.NOTE_MIN_ZOOM, Viewport().transform(Offset.Zero, Offset.Zero, 0.001f).zoom)
        assertEquals(Viewport(5f, -7f, 1f), Viewport().transform(Offset(9f, 9f), Offset(5f, -7f), 1f))
    }

    @Test fun hitFindsTopmostLiveBlock() {
        val under = block("under", 0f, 0f, 100f, 100f)
        val over = block("over", 50f, 50f, 100f, 100f)
        val gone = block("gone", 60f, 60f, 20f, 20f, deleted = true)
        val blocks = listOf(under, over, gone)
        assertEquals("over", hitBlock(blocks, Offset(70f, 70f), 0f)?.id)
        assertEquals("under", hitBlock(blocks, Offset(10f, 10f), 0f)?.id)
        assertNull(hitBlock(blocks, Offset(300f, 300f), 0f))
        assertNull(hitBlock(blocks, Offset(155f, 155f), 10f))
        // A thin block, such as a straight stroke, is hit within the touch size around it.
        val line = block("line", 0f, 200f, 100f, 1f, BlockKind.STROKE)
        assertEquals("line", hitBlock(listOf(line), Offset(50f, 208f), 10f)?.id)
        assertNull(hitBlock(listOf(line), Offset(50f, 212f), 10f))
    }

    @Test fun topicIsHitOnlyByItsHeader() {
        val topic = block("t", 0f, 0f, 320f, 400f, BlockKind.TOPIC)
        assertEquals("t", hitBlock(listOf(topic), Offset(100f, 10f), 0f)?.id)
        assertNull(hitBlock(listOf(topic), Offset(100f, 200f), 0f))
    }

    @Test fun handleIsTheBottomRightCorner() {
        val b = block("b", 10f, 10f, 100f, 50f)
        assertTrue(hitHandle(b, Offset(105f, 58f), 8f))
        assertTrue(!hitHandle(b, Offset(50f, 30f), 8f))
    }

    @Test fun strokeKeepsPointsRelativeToItsBox() {
        val s = strokeBlock("s", listOf(Offset(10f, 20f), Offset(30f, 25f), Offset(20f, 40f)), 5)!!
        assertEquals(BlockKind.STROKE, s.kind)
        assertEquals(listOf(10f, 20f, 20f, 20f), listOf(s.x, s.y, s.w, s.h))
        assertEquals(listOf(0f, 0f, 20f, 5f, 10f, 20f), s.points)
        assertNull(strokeBlock("s", listOf(Offset(1f, 1f)), 5))
    }

    private val graph = block("g", 40f, 60f, CoreConfig.NOTE_GRAPH_WIDTH, CoreConfig.NOTE_GRAPH_HEIGHT, BlockKind.GRAPH).copy(text = "x^2")

    /** Where (x, y) of [graph] shows on the canvas. */
    private fun GraphCache.at(x: Double, y: Double, graph: Block = this@NoteCanvasTest.graph): Offset {
        val view = shape(graph.text, graph.points).view
        return Offset(
            graph.x + ((x - view.xMin) / (view.xMax - view.xMin) * graph.w).toFloat(),
            graph.y + ((view.yMax - y) / (view.yMax - view.yMin) * graph.h).toFloat(),
        )
    }

    @Test fun graphValueKeepsThreeSignificantDigits() {
        assertEquals("1.23", formatGraphValue(1.23456, Locale.US))
        assertEquals("1,23", formatGraphValue(1.23456, Locale("id", "ID")))
        assertEquals("0.000123", formatGraphValue(0.000123456, Locale.US))
        assertEquals("-0.0004", formatGraphValue(-0.0004, Locale.US))
        assertEquals("123456", formatGraphValue(123456.0, Locale.US))
        assertEquals("123456789012", formatGraphValue(123456789012.0, Locale.US))
        for (zero in listOf(0.0, -0.0, 1e-12, -1e-12)) assertEquals("0", formatGraphValue(zero, Locale.US))
    }

    @Test fun hugeGraphValueIsShortAndTinyOneIsZero() {
        assertEquals("1.23e+12", formatGraphValue(1.234e12, Locale.US))
        assertEquals("-1,23e+12", formatGraphValue(-1.234e12, Locale("id", "ID")))
        assertEquals("1e+12", formatGraphValue(999_999_999_999.9, Locale.US)) // rounding adds the digit that is over the limit
        assertEquals("2.69e+43", formatGraphValue(Math.exp(100.0), Locale.US))
        assertEquals("1.8e+308", formatGraphValue(Double.MAX_VALUE, Locale.US))
        assertEquals("0", formatGraphValue(Double.MIN_VALUE, Locale.US))
        assertEquals("0", formatGraphValue(-Double.MIN_VALUE, Locale.US))
    }

    @Test fun graphPointLabelJoinsWithSemicolon() {
        assertEquals("(2; 4)", graphPointLabel(GraphPoint(0, 2.0, 4.0), Locale.US))
        assertEquals("(-1,5; 2,25)", graphPointLabel(GraphPoint(0, -1.5, 2.25), Locale("id", "ID")))
    }

    @Test fun graphProbeFollowsTheBlockItWasMadeFor() {
        val cache = GraphCache()
        val probe = cache.probe(graph, cache.at(2.0, 4.0), CoreConfig.NOTE_TOUCH_DP)!!
        val point = probe.point
        assertTrue(probe.on(graph))
        assertEquals(2.0, point.x, 0.05)
        assertEquals(point.x * point.x, point.y, 1e-9)
        assertTrue(probe.on(graph.copy(x = 500f, w = 90f))) // moved or resized, still the same line
        assertFalse(probe.on(graph.copy(id = "other")))
        assertFalse(probe.on(graph.copy(text = "x^3")))
        assertFalse(probe.on(graph.copy(points = listOf(-5f, 5f, 0f, 0f))))
    }

    @Test fun graphProbeEndsWhenItsBlockIsGoneOrChanged() {
        val cache = GraphCache()
        val probe = cache.probe(graph, cache.at(2.0, 4.0), CoreConfig.NOTE_TOUCH_DP)!!
        val other = graph.copy(id = "other")
        assertTrue(probe.onAny(listOf(other, graph)))
        assertFalse(probe.onAny(listOf(other)))
        assertFalse(probe.onAny(listOf(other, graph.copy(deleted = true))))
        assertFalse(probe.onAny(listOf(other, graph.copy(text = "x^2*2"))))
        assertFalse(probe.onAny(listOf(other, graph.copy(points = listOf(-5f, 5f, 0f, 0f)))))
    }

    @Test fun graphLabelShowsTheValueAtItsRoundedX() {
        val cache = GraphCache()
        val probe = cache.probe(graph, cache.at(2.0025, 2.0025 * 2.0025), CoreConfig.NOTE_TOUCH_DP)!!
        assertEquals(GraphPoint(0, 2.0, 4.0), probe.point)
        assertEquals("(2; 4)", probe.label(Locale.US))
        assertEquals("(2; 4)", probe.label(Locale.US))
        val decimal = cache.probe(graph, cache.at(1.5, 2.25), CoreConfig.NOTE_TOUCH_DP)!!
        assertEquals("(1.5; 2.25)", decimal.label(Locale.US))
        assertEquals("(1,5; 2,25)", decimal.label(Locale("id", "ID")))
    }

    @Test fun graphPointStaysExactWhenTheRoundedXIsNotBesideIt() {
        val cache = GraphCache()
        // No value at x = 2.
        val gap = graph.copy(text = "sqrt(x-2.001)", points = listOf(0f, 5f, -1f, 3f))
        val edge = cache.probe(gap, cache.at(2.0015, 0.0224, gap), CoreConfig.NOTE_TOUCH_DP)!!.point
        assertTrue(edge.x >= 2.001 && edge.y.isFinite(), "$edge")
        // x = 10 is far to the left of the tap in so narrow a range.
        val narrow = graph.copy(points = listOf(10f, 10.1f, 99f, 103f))
        assertEquals(10.04, cache.probe(narrow, cache.at(10.04, 10.04 * 10.04, narrow), CoreConfig.NOTE_TOUCH_DP)!!.point.x, 1e-3)
    }

    private val labelBlock = Rect(100f, 200f, 380f, 420f)

    private fun inside(inner: Rect, outer: Rect) = assertTrue(
        inner.left >= outer.left - 1e-3f && inner.top >= outer.top - 1e-3f && inner.right <= outer.right + 1e-3f && inner.bottom <= outer.bottom + 1e-3f,
        "$inner is not inside $outer",
    )

    @Test fun graphLabelTurnsInwardAtTheEdges() {
        val chip = Size(80f, 24f)
        assertEquals(Rect(Offset(206f, 270f), chip), graphLabelRect(Offset(200f, 300f), chip, labelBlock, 6f)) // above right
        assertEquals(Rect(Offset(284f, 270f), chip), graphLabelRect(Offset(370f, 300f), chip, labelBlock, 6f)) // right edge: left
        assertEquals(Rect(Offset(206f, 216f), chip), graphLabelRect(Offset(200f, 210f), chip, labelBlock, 6f)) // top edge: below
        for (at in listOf(labelBlock.topLeft, labelBlock.topRight, labelBlock.bottomLeft, labelBlock.bottomRight)) {
            val placed = graphLabelRect(at, chip, labelBlock, 6f)
            inside(placed, labelBlock)
            assertEquals(chip, placed.size)
        }
    }

    @Test fun graphLabelShrinksToFitASmallBlock() {
        val small = Rect(Offset(100f, 200f), Size(CoreConfig.NOTE_MIN_BLOCK, CoreConfig.NOTE_MIN_BLOCK))
        for (at in listOf(small.topLeft, small.center, small.bottomRight)) {
            val wide = graphLabelRect(at, Size(80f, 24f), small, 6f)
            inside(wide, small)
            assertEquals(Size(40f, 12f), wide.size) // both sides by the same factor
            val tall = graphLabelRect(at, Size(40f, 80f), small, 6f)
            inside(tall, small)
            assertEquals(Size(20f, 40f), tall.size)
        }
    }

    @Test fun graphProbeIsNullFarFromTheLine() {
        val cache = GraphCache()
        val inside = Offset(graph.x + graph.w / 2, graph.y + 10f)
        assertNull(cache.probe(graph, inside, CoreConfig.NOTE_TOUCH_DP))
        assertNull(cache.probe(graph.copy(w = 0f), inside, CoreConfig.NOTE_TOUCH_DP))
        // Zoomed in, the same finger covers less of the canvas.
        val beside = cache.at(0.0, 0.0) + Offset(0f, -15f)
        assertTrue(cache.probe(graph, beside, CoreConfig.NOTE_TOUCH_DP) != null)
        assertNull(cache.probe(graph, beside, CoreConfig.NOTE_TOUCH_DP / CoreConfig.NOTE_MAX_ZOOM))
    }
}

class NoteEditorTest {
    private val dir = kotlin.io.path.createTempDirectory("notes").toFile()
    private val store = app.belajaryuk.android.data.NoteStore(dir)
    private var clock = 100L
    private fun text(id: String, text: String, at: Long) = Block(id, BlockKind.TEXT, 0f, 0f, 10f, 10f, text, updatedAt = at)

    @Test fun aNewNoteIsWrittenOnlyAfterAnEdit() {
        val editor = NoteEditor(store, "n", ownerId = "u1") { clock }
        assertTrue(editor.flush())
        assertNull(store.get("n"))
        editor.change(editor.note.put(text("a", "hi", 0), clock))
        assertTrue(editor.flush())
        assertEquals("u1", store.get("n")?.ownerId)
        assertEquals(listOf("hi"), store.get("n")?.note?.blocks?.map { it.text })
    }

    @Test fun aChangeOnDiskIsMergedNotOverwritten() {
        store.save(app.belajaryuk.core.Note("n", "", 1, listOf(text("a", "one", 1))), null)
        val editor = NoteEditor(store, "n", ownerId = "u1") { clock }
        editor.change(editor.note.put(text("a", "mine", 0), clock))
        // The sync brings in a block from another device while the note is open.
        val disk = store.get("n")!!.note
        store.save(disk.copy(blocks = disk.blocks + text("b", "theirs", 50)), null, dirty = false)
        assertTrue(editor.flush())
        val saved = store.get("n")!!
        assertEquals(setOf("mine", "theirs"), saved.note.blocks.map { it.text }.toSet())
        assertNull(saved.ownerId) // the stored owner is kept
        assertTrue(saved.dirty)
    }

    @Test fun undoCommitsThePendingEditFirst() {
        val editor = NoteEditor(store, "n", ownerId = null) { clock }
        editor.change(editor.note.put(text("a", "x", 0), clock))
        assertTrue(editor.canUndo)
        editor.undo()
        assertTrue(editor.note.blocks.single().deleted)
        assertTrue(editor.canRedo)
        editor.redo()
        assertEquals("x", editor.note.blocks.single { !it.deleted }.text)
    }

    @Test fun anEmptyNewNoteIsNeverWritten() {
        val editor = NoteEditor(store, "n", ownerId = null) { clock }
        editor.change(editor.note.put(text("a", "", 0), clock))
        assertTrue(editor.flush())
        assertNull(store.get("n"))
        editor.change(editor.note.remove("a", clock))
        assertTrue(editor.flush())
        assertNull(store.get("n"))
    }

    @Test fun ownSaveIsNotTakenForAnOutsideChange() {
        val editor = NoteEditor(store, "n", ownerId = null) { clock }
        val line = Block("s", BlockKind.STROKE, 287.3456f, 12.0001f, 10.5f, 3.25f, points = listOf(0.1f, 0.2f, 10.33f, 3.1f), updatedAt = 0)
        editor.change(editor.note.put(line, clock))
        editor.commit()
        assertTrue(editor.flush())
        editor.reload()
        assertTrue(editor.canUndo)
    }

    @Test fun graphRangeReadsTheFieldsAndKeepsY() {
        assertEquals(listOf(-5f, 5f, 0f, 0f), graphRangeFrom("-5", "5", emptyList()))
        assertEquals(listOf(0.5f, 2f, 0f, 0f), graphRangeFrom("0,5", "2", emptyList()))
        assertEquals(listOf(-5f, 5f, -3f, 3f), graphRangeFrom("-5", "5", listOf(-1f, 1f, -3f, 3f)))
    }

    @Test fun graphRangeRefusesWhatIsNotARange() {
        assertEquals(emptyList(), graphRangeFrom("3", "3", emptyList()))
        assertEquals(emptyList(), graphRangeFrom("5", "1", emptyList()))
        assertEquals(emptyList(), graphRangeFrom("", "5", emptyList()))
        assertEquals(emptyList(), graphRangeFrom("a", "5", emptyList()))
    }
}
