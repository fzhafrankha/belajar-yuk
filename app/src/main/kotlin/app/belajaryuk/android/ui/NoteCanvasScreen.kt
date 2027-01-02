package app.belajaryuk.android.ui

import android.graphics.BitmapFactory
import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.contextmenu.provider.LocalTextContextMenuDropdownProvider
import androidx.compose.foundation.text.contextmenu.provider.LocalTextContextMenuToolbarProvider
import androidx.compose.foundation.text.contextmenu.provider.TextContextMenuDataProvider
import androidx.compose.foundation.text.contextmenu.provider.TextContextMenuProvider
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalTextToolbar
import androidx.compose.ui.platform.TextToolbar
import androidx.compose.ui.platform.TextToolbarStatus
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LifecycleResumeEffect
import app.belajaryuk.android.R
import app.belajaryuk.android.data.NoteStore
import app.belajaryuk.android.data.StoredNote
import app.belajaryuk.android.data.noteStoreOf
import app.belajaryuk.core.Block
import app.belajaryuk.core.BlockKind
import app.belajaryuk.core.CoreConfig
import app.belajaryuk.core.Note
import app.belajaryuk.core.NoteHistory
import app.belajaryuk.core.isNoteId
import app.belajaryuk.core.mergeNote
import app.belajaryuk.core.put
import app.belajaryuk.core.remove
import app.belajaryuk.core.sampleSizeFor
import java.io.IOException
import java.util.UUID
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val TAG = "NoteCanvas"
private const val DEFAULT_GRAPH_TEXT = "x^2" // a new graph shows something to change
private const val TEXT_CACHE = 64 // measured texts kept, so panning a full note does not measure them again
internal const val CORNER_DP = 8f

/** Pan and zoom: a canvas point p shows at p * zoom * unit + (x, y), with unit the pixels per dp. */
internal data class Viewport(val x: Float = 0f, val y: Float = 0f, val zoom: Float = 1f) {
    fun toScreen(p: Offset, unit: Float) = Offset(p.x * zoom * unit + x, p.y * zoom * unit + y)

    fun toCanvas(p: Offset, unit: Float) = Offset((p.x - x) / (zoom * unit), (p.y - y) / (zoom * unit))

    /** Moves by [pan] pixels and zooms by [factor] about [centroid], which keeps the canvas point under it. */
    fun transform(centroid: Offset, pan: Offset, factor: Float): Viewport {
        val next = (zoom * factor).coerceIn(CoreConfig.NOTE_MIN_ZOOM, CoreConfig.NOTE_MAX_ZOOM)
        val f = next / zoom
        return Viewport(centroid.x + (x - centroid.x) * f + pan.x, centroid.y + (y - centroid.y) * f + pan.y, next)
    }
}

private val ViewportSaver = listSaver<Viewport, Float>({ listOf(it.x, it.y, it.zoom) }, { Viewport(it[0], it[1], it[2]) })

/** The topmost live block at [p]. A topic is hit only by its header; a thin block is hit within [touch] of its middle. */
internal fun hitBlock(blocks: List<Block>, p: Offset, touch: Float): Block? = blocks.lastOrNull { b ->
    if (b.deleted) return@lastOrNull false
    val rect = if (b.kind == BlockKind.TOPIC) {
        Rect(b.x, b.y, b.x + b.w, b.y + minOf(b.h, CoreConfig.NOTE_TOPIC_HEADER))
    } else {
        val padX = maxOf(0f, touch - b.w / 2)
        val padY = maxOf(0f, touch - b.h / 2)
        Rect(b.x - padX, b.y - padY, b.x + b.w + padX, b.y + b.h + padY)
    }
    rect.contains(p)
}

/** The resize handle sits on the bottom right corner. */
internal fun hitHandle(block: Block, p: Offset, touch: Float): Boolean = (p - Offset(block.x + block.w, block.y + block.h)).getDistance() <= touch

/** A drawn line as a block around it; null for a tap that drew nothing. */
internal fun strokeBlock(id: String, points: List<Offset>, now: Long): Block? {
    if (points.size < 2) return null
    val left = points.minOf { it.x }
    val top = points.minOf { it.y }
    val w = maxOf(1f, points.maxOf { it.x } - left)
    val h = maxOf(1f, points.maxOf { it.y } - top)
    return Block(id, BlockKind.STROKE, left, top, w, h, points = points.flatMap { listOf(it.x - left, it.y - top) }, updatedAt = now)
}

