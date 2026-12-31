package app.belajaryuk.core

/**
 * [TOPIC] is the frame of one topic; its [Block.text] is the topic name.
 * [GRAPH] draws functions of x: [Block.text] holds one formula per line, [Block.points] is empty or
 * `[xMin, xMax, yMin, yMax]`.
 */
enum class BlockKind { TEXT, STICKY, IMAGE, STROKE, TOPIC, GRAPH }

/** One thing on the canvas. [points] is x0,y0,x1,y1,... relative to [x],[y]. */
data class Block(
    val id: String,
    val kind: BlockKind,
    val x: Float,
    val y: Float,
    val w: Float,
    val h: Float,
    val text: String = "",
    val image: String? = null,
    val points: List<Float> = emptyList(),
    val updatedAt: Long,
    val deleted: Boolean = false,
)

/**
 * The order of [blocks] is the drawing order. A removed block stays as a tombstone.
 * [updatedAt] stamps [title] and [deleted] only: a block edit must not undo a rename made elsewhere.
 */
data class Note(
    val id: String,
    val title: String,
    val updatedAt: Long,
    val blocks: List<Block>,
    val deleted: Boolean = false,
)

private val NOTE_ID = Regex("[A-Za-z0-9-]{1,64}")

/** Note, block and image ids become file names, so nothing else is accepted. */
fun isNoteId(id: String): Boolean = NOTE_ID.matches(id)

/** The newer side wins; on a tie the deleted one, then [remote]. The server applies the same rules. */
fun mergeNote(local: Note, remote: Note): Note {
    val theirs = remote.blocks.associateBy { it.id }
    val ours = local.blocks.mapTo(HashSet()) { it.id }
    val blocks = local.blocks.map { mine ->
        val other = theirs[mine.id]
        if (other != null && remoteWins(mine.updatedAt, mine.deleted, other.updatedAt, other.deleted)) other else mine
    } + remote.blocks.filter { it.id !in ours }
    val head = if (remoteWins(local.updatedAt, local.deleted, remote.updatedAt, remote.deleted)) remote else local
    return local.copy(
        title = head.title,
        deleted = head.deleted,
        updatedAt = maxOf(local.updatedAt, remote.updatedAt),
        blocks = blocks,
    )
}

private fun remoteWins(localAt: Long, localDeleted: Boolean, remoteAt: Long, remoteDeleted: Boolean): Boolean =
    if (remoteAt != localAt) remoteAt > localAt else remoteDeleted || !localDeleted

/** [now], or just past [previous] if another device's clock ran ahead, so that this edit still wins. */
private fun stamp(now: Long, previous: Long): Long = maxOf(now, previous + 1)

/** Replaces the block with the same id, or adds it on top. */
fun Note.put(block: Block, now: Long): Note {
    val old = blocks.firstOrNull { it.id == block.id }
        ?: return copy(blocks = blocks + block.copy(updatedAt = now))
    val new = block.copy(updatedAt = stamp(now, old.updatedAt))
    return copy(blocks = blocks.map { if (it.id == block.id) new else it })
}

fun Note.remove(blockId: String, now: Long): Note =
    copy(blocks = blocks.map { if (it.id == blockId) it.copy(deleted = true, updatedAt = stamp(now, it.updatedAt)) else it })

/** Undo and redo for one open note. They are new edits, so that sync carries them. */
class NoteHistory(initial: Note) {
    var current: Note = initial
        private set
    private val past = ArrayDeque<Note>()
    private val future = ArrayDeque<Note>()

    val canUndo: Boolean get() = past.isNotEmpty()
    val canRedo: Boolean get() = future.isNotEmpty()

    fun apply(next: Note) {
        if (next == current) return
        past.addLast(current)
        if (past.size > CoreConfig.NOTE_UNDO_LIMIT) past.removeFirst()
        future.clear()
        current = next
    }

    fun undo(now: Long): Note = step(past, future, now)

    fun redo(now: Long): Note = step(future, past, now)

    private fun step(from: ArrayDeque<Note>, to: ArrayDeque<Note>, now: Long): Note {
        val target = from.removeLastOrNull() ?: return current
        to.addLast(current)
        current = restore(target, now)
        return current
    }

