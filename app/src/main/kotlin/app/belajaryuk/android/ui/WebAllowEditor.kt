package app.belajaryuk.android.ui

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.webkit.WebView
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import app.belajaryuk.android.R
import app.belajaryuk.core.DomainRegistration
import app.belajaryuk.core.WebAllow
import app.belajaryuk.core.YouTubeRegistration
import app.belajaryuk.core.isBroadDomain
import app.belajaryuk.core.registerDomain
import app.belajaryuk.core.registerYouTube
import app.belajaryuk.core.webViewSupportsPlayer

private const val YOUTUBE_TERMS_URL = "https://www.youtube.com/t/terms"

/** The installed Android System WebView, or null if the phone reports none. */
fun webViewVersion(): String? = WebView.getCurrentWebViewPackage()?.versionName

/** What the "Sites and YouTube" button counts: Google search is one entry. */
internal val WebAllow.entryCount: Int get() = sites.size + youtube.size + if (google) 1 else 0

/** [refusal] is the string saying why nothing was added, or null once [web] holds the new entry. */
internal data class WebAdd(val web: WebAllow, val refusal: Int? = null)

internal fun addSite(web: WebAllow, input: String): WebAdd = when (val found = registerDomain(input)) {
    is DomainRegistration.Site -> WebAdd(web.copy(sites = web.sites + found.domain))
    DomainRegistration.Google -> WebAdd(web, R.string.web_site_google)
    DomainRegistration.YouTube -> WebAdd(web, R.string.web_site_youtube)
    DomainRegistration.Invalid -> WebAdd(web, R.string.web_site_invalid)
}

/** Adding a video or playlist again replaces it, so its name can be changed. */
internal fun addYouTube(web: WebAllow, link: String, name: String): WebAdd =
    when (val found = registerYouTube(link, name)) {
        is YouTubeRegistration.Item -> WebAdd(
            web.copy(
                youtube = web.youtube.filterNot { it.id == found.item.id && it.isPlaylist == found.item.isPlaylist } +
                    found.item,
            ),
        )
        YouTubeRegistration.Channel -> WebAdd(web, R.string.web_youtube_channel)
        YouTubeRegistration.Invalid -> WebAdd(web, R.string.web_youtube_invalid)
    }

/** [web] with what is still typed in the site and link fields added; a refusal names the field it is for. */
internal data class PendingAdd(val web: WebAllow, val siteRefusal: Int? = null, val linkRefusal: Int? = null)

internal fun addPending(web: WebAllow, address: String, link: String, name: String): PendingAdd {
    val site = if (address.isBlank()) WebAdd(web) else addSite(web, address)
    val video = if (link.isBlank()) WebAdd(site.web) else addYouTube(site.web, link, name)
    return PendingAdd(video.web, site.refusal, video.refusal)
}

/** Text typed in the editor but not added yet; it survives rotation. */
private class Typed {
    var address by mutableStateOf("")
    var siteRefusal by mutableStateOf<Int?>(null)
    var link by mutableStateOf("")
    var name by mutableStateOf("")
    var linkRefusal by mutableStateOf<Int?>(null)
}

/**
 * The sites, Google search and YouTube items a session may open. Done and Back first add what is still
 * typed, since the lists freeze once a session starts; a refusal keeps the editor open to show why.
 */
@Composable
fun WebAllowEditor(web: WebAllow, onChange: (WebAllow) -> Unit, onDone: () -> Unit) {
    val typed = rememberSaveable(saver = TypedSaver) { Typed() }
    fun done() {
        val result = addPending(web, typed.address, typed.link, typed.name)
        if (result.web != web) onChange(result.web)
        typed.siteRefusal = result.siteRefusal
        typed.linkRefusal = result.linkRefusal
        if (result.siteRefusal == null) typed.address = ""
        if (result.linkRefusal == null) {
            typed.link = ""
            typed.name = ""
        }
        if (result.siteRefusal == null && result.linkRefusal == null) onDone()
    }
    BackHandler(onBack = ::done)
    Column(Modifier.fillMaxSize().padding(horizontal = 24.dp)) {
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(top = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                stringResource(R.string.web_title),
                Modifier.semantics { heading() },
                style = MaterialTheme.typography.headlineMedium,
            )
            Sites(web, typed, onChange)
            GoogleSwitch(web.google) { onChange(web.copy(google = it)) }
            YouTube(web, typed, onChange)
        }
        Button(::done, Modifier.fillMaxWidth().padding(vertical = 16.dp)) { Text(stringResource(R.string.apps_done)) }
    }
}