/**
 * The open note: what is shown, its undo history and what was last read from disk. Every write goes through [flush],
 * on the main thread, and first takes in what the sync wrote meanwhile, so nothing from another device is overwritten.
 */
internal class NoteEditor(private val store: NoteStore, noteId: String, ownerId: String?, private val clock: () -> Long = System::currentTimeMillis) {
    private val stored = store.get(noteId)
    private var owner = if (stored != null) stored.ownerId else ownerId
    private var onDisk: Note? = stored?.note

    var note by mutableStateOf(stored?.note ?: Note(noteId, "", clock(), emptyList()))
        private set
    private var history = NoteHistory(note)
    private var unsaved = false
    var saveFailed by mutableStateOf(false)
        private set

    val canUndo: Boolean get() = note != history.current || history.canUndo
    val canRedo: Boolean get() = note == history.current && history.canRedo

    fun now(): Long = clock()

    /** Shows [next]; it reaches the undo history at the next [commit]. */
    fun change(next: Note) {
        if (next == note) return
        note = next
        unsaved = true
    }

    /** Ends one step for undo: a finished gesture, or text that is no longer being typed. */
    fun commit() = history.apply(note)

    fun undo() {
        commit()
        change(history.undo(clock()))
    }

    fun redo() {
        commit()
        change(history.redo(clock()))
    }

    /** Takes in a write by someone else; edits not yet written are merged with it, and undo starts over. */
    fun reload() = takeIn(store.get(note.id))

    private fun takeIn(disk: StoredNote?) {
        disk ?: return
        owner = disk.ownerId
        if (disk.note == onDisk) return
        onDisk = disk.note
        note = if (unsaved) mergeNote(note, disk.note) else disk.note
        history = NoteHistory(note)
    }

    /** Writes what changed; false if it could not be written, and it then stays waiting. */
    fun flush(): Boolean {
        if (!unsaved) return true
        return try {
            // Read, merged and written under the store's lock, so a sync writing this note meanwhile is not lost.
            var written = false
            store.update(note.id) { disk ->
                takeIn(disk)
                // A new note left with nothing in it is never written, so it does not show in the list.
                val empty = onDisk == null && note.title.isBlank() && note.blocks.all { it.deleted || (it.kind == BlockKind.TEXT && it.text.isBlank()) }
                written = !empty
                if (empty) null else StoredNote(note, owner, dirty = true)
            }
            if (written) {
                onDisk = note
                unsaved = false
            }
            saveFailed = false
            true
        } catch (e: IOException) {
            Log.w(TAG, "Note not saved", e)
            saveFailed = true
            false
        }
    }
}

/** What one finger does, decided where it lands. */
private sealed interface Drag {
    data object Pan : Drag
    data object Draw : Drag
    data class Move(val block: Block) : Drag
    data class Resize(val block: Block) : Drag
}

/**
 * Inside the lock nothing may leave the app, so no text menu is ever shown: it offers other apps' text actions
 * (Translate, Search) and smart actions (open a link, call a number). Compose's newer menu reads the two
 * [TextContextMenuProvider] locals, the older one [LocalTextToolbar]; all three are replaced.
 */
private object NoTextMenu : TextContextMenuProvider {
    override suspend fun showTextContextMenu(dataProvider: TextContextMenuDataProvider) = Unit
}

private object NoTextToolbar : TextToolbar {
    override val status: TextToolbarStatus get() = TextToolbarStatus.Hidden

    override fun hide() = Unit

    override fun showMenu(
        rect: Rect,
        onCopyRequested: (() -> Unit)?,
        onPasteRequested: (() -> Unit)?,
        onCutRequested: (() -> Unit)?,
        onSelectAllRequested: (() -> Unit)?,
    ) = Unit
}

