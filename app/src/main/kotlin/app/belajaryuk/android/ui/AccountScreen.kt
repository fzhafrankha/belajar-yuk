package app.belajaryuk.android.ui

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import app.belajaryuk.android.BuildConfig
import app.belajaryuk.android.R
import app.belajaryuk.android.data.Account
import app.belajaryuk.android.data.ApiClient
import app.belajaryuk.android.data.ApiException
import app.belajaryuk.android.data.AuthRedirect
import app.belajaryuk.android.data.AuthStore
import app.belajaryuk.android.data.SignedOutException
import app.belajaryuk.android.data.Sync
import app.belajaryuk.android.data.SyncResult
import app.belajaryuk.core.CoreConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class AccountMode { SignIn, Register, Forgot }

/** A note under the form: an error in the error colour, anything else muted. Resolved when drawn, so a language change applies. */
private class Notice(val text: Int, val args: List<Any>, val isError: Boolean)

/**
 * Sign in, register, reset the password, sign out and delete the account. Only reachable from Home, so never during a
 * session: MainActivity hands over to the lock as soon as one runs, and nothing in lock/ routes here.
 */
@Composable
fun AccountScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val auth = remember { AuthStore(context) }
    val api = remember { ApiClient(BuildConfig.SERVER_URL, auth) }
    val sync = remember { Sync(context) }
    val scope = rememberCoroutineScope()
    var account by remember { mutableStateOf(auth.account) }
    var mode by rememberSaveable { mutableStateOf(AccountMode.SignIn) }
    var email by rememberSaveable { mutableStateOf("") }
    // Not saveable: the saved state leaves the process.
    var password by remember { mutableStateOf("") }
    var adult by rememberSaveable { mutableStateOf(false) }
    var consent by rememberSaveable { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var notice by remember { mutableStateOf<Notice?>(null) }
    var confirmingSignOut by remember { mutableStateOf(false) }
    var confirmingDelete by remember { mutableStateOf(false) }
    // Photos taken while nobody was signed in, waiting for this account's say before they go anywhere.
    var unownedPhotos by remember { mutableStateOf(0) }
    val google by produceState(false) { value = runCatching { withContext(Dispatchers.IO) { api.googleEnabled() } }.getOrDefault(false) }
    BackHandler(onBack = onBack)

    fun error(text: Int, vararg args: Any) {
        notice = Notice(text, args.toList(), isError = true)
    }

    fun info(text: Int) {
        notice = Notice(text, emptyList(), isError = false)
    }

    fun syncNotice(result: SyncResult) = when (result) {
        SyncResult.DONE -> info(R.string.account_synced)
        SyncResult.OFFLINE -> info(R.string.account_sync_offline)
        SyncResult.QUOTA_EXCEEDED -> info(R.string.account_sync_quota)
        SyncResult.KEPT_LOCAL -> info(R.string.account_sync_kept_local)
        SyncResult.SIGNED_OUT -> Unit
    }

    /** Runs [action] once at a time; a failure becomes a notice, never a crash. */
    fun work(action: suspend () -> Unit) {
        if (busy) return
        busy = true
        notice = null
        scope.launch {
            try {
                action()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                when ((e as? ApiException)?.error) {
                    "invalid_credentials" -> error(R.string.account_error_credentials)
                    "unverified" -> error(R.string.account_error_unverified)
                    "locked", "rate_limited" -> error(R.string.account_error_locked)
                    "invalid_email" -> error(R.string.account_error_email)
                    "invalid_password" -> error(R.string.account_error_password, CoreConfig.PASSWORD_MIN_CHARS, CoreConfig.PASSWORD_MAX_CHARS)
                    "adult_required" -> error(R.string.account_error_adult)
                    else -> if (e is ApiException || e is SignedOutException) error(R.string.account_error_general) else error(R.string.account_error_offline)
                }
            } finally {
                busy = false
                account = auth.account
            }
        }
    }

    // Notes made before signing in are adopted by the sync.
    suspend fun signedIn(new: Account) {
        withContext(Dispatchers.IO) { auth.signIn(new) }
        account = new
        password = ""
        unownedPhotos = withContext(Dispatchers.IO) { sync.unownedPhotos() }
        syncNotice(sync.run())
    }

    // Back from the browser: only a link answering the sign-in this app started counts (PKCE verifier still waiting).
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        val redirect = AuthStore.redirect
        AuthStore.redirect = null
        // Read, not used up: only a successful exchange (or its expiry) ends the waiting sign-in, so a forged link cannot.
        val verifier = redirect?.let { auth.googleVerifier(System.currentTimeMillis()) }
        if (redirect != null && verifier != null) {
            when (redirect) {
                is AuthRedirect.Code -> work {
                    val new = withContext(Dispatchers.IO) { api.googleExchange(redirect.code, verifier) }
                    auth.clearGoogleVerifier()
                    signedIn(new)
                }
                is AuthRedirect.Failed ->
                    if (redirect.error == "adult_required") error(R.string.account_error_adult) else error(R.string.account_error_google)
            }
        }
    }

    fun startGoogle() {
        val challenge = auth.newGoogleVerifier(System.currentTimeMillis())
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(api.googleStartUrl(challenge, adult = mode == AccountMode.Register))))
        } catch (_: ActivityNotFoundException) {
            error(R.string.account_error_general)
        }
    }

    fun validEmail(): Boolean {
        val e = email.trim()
        return (e.length <= CoreConfig.MAX_EMAIL_CHARS && e.indexOf('@') in 1 until e.length - 1).also {
            if (!it) error(R.string.account_error_email)
        }
    }

    fun validPassword(): Boolean =
        (password.length in CoreConfig.PASSWORD_MIN_CHARS..CoreConfig.PASSWORD_MAX_CHARS).also {
            if (!it) error(R.string.account_error_password, CoreConfig.PASSWORD_MIN_CHARS, CoreConfig.PASSWORD_MAX_CHARS)
        }

    val signedIn = account
    val consented = adult && consent
    ScreenWithBottomBar(
        bottomBar = {
            when {
                signedIn != null -> PrimaryAction(R.string.account_sync_now, !busy) { work { syncNotice(sync.run()) } }
                mode == AccountMode.SignIn -> PrimaryAction(R.string.account_sign_in, !busy) {
                    if (validEmail() && password.isNotEmpty()) {
                        work { signedIn(withContext(Dispatchers.IO) { api.login(email.trim(), password) }) }
                    }
                }
                mode == AccountMode.Register -> PrimaryAction(R.string.account_create, !busy && consented) {
                    if (validEmail() && validPassword()) {
                        work {
                            withContext(Dispatchers.IO) { api.register(email.trim(), password) }
                            password = ""
                            mode = AccountMode.SignIn
                            info(R.string.account_registered)
                        }
                    }
                }
                else -> PrimaryAction(R.string.account_send_reset, !busy) {
                    if (validEmail()) {
                        work {
                            withContext(Dispatchers.IO) { api.forgot(email.trim()) }
                            mode = AccountMode.SignIn
                            info(R.string.account_reset_sent)
                        }
                    }
                }
            }
            TextButton(onBack, Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text(stringResource(R.string.account_back)) }
        },
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(stringResource(R.string.account_title), Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineMedium)
        if (signedIn != null) {
            Text(signedIn.email?.let { stringResource(R.string.account_signed_in_as, it) } ?: stringResource(R.string.account_signed_in))
            notice?.let { NoticeText(it) }
            // Sync first; what still has not reached the server is named before it is removed.
            TextButton(
                {
                    work {
                        syncNotice(sync.run())
                        if (withContext(Dispatchers.IO) { sync.unsynced() } > 0) {
                            confirmingSignOut = true
                        } else {
                            sync.signOut()
                        }
                    }
                },
                Modifier.heightIn(min = 48.dp),
                enabled = !busy,
            ) { Text(stringResource(R.string.account_sign_out)) }
            TextButton({ confirmingDelete = true }, Modifier.heightIn(min = 48.dp), enabled = !busy) {
                Text(stringResource(R.string.account_delete), color = MaterialTheme.colorScheme.error)
            }
        } else {
            Text(stringResource(R.string.account_intro), color = MaterialTheme.colorScheme.onSurfaceVariant)
            SoftTextField(
                stringResource(R.string.account_email), email, { email = it },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, autoCorrectEnabled = false),
            )
            if (mode != AccountMode.Forgot) {
                SoftTextField(
                    stringResource(R.string.account_password), password, { password = it },
                    supportingText = if (mode == AccountMode.Register) {
                        stringResource(R.string.account_password_hint, CoreConfig.PASSWORD_MIN_CHARS, CoreConfig.PASSWORD_MAX_CHARS)
                    } else null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, autoCorrectEnabled = false),
                    visualTransformation = PasswordVisualTransformation(),
                )
            }
            if (mode == AccountMode.Register) {
                CheckRow(R.string.account_adult, adult) { adult = it }
                CheckRow(R.string.account_consent, consent) { consent = it }
            }
            notice?.let { NoticeText(it) }
            if (google && mode != AccountMode.Forgot) {
                // A Google sign-in may create the account, so in Register it waits for both boxes like Create account.
                OutlinedButton(::startGoogle, Modifier.fillMaxWidth().heightIn(min = 48.dp), enabled = !busy && (mode == AccountMode.SignIn || consented)) {
                    Text(stringResource(R.string.account_google))
                }
                if (mode == AccountMode.Register) {
                    Text(stringResource(R.string.account_google_register_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            for ((target, label) in listOf(
                AccountMode.Register to R.string.account_to_register,
                AccountMode.SignIn to R.string.account_to_sign_in,
                AccountMode.Forgot to R.string.account_forgot,
            )) {
                if (target != mode && !(mode == AccountMode.Forgot && target == AccountMode.Register)) {
                    TextButton({ mode = target; notice = null }, Modifier.heightIn(min = 48.dp)) { Text(stringResource(label)) }
                }
            }
        }
    }

    if (unownedPhotos > 0) {
        AlertDialog(
            onDismissRequest = { unownedPhotos = 0 }, // they wait and are asked about at the next sign-in
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(pluralStringResource(R.plurals.account_unowned_photos, unownedPhotos, unownedPhotos))
                    // A plain sign-in showed no consent, so it is given here before any photo leaves the phone.
                    Text(stringResource(R.string.account_unowned_consent), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            confirmButton = {
                TextButton({
                    unownedPhotos = 0
                    work {
                        sync.adoptPhotos()
                        syncNotice(sync.run())
                    }
                }) { Text(stringResource(R.string.account_unowned_upload)) }
            },
            dismissButton = {
                TextButton({
                    unownedPhotos = 0
                    work { withContext(Dispatchers.IO) { sync.deleteUnownedPhotos() } }
                }) { Text(stringResource(R.string.account_unowned_delete)) }
            },
        )
    }

    if (confirmingSignOut) {
        AlertDialog(
            onDismissRequest = { confirmingSignOut = false },
            text = { Text(stringResource(R.string.account_sign_out_warning)) },
            confirmButton = {
                TextButton({ confirmingSignOut = false; work { sync.signOut() } }) { Text(stringResource(R.string.account_sign_out_anyway)) }
            },
            dismissButton = { TextButton({ confirmingSignOut = false }) { Text(stringResource(R.string.account_cancel)) } },
        )
    }

    if (confirmingDelete) {
        var deletePassword by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { confirmingDelete = false },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.account_delete_confirm))
                    SoftTextField(
                        stringResource(R.string.account_delete_password), deletePassword, { deletePassword = it },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, autoCorrectEnabled = false),
                        visualTransformation = PasswordVisualTransformation(),
                    )
                }
            },
            confirmButton = {
                TextButton({
                    confirmingDelete = false
                    val typed = deletePassword.ifEmpty { null }
                    work {
                        try {
                            sync.deleteAccount(typed)
                        } catch (e: ApiException) {
                            // A wrong or missing password is 403 here, not a reason to sign out.
                            if (e.error == "invalid_credentials") error(R.string.account_error_delete_password) else throw e
                        }
                    }
                }) { Text(stringResource(R.string.account_delete), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton({ confirmingDelete = false }) { Text(stringResource(R.string.account_cancel)) } },
        )
    }
}

@Composable
private fun PrimaryAction(label: Int, enabled: Boolean, onClick: () -> Unit) {
    Button(onClick, Modifier.fillMaxWidth().heightIn(min = 48.dp), enabled = enabled) {
        Text(stringResource(label), style = PrimaryLabel)
    }
}

@Composable
private fun NoticeText(notice: Notice) {
    Text(stringResource(notice.text, *notice.args.toTypedArray()), color = if (notice.isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun CheckRow(label: Int, checked: Boolean, onChecked: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().toggleable(checked, role = Role.Checkbox, onValueChange = onChecked).heightIn(min = 48.dp).padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Checkbox(checked, onCheckedChange = null)
        Text(stringResource(label))
    }
}
