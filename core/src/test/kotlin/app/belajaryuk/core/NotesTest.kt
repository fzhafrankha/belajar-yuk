package app.belajaryuk.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class NotesTest {
    private fun block(id: String, at: Long, text: String = id, deleted: Boolean = false) =
        Block(id, BlockKind.TEXT, 0f, 0f, 10f, 10f, text = text, updatedAt = at, deleted = deleted)

    private fun note(vararg blocks: Block, title: String = "t", at: Long = 1, deleted: Boolean = false) =
        Note("n", title, at, blocks.toList(), deleted)

    @Test fun newerBlockWinsFromEitherSide() {
        val old = note(block("a", 1, "old"))
        val new = note(block("a", 2, "new"))
        assertEquals("new", mergeNote(old, new).blocks.single().text)
        assertEquals("new", mergeNote(new, old).blocks.single().text)
    }

    @Test fun equalTimeTakesDeletedThenRemote() {
        val live = note(block("a", 5, "live"))
        val other = note(block("a", 5, "other"))
        val gone = note(block("a", 5, "gone", deleted = true))
        assertEquals("other", mergeNote(live, other).blocks.single().text)
        assertTrue(mergeNote(gone, live).blocks.single().deleted)
        assertTrue(mergeNote(live, gone).blocks.single().deleted)
        val gone2 = note(block("a", 5, "gone2", deleted = true))
        assertEquals("gone2", mergeNote(gone, gone2).blocks.single().text)
    }

    @Test fun `graph block merges like any block`() {
        fun graph(at: Long, text: String, deleted: Boolean = false) =
            Block("g", BlockKind.GRAPH, 0f, 0f, 280f, 220f, text = text, points = listOf(-5f, 5f, 0f, 10f), updatedAt = at, deleted = deleted)
        assertEquals("x^2", mergeNote(note(graph(1, "x")), note(graph(2, "x^2"))).blocks.single().text)
        assertEquals("x^2", mergeNote(note(graph(2, "x^2")), note(graph(1, "x"))).blocks.single().text)
        assertTrue(mergeNote(note(graph(3, "x", deleted = true)), note(graph(3, "x^2"))).blocks.single().deleted)
        assertTrue(mergeNote(note(graph(3, "x^2")), note(graph(3, "x", deleted = true))).blocks.single().deleted)
    }

    @Test fun tombstoneDoesNotComeBack() {
        val before = note(block("a", 1))
        val removed = before.remove("a", 2)
        assertTrue(mergeNote(before, removed).blocks.single().deleted)
        assertTrue(mergeNote(removed, before).blocks.single().deleted)
    }

    @Test fun oneSidedBlocksAreKeptInOrder() {
        val merged = mergeNote(note(block("z", 1), block("b", 1)), note(block("a", 1), block("b", 1)))
        assertEquals(listOf("z", "b", "a"), merged.blocks.map { it.id })
    }

    @Test fun headerFollowsNoteTimeWithTheSameTieRule() {
        assertEquals("new", mergeNote(note(title = "new", at = 3), note(title = "old", at = 2)).title)
        assertEquals("remote", mergeNote(note(title = "local", at = 2), note(title = "remote", at = 2)).title)
        assertTrue(mergeNote(note(at = 2, deleted = true), note(at = 2)).deleted)
        assertEquals(3L, mergeNote(note(at = 3), note(at = 2)).updatedAt)
        assertEquals(3L, mergeNote(note(at = 2), note(at = 3)).updatedAt)
    }

    @Test fun putReplacesInPlaceOrAppendsAndKeepsNoteTime() {
        val n = note(block("a", 1), block("b", 1)).put(block("a", 0, "edited"), 7).put(block("c", 0), 8)
        assertEquals(listOf("a", "b", "c"), n.blocks.map { it.id })
        assertEquals("edited", n.blocks[0].text)
        assertEquals(listOf(7L, 1L, 8L), n.blocks.map { it.updatedAt })
        assertEquals(1L, n.updatedAt)
    }

    @Test fun editsBeatABlockStampedByAFasterClock() {
        val n = note(block("a", 100))
        assertEquals(101L, n.put(block("a", 0, "x"), 50).blocks[0].updatedAt)
        assertEquals(101L, n.remove("a", 50).blocks[0].updatedAt)
    }

    @Test fun removeLeavesATombstoneAndIgnoresUnknownIds() {
        val n = note(block("a", 1))
        assertEquals(listOf(block("a", 4, deleted = true)), n.remove("a", 4).blocks)
        assertEquals(n, n.remove("nope", 4))
    }

    @Test fun undoAndRedoStampOnlyChangedBlocks() {
        val history = NoteHistory(note(block("a", 1, "one"), block("keep", 1)))
        assertFalse(history.canUndo)
        history.apply(history.current.put(block("a", 0, "two"), 10))
        val undone = history.undo(20)
        assertEquals(listOf(block("a", 20, "one"), block("keep", 1)), undone.blocks)
        assertTrue(history.canRedo)
        assertEquals(listOf(block("a", 30, "two"), block("keep", 1)), history.redo(30).blocks)
        assertFalse(history.canRedo)
        assertTrue(history.canUndo)
    }

    @Test fun undoingAnAddLeavesATombstoneAndRedoRevivesIt() {
        val history = NoteHistory(note())
        history.apply(history.current.put(block("a", 0), 10))
        assertEquals(listOf(block("a", 20, deleted = true)), history.undo(20).blocks)
        assertEquals(listOf(block("a", 30)), history.redo(30).blocks)
    }

    @Test fun undoingATitleChangeStampsTheNote() {
        val history = NoteHistory(note(title = "a", at = 1))
        history.apply(history.current.copy(title = "b", updatedAt = 5))
        val undone = history.undo(9)
        assertEquals("a", undone.title)
        assertEquals(9L, undone.updatedAt)
    }

    @Test fun emptyStacksAndNewEdits() {
        val start = note(block("a", 1))
        val history = NoteHistory(start)
        assertEquals(start, history.undo(5))
        assertEquals(start, history.redo(5))
        history.apply(start.put(block("b", 0), 2))
        history.undo(3)
        history.apply(history.current.put(block("c", 0), 4))
        assertFalse(history.canRedo)
    }

    @Test fun undoIsBounded() {
        val history = NoteHistory(note())
        repeat(CoreConfig.NOTE_UNDO_LIMIT + 5) { history.apply(history.current.put(block("b$it", 0), it + 1L)) }
        var steps = 0
        while (history.canUndo) { history.undo(1000L + steps); steps++ }
        assertEquals(CoreConfig.NOTE_UNDO_LIMIT, steps)
    }

    @Test fun ids() {
        assertTrue(isNoteId("Ab-9"))
        assertTrue(isNoteId("a".repeat(64)))
        listOf("", "a".repeat(65), "..", "../x", "a/b", "a.b", "a\n").forEach { assertFalse(isNoteId(it), it) }
    }

    private fun scan(vararg topics: ScanTopic) = Scan("Board", topics.toList())

    private fun build(scan: Scan, imageFor: (List<Float>) -> String? = { "img" }): Note {
        var next = 0
        return noteFromScan(scan, "n1", 42, { "id${next++}" }, imageFor)
    }

    private fun overlaps(a: Block, b: Block) = a.x < b.x + b.w && b.x < a.x + a.w && a.y < b.y + b.h && b.y < a.y + a.h

    @Test fun scanColumnsDoNotOverlapAndHoldTheirItems() {
        val long = "word ".repeat(100)
        val note = build(
            scan(
                ScanTopic("A", listOf(ScanItem(long, null), ScanItem("diagram", listOf(0f, 0f, 0.1f, 1f)))),
                ScanTopic("Empty", emptyList()),
                ScanTopic("C", listOf(ScanItem("x", null))),
            ),
        )
        assertEquals("n1", note.id)
        assertEquals("Board", note.title)
        assertEquals(42L, note.updatedAt)
        assertTrue(note.blocks.all { it.updatedAt == 42L })
        assertEquals(note.blocks.size, note.blocks.map { it.id }.distinct().size)
        val frames = note.blocks.filter { it.kind == BlockKind.TOPIC }
        assertEquals(listOf("A", "Empty", "C"), frames.map { it.text })
        frames.forEachIndexed { i, a -> frames.drop(i + 1).forEach { assertFalse(overlaps(a, it)) } }
        val items = note.blocks.filter { it.kind != BlockKind.TOPIC }
        assertEquals(listOf(BlockKind.TEXT, BlockKind.TEXT, BlockKind.IMAGE, BlockKind.TEXT), items.map { it.kind })
        items.forEachIndexed { i, a -> items.drop(i + 1).forEach { assertFalse(overlaps(a, it)) } }
        items.forEach { item ->
            val frame = frames.single { overlaps(it, item) }
            assertTrue(item.x >= frame.x && item.x + item.w <= frame.x + frame.w && item.y + item.h <= frame.y + frame.h)
            // Frames are drawn first, so they stay under their items.
            assertTrue(note.blocks.indexOf(frame) < note.blocks.indexOf(item))
        }
    }

    @Test fun scanWithoutAnImageKeepsTheTextOnly() {
        val boxes = mutableListOf<List<Float>>()
        val box = listOf(0f, 0f, 0.5f, 0.5f)
        val note = build(scan(ScanTopic("A", listOf(ScanItem("caption", box), ScanItem("", box), ScanItem(" ", null))))) {
            boxes += it
            null
        }
        assertEquals(listOf(BlockKind.TOPIC, BlockKind.TEXT), note.blocks.map { it.kind })
        assertEquals(listOf(box, box), boxes)
    }

    @Test fun scanImageBlockCarriesTheId() {
        val note = build(scan(ScanTopic("A", listOf(ScanItem("", listOf(0f, 0f, 0.5f, 0.25f))))))
        assertEquals("img", note.blocks.single { it.kind == BlockKind.IMAGE }.image)
    }

    @Test fun emptyScanGivesAnEmptyNote() {
        assertTrue(build(scan()).blocks.isEmpty())
    }

    private fun graphScan(vararg functions: String, range: List<Float>? = null, text: String = "") =
        scan(ScanTopic("A", listOf(ScanItem(text, null, ScanGraph(functions.toList(), range)))))

    @Test fun scanGraphBecomesAGraphBlock() {
        var cuts = 0
        val note = build(graphScan("x^2-4", range = listOf(-5f, 5f), text = "parabola")) { cuts++; "img" }
        val frame = note.blocks.single { it.kind == BlockKind.TOPIC }
        val graph = note.blocks.single { it.kind == BlockKind.GRAPH }
        assertEquals("x^2-4", graph.text)
        assertEquals(listOf(-5f, 5f, 0f, 0f), graph.points)
        assertEquals(CoreConfig.NOTE_GRAPH_HEIGHT, graph.h)
        assertEquals(frame.w - 2 * CoreConfig.NOTE_PADDING, graph.w)
        assertTrue(graph.x >= frame.x && graph.x + graph.w <= frame.x + frame.w && graph.y + graph.h <= frame.y + frame.h)
        assertEquals(listOf(BlockKind.TOPIC, BlockKind.TEXT, BlockKind.GRAPH), note.blocks.map { it.kind })
        assertEquals(0, cuts)
    }

    @Test fun graphItemIgnoresItsBox() {
        var cuts = 0
        val item = ScanItem("", listOf(0f, 0f, 0.5f, 0.5f), ScanGraph(listOf("x"), null))
        val note = build(scan(ScanTopic("A", listOf(item)))) { cuts++; "img" }
        assertEquals(0, cuts)
        assertTrue(note.blocks.single { it.kind == BlockKind.GRAPH }.points.isEmpty())
        assertTrue(note.blocks.none { it.kind == BlockKind.IMAGE })
    }

    @Test fun rejectedFormulasNeverMakeAnEmptyGraph() {
        val note = build(graphScan("foo(x)", "x^2; drop"))
        assertTrue(note.blocks.none { it.kind == BlockKind.GRAPH })
        assertEquals("foo(x)\nx^2; drop", note.blocks.single { it.kind == BlockKind.TEXT }.text)
    }

    @Test fun validAndRejectedMix() {
        val note = build(graphScan("x^2", "foo(x)"))
        assertEquals(listOf(BlockKind.TOPIC, BlockKind.GRAPH, BlockKind.TEXT), note.blocks.map { it.kind })
        assertEquals("x^2", note.blocks.single { it.kind == BlockKind.GRAPH }.text)
        assertEquals("foo(x)", note.blocks.single { it.kind == BlockKind.TEXT }.text)
    }

    @Test fun onlyThreeFunctionsAreKept() {
        val note = build(graphScan("x", "2x", "3x", "4x", "5x"))
        assertEquals("x\n2x\n3x", note.blocks.single { it.kind == BlockKind.GRAPH }.text)
    }

    @Test fun anUnusableScanRangeGivesNoPoints() {
        val note = build(graphScan("x", range = listOf(5f, 5f)))
        assertTrue(note.blocks.single { it.kind == BlockKind.GRAPH }.points.isEmpty())
    }
}