/** A free canvas of text, sticky notes, pictures and drawing. Edits are saved shortly after they stop, and when leaving. */
@Composable
fun NoteCanvasScreen(noteId: String, ownerId: String?, onBack: () -> Unit, inLock: Boolean = false) {
    val context = LocalContext.current
    if (!isNoteId(noteId)) {
        LaunchedEffect(Unit) { onBack() }
        return
    }
    val store = remember(context) { noteStoreOf(context) }
    val editor = remember(noteId) { NoteEditor(store, noteId, ownerId) }
    val note = editor.note
    // Deleted on another device while open.
    if (note.deleted) {
        LaunchedEffect(Unit) { onBack() }
        return
    }

    val scope = rememberCoroutineScope()
    // shortcut: the open note is read and parsed every second on the main thread; watch the file instead if big notes stutter.
    LifecycleResumeEffect(editor) {
        val poll = scope.launch {
            while (true) {
                editor.reload()
                delay(CoreConfig.SCREEN_REFRESH_MS)
            }
        }
        onPauseOrDispose { poll.cancel() }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { editor.flush() }
    DisposableEffect(editor) { onDispose { editor.flush() } }
    LaunchedEffect(note) {
        delay(CoreConfig.NOTE_SAVE_DELAY_MS)
        editor.flush()
    }

    val unit = LocalDensity.current.density
    val focus = LocalFocusManager.current
    var view by rememberSaveable(stateSaver = ViewportSaver) {
        mutableStateOf(Viewport(CoreConfig.NOTE_PADDING * unit, CoreConfig.NOTE_PADDING * unit))
    }
    var drawing by rememberSaveable { mutableStateOf(false) }
    var selected by remember { mutableStateOf<String?>(null) }
    var editing by remember { mutableStateOf<String?>(null) }
    // The block being moved or resized; written once, when the finger lifts.
    var preview by remember { mutableStateOf<Block?>(null) }
    val stroke = remember { mutableStateListOf<Offset>() }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    val graphs = remember { GraphCache() }
    // The tapped point of a graph; only shown, never saved.
    var probe by remember { mutableStateOf<GraphProbe?>(null) }
    // Cleared, not only hidden, so that undo does not bring an old mark back.
    LaunchedEffect(note) { if (probe?.onAny(note.blocks) == false) probe = null }

    fun update(id: String, edit: (Block) -> Block) {
        val block = editor.note.blocks.firstOrNull { it.id == id && !it.deleted } ?: return
        editor.change(editor.note.put(edit(block), editor.now()))
    }

    /** Leaves any text field; an empty text block is dropped. */
    fun endEdit() {
        focus.clearFocus()
        val id = editing
        editing = null
        val block = editor.note.blocks.firstOrNull { it.id == id && !it.deleted }
        if (block != null && block.kind == BlockKind.TEXT && block.text.isBlank()) {
            editor.change(editor.note.remove(block.id, editor.now()))
            if (selected == block.id) selected = null
        }
        editor.commit()
    }

    fun add(kind: BlockKind, w: Float, h: Float, text: String = "") {
        endEdit()
        drawing = false
        val center = view.toCanvas(Offset(canvasSize.width / 2f, canvasSize.height / 2f), unit)
        val block = Block(UUID.randomUUID().toString(), kind, center.x - w / 2, center.y - h / 2, w, h, text = text, updatedAt = 0)
        editor.change(editor.note.put(block, editor.now()))
        selected = block.id
        editing = block.id
    }

    fun tap(p: Offset) {
        val hit = hitBlock(editor.note.blocks, p, CoreConfig.NOTE_TOUCH_DP / view.zoom)
        endEdit()
        selected = hit?.id
        probe = hit?.takeIf { it.kind == BlockKind.GRAPH }?.let { graphs.probe(it, p, CoreConfig.NOTE_TOUCH_DP / view.zoom) }
        if (hit != null && hit.kind != BlockKind.IMAGE && hit.kind != BlockKind.STROKE) editing = hit.id
    }

    fun leave() {
        endEdit()
        editor.flush()
        onBack()
    }
    BackHandler { if (editing != null) endEdit() else leave() }

    val images = remember { mutableStateMapOf<String, ImageBitmap>() }
    val imageIds = note.blocks.mapNotNullTo(HashSet()) { b -> b.image.takeIf { !b.deleted } }
    LaunchedEffect(imageIds) {
        for (id in imageIds - images.keys) {
            // Sampled down from its bounds: a downloaded picture may be any size, and must not run the app out of memory.
            withContext(Dispatchers.IO) {
                runCatching {
                    val path = store.imageFile(id).path
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeFile(path, bounds)
                    val sample = sampleSizeFor(bounds.outWidth, bounds.outHeight, CoreConfig.PHOTO_MAX_EDGE_PX)
                    BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sample })
                }.getOrNull()
            }?.let { images[id] = it.asImageBitmap() }
        }
    }

    val colors = MaterialTheme.colorScheme
    val body = MaterialTheme.typography.bodyLarge.copy(color = colors.onSurface)
    val header = MaterialTheme.typography.titleMedium.copy(color = colors.onSurface)
    val stickyText = body.copy(color = colors.onSecondaryContainer)
    val measurer = rememberTextMeasurer(TEXT_CACHE)
    val math = remember { MathCache() }
    fun textStyleFor(kind: BlockKind) = when (kind) {
        BlockKind.TOPIC -> header
        BlockKind.STICKY -> stickyText
        else -> body
    }
    val canvasLabel = stringResource(R.string.note_canvas_description)
    val titleLabel = stringResource(R.string.note_title_label)
    val graphBad = stringResource(R.string.note_graph_bad)
    val graphEmpty = stringResource(R.string.note_graph_empty)
    val edited = note.blocks.firstOrNull { it.id == editing && !it.deleted }

    val textMenus = if (inLock) {
        arrayOf(LocalTextToolbar provides NoTextToolbar, LocalTextContextMenuToolbarProvider provides NoTextMenu, LocalTextContextMenuDropdownProvider provides NoTextMenu)
    } else {
        emptyArray()
    }
    CompositionLocalProvider(*textMenus) {
        Column(Modifier.fillMaxSize()) {
            Row(Modifier.fillMaxWidth().bottomHairline().padding(end = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                TextButton(::leave, Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.course_back)) }
                BasicTextField(
                    note.title,
                    { title -> editor.change(editor.note.copy(title = title, updatedAt = maxOf(editor.now(), editor.note.updatedAt + 1))) },
                    Modifier.weight(1f).heightIn(min = 48.dp).wrapContentSize(Alignment.CenterStart)
                        .onFocusChanged { if (!it.isFocused) editor.commit() }
                        .semantics { contentDescription = titleLabel },
                    textStyle = MaterialTheme.typography.titleLarge.copy(color = colors.onSurface),
                    singleLine = true,
                    cursorBrush = SolidColor(colors.primary),
                    decorationBox = { field ->
                        Box {
                            if (note.title.isEmpty()) {
                                Text(stringResource(R.string.notes_untitled), style = MaterialTheme.typography.titleLarge, color = colors.onSurfaceVariant)
                            }
                            field()
                        }
                    },
                )
            }
            if (editor.saveFailed) {
                Text(stringResource(R.string.note_save_failed), Modifier.padding(horizontal = 16.dp, vertical = 4.dp), color = colors.error)
            }
            Box(Modifier.weight(1f).fillMaxWidth().clipToBounds().bottomHairline().onSizeChanged { canvasSize = it }) {
                val description = (listOf(canvasLabel) + note.blocks.filter { !it.deleted && it.text.isNotBlank() }.map { it.text }).joinToString(" ")
                Canvas(
                    Modifier.fillMaxSize().semantics { contentDescription = description }.pointerInput(editor) {
                        awaitEachGesture {
                            val down = awaitFirstDown()
                            val start = down.position
                            val startCanvas = view.toCanvas(start, unit)
                            val touch = CoreConfig.NOTE_TOUCH_DP / view.zoom
                            val chosen = editor.note.blocks.firstOrNull { it.id == selected && !it.deleted }
                            val mode = when {
                                drawing -> Drag.Draw
                                chosen != null && chosen.kind != BlockKind.STROKE && hitHandle(chosen, startCanvas, touch) -> Drag.Resize(chosen)
                                else -> hitBlock(editor.note.blocks, startCanvas, touch)?.let(Drag::Move) ?: Drag.Pan
                            }
                            if (mode == Drag.Draw) {
                                endEdit()
                                stroke.clear()
                                stroke += startCanvas
                            }
                            var moved = false
                            var pinched = false
                            while (true) {
                                val event = awaitPointerEvent()
                                val fingers = event.changes.count { it.pressed }
                                if (fingers == 0) break
                                if (fingers >= 2) {
                                    // Two fingers always pan and zoom, and cancel what one finger began.
                                    pinched = true
                                    stroke.clear()
                                    preview = null
                                    view = view.transform(event.calculateCentroid(), event.calculatePan(), event.calculateZoom())
                                    event.changes.forEach { it.consume() }
                                    continue
                                }
                                val change = event.changes.first { it.pressed }
                                if (pinched) continue
                                if (!moved && mode != Drag.Draw && (change.position - start).getDistance() < viewConfiguration.touchSlop) continue
                                if (!moved && (mode is Drag.Move || mode is Drag.Resize)) endEdit()
                                moved = true
                                val total = view.toCanvas(change.position, unit) - startCanvas
                                when (mode) {
                                    Drag.Pan -> view = view.copy(x = view.x + change.positionChange().x, y = view.y + change.positionChange().y)
                                    Drag.Draw -> {
                                        val p = view.toCanvas(change.position, unit)
                                        if ((p - stroke.last()).getDistance() >= CoreConfig.NOTE_STROKE_STEP) stroke += p
                                    }
                                    is Drag.Move -> {
                                        selected = mode.block.id
                                        preview = mode.block.copy(x = mode.block.x + total.x, y = mode.block.y + total.y)
                                    }
                                    is Drag.Resize -> preview = mode.block.copy(
                                        w = maxOf(CoreConfig.NOTE_MIN_BLOCK, mode.block.w + total.x),
                                        h = maxOf(CoreConfig.NOTE_MIN_BLOCK, mode.block.h + total.y),
                                    )
                                }
                                change.consume()
                            }
                            val done = preview
                            preview = null
                            when {
                                pinched -> Unit
                                mode == Drag.Draw -> {
                                    strokeBlock(UUID.randomUUID().toString(), stroke.toList(), editor.now())?.let {
                                        editor.change(editor.note.put(it, editor.now()))
                                        editor.commit()
                                    }
                                }
                                !moved -> tap(startCanvas)
                                done != null -> {
                                    update(done.id) { done }
                                    editor.commit()
                                }
                            }
                            stroke.clear()
                        }
                    },
                ) {
                    withTransform({
                        translate(view.x, view.y)
                        scale(view.zoom, view.zoom, Offset.Zero)
                    }) {
                        val style = BlockStyle(unit, view.zoom, colors.outline, colors.primary, colors.onSurface, colors.secondaryContainer, colors.surfaceVariant, graphBad, graphEmpty)
                        for (block in note.blocks) {
                            if (block.deleted) continue
                            val shown = preview?.takeIf { it.id == block.id } ?: block
                            val textStyle = textStyleFor(shown.kind)
                            drawBlock(shown, style, images[shown.image], shown.id == selected, { drawGraph(shown, style, measurer, graphs, probe?.takeIf { it.on(shown) }) }) { text, topLeft, size ->
                                // The field over the block shows its text while it is typed.
                                if (shown.id != editing && text.isNotEmpty()) drawNoteText(measurer, math, text, topLeft, textStyle, size)
                            }
                        }
                        if (stroke.size > 1) drawStroke(stroke.flatMap { listOf(it.x, it.y) }, Offset.Zero, style)
                    }
                }

                if (edited != null) {
                    val requester = remember(edited.id) { FocusRequester() }
                    val pos = view.toScreen(Offset(edited.x, edited.y), unit)
                    val topic = edited.kind == BlockKind.TOPIC
                    val graph = edited.kind == BlockKind.GRAPH
                    val height = when {
                        topic -> minOf(edited.h, CoreConfig.NOTE_TOPIC_HEADER)
                        graph -> CoreConfig.NOTE_GRAPH_FIELD_HEIGHT
                        else -> edited.h
                    }
                    // A graph's formulas are typed under it, so the graph stays in view and follows each keystroke.
                    val fieldY = if (graph) pos.y + edited.h * view.zoom * unit else pos.y
                    BasicTextField(
                        edited.text,
                        { text ->
                            val fits = !graph || (text.length <= CoreConfig.NOTE_GRAPH_MAX_CHARS && text.count { it == '\n' } < CoreConfig.NOTE_GRAPH_MAX_LINES)
                            if (fits) update(edited.id) { it.copy(text = text) }
                        },
                        Modifier.offset { IntOffset(pos.x.roundToInt(), fieldY.roundToInt()) }
                            .wrapContentSize(Alignment.TopStart, unbounded = true)
                            .graphicsLayer {
                                scaleX = view.zoom
                                scaleY = view.zoom
                                transformOrigin = TransformOrigin(0f, 0f)
                            }
                            .requiredSize(edited.w.dp, height.dp)
                            .then(if (graph) Modifier.background(colors.surfaceVariant, RoundedCornerShape(CORNER_DP.dp)) else Modifier)
                            .padding(CoreConfig.NOTE_TEXT_PADDING.dp)
                            .focusRequester(requester),
                        textStyle = textStyleFor(edited.kind),
                        singleLine = topic,
                        cursorBrush = SolidColor(colors.primary),
                        // Text and sticky blocks grow to fit what is typed.
                        onTextLayout = { layout ->
                            val need = layout.size.height / unit + 2 * CoreConfig.NOTE_TEXT_PADDING
                            if (!topic && !graph && need > edited.h + 1) update(edited.id) { it.copy(h = need) }
                        },
                    )
                    LaunchedEffect(requester) { requester.requestFocus() }
                }
            }
            if (edited != null && edited.kind == BlockKind.GRAPH) {
                GraphRangeBar(edited) { points -> update(edited.id) { it.copy(points = points) } }
            }
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ToolButton(R.string.note_add_text) { add(BlockKind.TEXT, CoreConfig.NOTE_TEXT_WIDTH, CoreConfig.NOTE_ITEM_MIN_HEIGHT) }
                ToolButton(R.string.note_add_sticky) { add(BlockKind.STICKY, CoreConfig.NOTE_STICKY_SIZE, CoreConfig.NOTE_STICKY_SIZE) }
                ToolButton(R.string.note_add_graph) {
                    add(BlockKind.GRAPH, CoreConfig.NOTE_GRAPH_WIDTH, CoreConfig.NOTE_GRAPH_HEIGHT, DEFAULT_GRAPH_TEXT)
                }
                FilterChip(
                    selected = drawing,
                    onClick = {
                        endEdit()
                        selected = null
                        drawing = !drawing
                    },
                    label = { Text(stringResource(R.string.note_draw)) },
                )
                ToolButton(R.string.note_delete_block, enabled = selected != null) {
                    val id = selected
                    endEdit()
                    selected = null
                    if (id != null && editor.note.blocks.any { it.id == id && !it.deleted }) {
                        editor.change(editor.note.remove(id, editor.now()))
                        editor.commit()
                    }
                }
                ToolButton(R.string.note_undo, enabled = editor.canUndo) {
                    endEdit()
                    selected = null
                    editor.undo()
                }
                ToolButton(R.string.note_redo, enabled = editor.canRedo) {
                    endEdit()
                    selected = null
                    editor.redo()
                }
            }
        }
    }
}