private val TypedSaver = listSaver<Typed, Any?>(
    save = { listOf(it.address, it.siteRefusal, it.link, it.name, it.linkRefusal) },
    restore = {
        Typed().apply {
            address = it[0] as String
            siteRefusal = it[1] as Int?
            link = it[2] as String
            name = it[3] as String
            linkRefusal = it[4] as Int?
        }
    },
)

@Composable
private fun Sites(web: WebAllow, typed: Typed, onChange: (WebAllow) -> Unit) {
    fun add() {
        // The keyboard's Done on an empty field is no attempt to add.
        if (typed.address.isBlank()) return
        val result = addSite(web, typed.address)
        typed.siteRefusal = result.refusal
        if (result.refusal == null) {
            onChange(result.web)
            typed.address = ""
        }
    }
    SectionTitle(R.string.web_sites)
    OutlinedTextField(
        typed.address,
        {
            typed.address = it
            typed.siteRefusal = null
        },
        Modifier.fillMaxWidth(),
        label = { Text(stringResource(R.string.web_site_address)) },
        supportingText = { Text(stringResource(R.string.web_site_hint)) },
        isError = typed.siteRefusal != null,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { add() }),
    )
    Refusal(typed.siteRefusal)
    OutlinedButton(::add, Modifier.fillMaxWidth(), enabled = typed.address.isNotBlank()) {
        Text(stringResource(R.string.web_site_add))
    }
    for (site in web.sites) {
        Entry(site, onRemove = { onChange(web.copy(sites = web.sites - site)) }) {
            Text(site)
            if (isBroadDomain(site)) {
                Text("⚠ " + stringResource(R.string.web_site_broad, site), style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun GoogleSwitch(checked: Boolean, onChecked: (Boolean) -> Unit) {
    SectionTitle(R.string.web_google)
    // The whole row is the switch, so TalkBack reads the text as its label.
    Row(
        Modifier
            .fillMaxWidth()
            .toggleable(checked, role = Role.Switch, onValueChange = onChecked)
            .heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.web_google_switch))
            Muted(R.string.web_google_hint)
        }
        Switch(checked, onCheckedChange = null)
    }
}

@Composable
private fun YouTube(web: WebAllow, typed: Typed, onChange: (WebAllow) -> Unit) {
    val context = LocalContext.current
    val playerWorks = remember { webViewSupportsPlayer(webViewVersion()) }
    fun add() {
        // The keyboard's Done in the name field with no link is no attempt to add.
        if (typed.link.isBlank()) return
        val result = addYouTube(web, typed.link, typed.name)
        typed.linkRefusal = result.refusal
        if (result.refusal == null) {
            onChange(result.web)
            typed.link = ""
            typed.name = ""
        }
    }
    SectionTitle(R.string.web_youtube)
    if (!playerWorks) Text("⚠ " + stringResource(R.string.web_youtube_update_webview))
    Muted(R.string.web_youtube_limit)
    Muted(R.string.web_youtube_terms)
    TextButton({
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(YOUTUBE_TERMS_URL)))
        } catch (_: ActivityNotFoundException) {
            // No browser on this phone: the button itself shows the address.
        }
    }) { Text(stringResource(R.string.web_youtube_terms_link)) }
    OutlinedTextField(
        typed.link,
        {
            typed.link = it
            typed.linkRefusal = null
        },
        Modifier.fillMaxWidth(),
        label = { Text(stringResource(R.string.web_youtube_link)) },
        isError = typed.linkRefusal != null,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Next),
    )
    Refusal(typed.linkRefusal)
    OutlinedTextField(
        typed.name,
        { typed.name = it },
        Modifier.fillMaxWidth(),
        label = { Text(stringResource(R.string.web_youtube_name)) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { add() }),
    )
    OutlinedButton(::add, Modifier.fillMaxWidth(), enabled = typed.link.isNotBlank()) {
        Text(stringResource(R.string.web_youtube_add))
    }
    for (item in web.youtube) {
        val title = item.label.ifBlank { item.id }
        Entry(title, onRemove = { onChange(web.copy(youtube = web.youtube - item)) }) {
            Text(title)
            Muted(if (item.isPlaylist) R.string.web_youtube_playlist else R.string.web_youtube_video)
        }
    }
}

/** Announced by TalkBack when it appears. */
@Composable
private fun Refusal(text: Int?) {
    if (text != null) {
        Text(
            stringResource(text),
            Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            color = MaterialTheme.colorScheme.error,
        )
    }
}

/** One added entry. [name] tells the remove buttons apart for TalkBack. */
@Composable
internal fun Entry(name: String, onRemove: () -> Unit, content: @Composable () -> Unit) {
    val removeLabel = stringResource(R.string.web_remove_named, name)
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f)) { content() }
        TextButton(onRemove, Modifier.semantics { contentDescription = removeLabel }) {
            Text(stringResource(R.string.web_remove))
        }
    }
}
