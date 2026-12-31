package app.belajaryuk.android.data

import app.belajaryuk.core.Block
import app.belajaryuk.core.BlockKind
import app.belajaryuk.core.Note
import app.belajaryuk.core.Scan
import app.belajaryuk.core.ScanGraph
import app.belajaryuk.core.ScanItem
import app.belajaryuk.core.ScanTopic
import org.json.JSONObject
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class NoteJsonTest {
    private val note = Note(
        "n-1",
        "Title",
        1_700_000_000_000,
        listOf(
            Block("a", BlockKind.TEXT, 1.5f, -2f, 200f, 80f, text = "hi", updatedAt = 5),
            Block("b", BlockKind.IMAGE, 0f, 0f, 10f, 10f, image = "img-1", updatedAt = 6, deleted = true),
            Block("c", BlockKind.STROKE, 0f, 0f, 10f, 10f, points = listOf(0f, 0f, 3.25f, 4f), updatedAt = 7),
        ),
        deleted = true,
    )

    private fun decode(text: String): Note? = NoteJson.decode(JSONObject(text))

    @Test fun roundTripThroughText() {
        assertEquals(note, decode(NoteJson.encode(note).toString()))
    }

    @Test fun wireShapeFollowsTheContract() {
        val first = NoteJson.encode(note).getJSONArray("blocks").getJSONObject(0)
        assertEquals("text", first.get("kind"))
        assertTrue(first.has("image") && first.isNull("image"))
        assertEquals(0, first.getJSONArray("points").length())
    }

    @Test fun nonFiniteBlockIsLeftOutInsteadOfThrowing() {
        val bad = note.blocks[0].copy(id = "nan", x = Float.NaN)
        val badPoints = note.blocks[2].copy(id = "inf", points = listOf(Float.POSITIVE_INFINITY, 0f))
        assertEquals(note, NoteJson.decode(NoteJson.encode(note.copy(blocks = note.blocks + bad + badPoints))))
    }

    @Test fun brokenNotesGiveNull() {
        val good = NoteJson.encode(note).toString()
        assertNotNull(decode(good))
        listOf(
            "{}",
            good.replace("\"n-1\"", "\"../n\""),
            good.replace("\"a\"", "\"a/b\""),
            good.replace("img-1", ".."),
            good.replace("\"text\",", "5,"),
            good.replace("\"Title\"", "3"),
            good.replace("3.25,", ""),
            good.replace("3.25", "\"3\""),
            good.replace("3.25", "1e99"),
            good.replace("\"blocks\":[", "\"blocks\":[1,"),
        ).forEach {
            assertTrue(it != good, "replacement did not apply: $it")
            assertNull(decode(it), it)
        }
    }

    @Test fun `graph block round trips`() {
        val graph = Block("g", BlockKind.GRAPH, 0f, 0f, 280f, 220f, text = "x^2", points = listOf(-5f, 5f, 0f, 10f), updatedAt = 8)
        val withGraph = note.copy(blocks = note.blocks + graph)
        val json = NoteJson.encode(withGraph)
        assertEquals("graph", json.getJSONArray("blocks").getJSONObject(3).get("kind"))
        assertEquals(withGraph, NoteJson.decode(json))
    }

    @Test fun `unknown block kind is skipped`() {
        val text = """{"id":"n-1","title":"T","updatedAt":1,"blocks":[
            {"id":"h","kind":"hologram","x":0,"y":0,"w":1,"h":1,"updatedAt":1},
            {"id":"a","kind":"text","x":0,"y":0,"w":1,"h":1,"text":"hi","updatedAt":1}]}"""
        assertEquals(listOf("a"), decode(text)?.blocks?.map { it.id })
    }

    @Test fun repeatedBlockIdKeepsTheFirst() {
        val doubled = note.copy(blocks = listOf(note.blocks[0], note.blocks[0].copy(text = "again")))
        assertEquals(listOf("hi"), NoteJson.decode(NoteJson.encode(doubled))?.blocks?.map { it.text })
    }

    private fun scan(text: String): Scan? = NoteJson.decodeScan(JSONObject(text))

    private fun withBox(box: String) = """{"title":"T","topics":[{"name":"A","items":[{"text":"x","box":$box}]}]}"""

    @Test fun scanDecodes() {
        assertEquals(
            Scan("T", listOf(ScanTopic("A", listOf(ScanItem("x", listOf(0f, 0.5f, 1f, 0.5f)))))),
            scan(withBox("[0,0.5,1,0.5]")),
        )
        assertEquals(Scan("T", listOf(ScanTopic("A", listOf(ScanItem("x", null))))), scan(withBox("null")))
        assertEquals(Scan("T", emptyList()), scan("""{"title":"T","topics":[]}"""))
    }

    @Test fun brokenScansGiveNull() {
        listOf(
            "{}",
            """{"title":"T","topics":{}}""",
            """{"title":"T","topics":[{"items":[]}]}""",
            """{"title":"T","topics":[{"name":"A","items":[1]}]}""",
            withBox("[0,0,1]"),
            withBox("[0,0,0,1]"),
            withBox("[-0.1,0,0.5,0.5]"),
            withBox("[0.6,0,0.5,0.5]"),
            withBox("[0,0.6,0.5,0.5]"),
            withBox("[0,0,\"1\",1]"),
            withBox("\"all\""),
        ).forEach { assertNull(scan(it), it) }
    }

    private fun withGraph(graph: String) =
        """{"title":"T","topics":[{"name":"A","items":[{"text":"x","graph":$graph}]}]}"""

    private fun graphOf(text: String) = scan(text)?.topics?.single()?.items?.single()?.graph

    @Test fun decodeScanReadsGraph() {
        assertEquals(ScanGraph(listOf("x^2"), listOf(-5f, 5f)), graphOf(withGraph("""{"functions":["x^2"],"range":[-5,5]}""")))
        assertEquals(ScanGraph(listOf("x"), null), graphOf(withGraph("""{"functions":["x"],"range":null}""")))
        assertEquals(ScanGraph(listOf("x"), null), graphOf(withGraph("""{"functions":["x"]}""")))
        assertNull(graphOf(withGraph("null")))
    }

    @Test fun decodeScanIgnoresABrokenGraph() {
        listOf("""{"functions":"x"}""", """{"functions":[1]}""", """{}""", "5").forEach {
            assertNotNull(scan(withGraph(it)), it)
            assertNull(graphOf(withGraph(it)), it)
        }
    }

    @Test fun decodeScanRangeWithMinNotBelowMaxBecomesNull() {
        listOf("[5,5]", "[5,-5]", "[1]", "[0,\"1\"]", "\"x\"").forEach {
            assertEquals(ScanGraph(listOf("x"), null), graphOf(withGraph("""{"functions":["x"],"range":$it}""")), it)
        }
    }
}
