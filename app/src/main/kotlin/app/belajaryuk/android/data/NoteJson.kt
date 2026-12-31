package app.belajaryuk.android.data

import app.belajaryuk.core.Block
import app.belajaryuk.core.BlockKind
import app.belajaryuk.core.Note
import app.belajaryuk.core.Scan
import app.belajaryuk.core.ScanGraph
import app.belajaryuk.core.ScanItem
import app.belajaryuk.core.ScanTopic
import app.belajaryuk.core.isNoteId
import org.json.JSONArray
import org.json.JSONObject

/** The note JSON used on disk and on the wire. Decoding never throws: broken data gives null. */
object NoteJson {
    /** A block with a NaN or infinite number is left out: org.json would throw. */
    fun encode(note: Note): JSONObject = JSONObject()
        .put("id", note.id)
        .put("title", note.title)
        .put("updatedAt", note.updatedAt)
        .put("deleted", note.deleted)
        .put("blocks", JSONArray().also { array -> note.blocks.filter(::isFinite).forEach { array.put(block(it)) } })

    /** A repeated block id keeps the first block. A block of a kind this version does not know is left out. */
    fun decode(json: JSONObject): Note? = runCatching {
        Note(
            id = id(typed(json, "id")),
            title = typed(json, "title"),
            updatedAt = typed<Number>(json, "updatedAt").toLong(),
            blocks = objects(json.getJSONArray("blocks")).filter(::isKnownKind).map(::decodeBlock).distinctBy { it.id },
            deleted = flag(json, "deleted"),
        )
    }.getOrNull()

    fun decodeScan(json: JSONObject): Scan? = runCatching {
        Scan(
            typed(json, "title"),
            objects(json.getJSONArray("topics")).map { topic ->
                ScanTopic(
                    typed(topic, "name"),
                    objects(topic.getJSONArray("items")).map { ScanItem(typed(it, "text"), box(it), graph(it)) },
                )
            },
        )
    }.getOrNull()

    private fun block(b: Block): JSONObject = JSONObject()
        .put("id", b.id)
        .put("kind", b.kind.name.lowercase())
        .put("x", b.x.toDouble())
        .put("y", b.y.toDouble())
        .put("w", b.w.toDouble())
        .put("h", b.h.toDouble())
        .put("text", b.text)
        .put("image", b.image ?: JSONObject.NULL)
        .put("points", JSONArray().also { array -> b.points.forEach { array.put(it.toDouble()) } })
        .put("updatedAt", b.updatedAt)
        .put("deleted", b.deleted)

    // A kind that is not a string is not "unknown": decodeBlock rejects it, as it always has.
    private fun isKnownKind(o: JSONObject): Boolean {
        val kind = o.opt("kind")
        return kind !is String || BlockKind.entries.any { it.name.lowercase() == kind }
    }

    private fun decodeBlock(o: JSONObject): Block {
        val kind: String = typed(o, "kind")
        val points = if (o.has("points")) numbers(o.getJSONArray("points")) else emptyList()
        require(points.size % 2 == 0)
        return Block(
            id = id(typed(o, "id")),
            kind = BlockKind.entries.first { it.name.lowercase() == kind },
            x = finite(o.get("x")),
            y = finite(o.get("y")),
            w = finite(o.get("w")),
            h = finite(o.get("h")),
            text = if (o.has("text")) typed(o, "text") else "",
            image = if (o.isNull("image")) null else id(typed(o, "image")),
            points = points,
            updatedAt = typed<Number>(o, "updatedAt").toLong(),
            deleted = flag(o, "deleted"),
        )
    }

    private fun box(item: JSONObject): List<Float>? {
        if (item.isNull("box")) return null
        val box = numbers(item.getJSONArray("box"))
        require(box.size == 4)
        val (x, y, w, h) = box
        require(x >= 0 && y >= 0 && w > 0 && h > 0 && x + w <= MAX_EDGE && y + h <= MAX_EDGE)
        return box
    }

    /** A graph that is broken is no graph: the item and the scan are still read. */
    private fun graph(item: JSONObject): ScanGraph? = runCatching {
        val o = item.getJSONObject("graph")
        val functions = o.getJSONArray("functions").let { a -> (0 until a.length()).map { a.get(it) as String } }
        ScanGraph(functions, range(o))
    }.getOrNull()

    private fun range(graph: JSONObject): List<Float>? = runCatching {
        numbers(graph.getJSONArray("range")).takeIf { it.size == 2 && it[0] < it[1] }
    }.getOrNull()

    private const val MAX_EDGE = 1.0001f // 1, plus what float addition may add

    private fun isFinite(b: Block) = (listOf(b.x, b.y, b.w, b.h) + b.points).all { it.isFinite() }

    private fun id(value: String): String = value.also { require(isNoteId(it)) }

    private fun flag(o: JSONObject, key: String): Boolean = if (o.has(key)) typed(o, key) else false

    private fun finite(value: Any?): Float = (value as Number).toFloat().also { require(it.isFinite()) }

    private fun numbers(array: JSONArray): List<Float> = (0 until array.length()).map { finite(array.get(it)) }

    private fun objects(array: JSONArray): List<JSONObject> = (0 until array.length()).map { array.getJSONObject(it) }
}
