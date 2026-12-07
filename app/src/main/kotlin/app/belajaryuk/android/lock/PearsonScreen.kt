package app.belajaryuk.android.lock

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.belajaryuk.android.R
import app.belajaryuk.android.practice.PdfOpen
import app.belajaryuk.android.practice.PearsonDocument
import app.belajaryuk.android.practice.PearsonPdfSource
import app.belajaryuk.android.ui.DarkAmber
import app.belajaryuk.android.ui.PrimaryLabel
import app.belajaryuk.android.ui.tabular
import app.belajaryuk.core.CoreConfig
import app.belajaryuk.core.PearsonLink
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import java.time.Duration

/**
 * Official past papers of one subject, inside the locked session. A paper is downloaded only when its button is tapped
 * (once per tap of "try again"), from the exact address in the shipped list, and its pages are shown as pictures: nothing
 * on them can be tapped, so nothing here leads out of the lock. Leaving the paper, this screen or the session cancels the
 * download and closes the paper. Back leads from a paper to the list, and from the list to the chapters ([onLeave]).
 */
@Composable
fun PearsonScreen(links: List<PearsonLink>, source: PearsonPdfSource, remaining: Duration, onLeave: () -> Unit, onClose: () -> Unit) {
    // Not saveable on purpose: a screen restored after the process died must not download again without a new tap.
    var openId by remember { mutableStateOf<String?>(null) }
    var attempt by remember { mutableIntStateOf(0) }
    val link = links.firstOrNull { it.id == openId }
    BackHandler { if (link != null) openId = null else onLeave() }

    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
        SessionTopRow(remaining, onClose)
        if (link == null) {
            PaperList(
                links,
                onOpen = {
                    attempt = 0
                    openId = it.id
                },
                onLeave = onLeave,
            )
        } else {
            Paper(link, source, attempt, onRetry = { attempt++ }, onBack = { openId = null })
        }
    }
}

@Composable
private fun PaperList(links: List<PearsonLink>, onOpen: (PearsonLink) -> Unit, onLeave: () -> Unit) {
    val language = stringResource(R.string.quiz_content_language)
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        PracticeTitle(stringResource(R.string.pearson_title))
        PracticeMuted(stringResource(R.string.pearson_source))
        PracticeMuted(stringResource(R.string.pearson_list_note))
        Column(Modifier.fillMaxWidth()) {
            for (l in links) PracticeRow(l.title.pick(language)) { onOpen(l) }
        }
        TextButton(onClick = onLeave, Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text(stringResource(R.string.practice_back_to_chapters)) }
    }
}

/** Downloads and opens [link] for this [attempt]; the open paper is closed when this leaves the screen or [attempt] changes. */
@Composable
private fun Paper(link: PearsonLink, source: PearsonPdfSource, attempt: Int, onRetry: () -> Unit, onBack: () -> Unit) {
    val result by produceState<PdfOpen?>(null, link, attempt) {
        value = null
        val opened = source.open(link)
        value = opened
        if (opened is PdfOpen.Ready) awaitDispose { opened.document.close() }
    }
    Column(Modifier.padding(horizontal = 24.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        PracticeTitle(link.title.pick(stringResource(R.string.quiz_content_language)))
        PracticeMuted(stringResource(R.string.pearson_source))
    }
    when (val r = result) {
        is PdfOpen.Ready -> Pages(r.document)
        else -> Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when (r) {
                null -> Text(stringResource(R.string.pearson_loading))
                PdfOpen.Offline -> Text(stringResource(R.string.pearson_offline))
                else -> Text(stringResource(R.string.pearson_failed), color = MaterialTheme.colorScheme.error)
            }
            // One request per tap: there is no automatic retry.
            if (r != null) Button(onClick = onRetry, Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text(stringResource(R.string.pearson_retry), style = PrimaryLabel) }
            TextButton(onClick = onBack, Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text(stringResource(R.string.pearson_back_to_list)) }
        }
    }
}

/**
 * The pages, drawn one at a time as they come on screen (plus the next one), and let go once off screen: at most
 * [CoreConfig.PEARSON_CACHED_PAGES] page bitmaps are held. A dropped bitmap is not recycled by hand, as a frame may still
 * draw it; its pixels are freed with it. No zoom yet.
 */
@Composable
private fun Pages(document: PearsonDocument) {
    val state = remember(document) { LazyListState() }
    // A null value marks a page that could not be drawn.
    val pages = remember(document) { mutableStateMapOf<Int, ImageBitmap?>() }
    val current by remember(state) { derivedStateOf { state.firstVisibleItemIndex + 1 } }
    Text(
        stringResource(R.string.pearson_page_of, current, document.pageCount),
        Modifier.padding(horizontal = 24.dp),
        color = DarkAmber,
        style = tabular(MaterialTheme.typography.labelLarge),
    )
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val widthPx = constraints.maxWidth
        LaunchedEffect(document, widthPx) {
            snapshotFlow { state.layoutInfo.visibleItemsInfo.let { (it.firstOrNull()?.index ?: 0) to (it.lastOrNull()?.index ?: 0) } }
                .distinctUntilChanged()
                .collectLatest { (first, last) ->
                    val keep = pagesToKeep(first, last, document.pageCount, CoreConfig.PEARSON_CACHED_PAGES)
                    for (i in pages.keys.filter { it !in keep }) pages.remove(i)
                    for (i in keep) if (i !in pages) pages[i] = document.render(i, widthPx)?.asImageBitmap()
                }
        }
        LazyColumn(
            Modifier.fillMaxSize(),
            state = state,
            contentPadding = PaddingValues(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(document.pageCount) { i -> Page(i, document.pageCount, pages[i], tried = i in pages) }
        }
    }
}

@Composable
private fun Page(index: Int, count: Int, image: ImageBitmap?, tried: Boolean) {
    val description = stringResource(R.string.pearson_page_of, index + 1, count)
    if (image != null) {
        Image(
            image,
            description,
            Modifier.fillMaxWidth().aspectRatio(image.width.toFloat() / image.height),
            contentScale = ContentScale.FillWidth,
        )
    } else {
        Box(
            Modifier.fillMaxWidth()
                .aspectRatio((1 / CoreConfig.PEARSON_PLACEHOLDER_ASPECT).toFloat())
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .semantics { contentDescription = description },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                stringResource(if (tried) R.string.pearson_page_failed else R.string.pearson_page_loading),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