/** The x range of a graph as two number fields; [onRange] gets the new `points`, empty when the fields are not a range. */
@Composable
private fun GraphRangeBar(block: Block, onRange: (List<Float>) -> Unit) {
    val given = block.points.takeIf { it.size >= 4 && it[0] < it[1] }
    var from by remember(block.id) { mutableStateOf(rangeText(given?.get(0) ?: CoreConfig.NOTE_GRAPH_X_MIN.toFloat())) }
    var to by remember(block.id) { mutableStateOf(rangeText(given?.get(1) ?: CoreConfig.NOTE_GRAPH_X_MAX.toFloat())) }
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(
            from,
            { from = it; onRange(graphRangeFrom(from, to, block.points)) },
            Modifier.weight(1f),
            label = { Text(stringResource(R.string.note_graph_x_from)) },
            singleLine = true,
        )
        OutlinedTextField(
            to,
            { to = it; onRange(graphRangeFrom(from, to, block.points)) },
            Modifier.weight(1f),
            label = { Text(stringResource(R.string.note_graph_x_to)) },
            singleLine = true,
        )
    }
}

private fun rangeText(value: Float): String = if (value == value.roundToInt().toFloat()) value.roundToInt().toString() else value.toString()

/**
 * The `points` of a graph from the two x fields (a comma or a point as the decimal mark), keeping the y range of [old];
 * empty, which means the default x range, when a field is empty or not a number or the range is not from small to large.
 */
