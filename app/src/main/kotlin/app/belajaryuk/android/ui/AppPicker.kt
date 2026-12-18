package app.belajaryuk.android.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.belajaryuk.android.R
import app.belajaryuk.android.data.Store
import app.belajaryuk.android.system.AppEntry
import app.belajaryuk.android.system.pickableApps
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** The apps a session may open, besides the always-allowed ones. */
@Composable
fun AppPicker(selected: List<String>, onSelected: (List<String>) -> Unit, onDone: () -> Unit) {
    BackHandler(onBack = onDone)
    val context = LocalContext.current
    // Off the main thread: it makes many PackageManager calls.
    val apps by produceState<List<AppEntry>?>(null) {
        value = withContext(Dispatchers.IO) { pickableApps(context, Store(context).settings.messenger) }
    }
    Column(Modifier.fillMaxSize().padding(horizontal = 24.dp)) {
        Text(
            stringResource(R.string.apps_title),
            Modifier.padding(top = 24.dp, bottom = 8.dp).semantics { heading() },
            style = MaterialTheme.typography.headlineMedium,
        )
        Text(stringResource(R.string.apps_always), color = MaterialTheme.colorScheme.onSurfaceVariant)
        val list = apps
        if (list == null) {
            Text(stringResource(R.string.apps_loading), Modifier.weight(1f).padding(top = 16.dp))
        } else {
            LazyColumn(Modifier.weight(1f).padding(top = 8.dp)) {
                items(list, key = { it.packageName }) { app ->
                    AppOption(app, app.packageName in selected) { checked ->
                        onSelected(if (checked) selected + app.packageName else selected - app.packageName)
                    }
                }
            }
        }
        Button(onDone, Modifier.fillMaxWidth().padding(vertical = 16.dp)) { Text(stringResource(R.string.apps_done)) }
    }
}

@Composable
private fun AppOption(app: AppEntry, checked: Boolean, onChecked: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .toggleable(checked, role = Role.Checkbox, onValueChange = onChecked)
            .heightIn(min = 48.dp)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Checkbox(checked, onCheckedChange = null)
        Column {
            Text(app.label)
            val warning = when {
                !checked -> null
                app.isBrowser -> R.string.apps_warning_browser
                app.isGoogleApp -> R.string.apps_warning_google
                app.isYouTube -> R.string.apps_warning_youtube
                else -> null
            }
            if (warning != null) {
                Text(stringResource(warning), color = markerAmber, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