    /** [target]'s content as an edit of [current]: only what differs is stamped, and no block is dropped. */
    private fun restore(target: Note, now: Long): Note {
        val wanted = target.blocks.associateBy { it.id }
        val present = current.blocks.mapTo(HashSet()) { it.id }
        val blocks = current.blocks.map { block ->
            val old = wanted[block.id]
            when {
                old == null -> if (block.deleted) block else block.copy(deleted = true, updatedAt = stamp(now, block.updatedAt))
                old.copy(updatedAt = block.updatedAt) == block -> block
                else -> old.copy(updatedAt = stamp(now, block.updatedAt))
            }
        } + target.blocks.filter { it.id !in present }.map { it.copy(updatedAt = stamp(now, it.updatedAt)) }
        val sameHead = target.title == current.title && target.deleted == current.deleted
        return target.copy(blocks = blocks, updatedAt = if (sameHead) current.updatedAt else stamp(now, current.updatedAt))
    }
}

/** Formulas the model read as functions of x, and the x range it saw, `[xMin, xMax]`, if any. */
data class ScanGraph(val functions: List<String>, val range: List<Float>?)

/** [box] is x,y,w,h in 0..1 of the photo, set for a picture to be cut out of it. A [graph] is drawn instead of cutting [box]. */
data class ScanItem(val text: String, val box: List<Float>?, val graph: ScanGraph? = null)

data class ScanTopic(val name: String, val items: List<ScanItem>)

/** What the model read from a photo of a board. */
data class Scan(val title: String, val topics: List<ScanTopic>)

/** One column per topic. [imageFor] cuts the picture in a box and returns its id, or null if it cannot. */
fun noteFromScan(
    scan: Scan,
    noteId: String,
    now: Long,
    newId: () -> String,
    imageFor: (List<Float>) -> String?,
): Note {
    val width = CoreConfig.NOTE_TOPIC_WIDTH - 2 * CoreConfig.NOTE_PADDING
    val blocks = scan.topics.flatMapIndexed { column, topic ->
        val left = column * (CoreConfig.NOTE_TOPIC_WIDTH + CoreConfig.NOTE_TOPIC_GAP)
        val items = mutableListOf<Block>()
        var top = CoreConfig.NOTE_TOPIC_HEADER

        fun add(kind: BlockKind, height: Float, text: String = "", image: String? = null, points: List<Float> = emptyList()) {
            items += Block(newId(), kind, left + CoreConfig.NOTE_PADDING, top, width, height, text, image, points, now)
            top += height + CoreConfig.NOTE_ITEM_GAP
        }
        for (item in topic.items) {
            if (item.text.isNotBlank()) add(BlockKind.TEXT, textHeight(item.text), text = item.text)
            if (item.graph != null) {
                // The photo's box is ignored: a graph is drawn, not cut out.
                val (accepted, rejected) = item.graph.functions.map { it.trim() }.filter { it.isNotEmpty() }
                    .partition { graphFunction(it) != null }
                if (accepted.isNotEmpty()) {
                    val range = item.graph.range?.takeIf { it.size == 2 && it[0] < it[1] }?.let { it + listOf(0f, 0f) }.orEmpty()
                    add(BlockKind.GRAPH, CoreConfig.NOTE_GRAPH_HEIGHT, accepted.take(CoreConfig.NOTE_GRAPH_MAX_LINES).joinToString("\n"), points = range)
                }
                // A rejected formula stays visible as text instead of vanishing.
                if (rejected.isNotEmpty()) rejected.joinToString("\n").let { add(BlockKind.TEXT, textHeight(it), it) }
                continue
            }
            val box = item.box ?: continue
            val image = imageFor(box) ?: continue
            // shortcut: the box is relative to the photo, whose shape is unknown here, so a square one is assumed;
            // pass the photo's aspect if pictures come out with wide margins.
            val height = (width * box[3] / box[2]).coerceIn(CoreConfig.NOTE_ITEM_MIN_HEIGHT, 2 * width)
            add(BlockKind.IMAGE, height, image = image)
        }
        val frame = Block(newId(), BlockKind.TOPIC, left, 0f, CoreConfig.NOTE_TOPIC_WIDTH, top + CoreConfig.NOTE_PADDING, topic.name, updatedAt = now)
        listOf(frame) + items
    }
    return Note(noteId, scan.title, now, blocks)
}

// shortcut: lines are estimated from the character count; the canvas can measure the text if blocks clip.
private fun textHeight(text: String): Float {
    val lines = text.split('\n').sumOf {
        if (latexLine(it) != null) CoreConfig.NOTE_MATH_LINES else maxOf(1, (it.length + CoreConfig.NOTE_LINE_CHARS - 1) / CoreConfig.NOTE_LINE_CHARS)
    }
    return maxOf(CoreConfig.NOTE_ITEM_MIN_HEIGHT, lines * CoreConfig.NOTE_LINE_HEIGHT + 2 * CoreConfig.NOTE_PADDING)
}