internal fun graphRangeFrom(xFrom: String, xTo: String, old: List<Float>): List<Float> {
    fun number(text: String) = text.trim().replace(',', '.').toFloatOrNull()?.takeIf { it.isFinite() }
    val from = number(xFrom) ?: return emptyList()
    val to = number(xTo) ?: return emptyList()
    if (from >= to) return emptyList()
    val y = if (old.size >= 4) old.subList(2, 4) else listOf(0f, 0f)
    return listOf(from, to) + y
}

@Composable
private fun ToolButton(label: Int, enabled: Boolean = true, onClick: () -> Unit) {
    TextButton(onClick, Modifier.heightIn(min = 48.dp), enabled = enabled) { Text(stringResource(label)) }
}

internal class BlockStyle(
    val unit: Float,
    val zoom: Float,
    val outline: Color,
    val primary: Color,
    val ink: Color,
    val sticky: Color,
    val placeholder: Color,
    val graphBad: String,
    val graphEmpty: String,
)

/** Draws [block] in dp-sized pixels; the caller has applied pan and zoom. [text] draws a block's text in a box. */
private fun DrawScope.drawBlock(
    block: Block,
    style: BlockStyle,
    image: ImageBitmap?,
    selected: Boolean,
    graph: () -> Unit,
    text: (String, Offset, Size) -> Unit,
) {
    val u = style.unit
    val topLeft = Offset(block.x * u, block.y * u)
    val size = Size(block.w * u, block.h * u)
    val pad = CoreConfig.NOTE_TEXT_PADDING * u
    val corner = CornerRadius(CORNER_DP * u)
    fun inner(height: Float) = Size(maxOf(0f, size.width - 2 * pad), maxOf(0f, height - 2 * pad))
    when (block.kind) {
        BlockKind.TEXT -> text(block.text, topLeft + Offset(pad, pad), inner(size.height))
        BlockKind.STICKY -> {
            drawRoundRect(style.sticky, topLeft, size, corner)
            text(block.text, topLeft + Offset(pad, pad), inner(size.height))
        }
        BlockKind.TOPIC -> {
            drawRoundRect(style.outline, topLeft, size, corner, style = Stroke(u))
            text(block.text, topLeft + Offset(pad, pad), inner(minOf(size.height, CoreConfig.NOTE_TOPIC_HEADER * u)))
        }
        BlockKind.IMAGE -> if (image != null) {
            drawImage(image, dstOffset = IntOffset(topLeft.x.roundToInt(), topLeft.y.roundToInt()), dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()))
        } else {
            drawRoundRect(style.placeholder, topLeft, size, corner)
        }
        BlockKind.STROKE -> drawStroke(block.points, Offset(block.x, block.y), style)
        BlockKind.GRAPH -> graph()
    }
    if (selected) {
        // Kept the same width on screen at any zoom.
        drawRect(style.primary, topLeft, size, style = Stroke(2 * u / style.zoom))
        if (block.kind != BlockKind.STROKE) {
            drawCircle(style.primary, CoreConfig.NOTE_HANDLE_RADIUS_DP * u / style.zoom, topLeft + Offset(size.width, size.height))
        }
    }
}

/** [points] are x0,y0,x1,y1,... in canvas units, relative to [origin]. */
private fun DrawScope.drawStroke(points: List<Float>, origin: Offset, style: BlockStyle) {
    if (points.size < 4) return
    val u = style.unit
    val path = Path()
    path.moveTo((origin.x + points[0]) * u, (origin.y + points[1]) * u)
    for (i in 2 until points.size - 1 step 2) path.lineTo((origin.x + points[i]) * u, (origin.y + points[i + 1]) * u)
    drawPath(path, style.ink, style = Stroke(CoreConfig.NOTE_STROKE_WIDTH * u, cap = StrokeCap.Round, join = StrokeJoin.Round))
}
