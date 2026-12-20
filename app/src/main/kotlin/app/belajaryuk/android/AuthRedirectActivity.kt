package app.belajaryuk.android

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import app.belajaryuk.android.data.AuthStore
import app.belajaryuk.android.data.Store
import app.belajaryuk.android.data.parseAuthRedirect

/**
 * Receives `belajaryuk://auth` from the browser after a Google sign-in and hands back to the account screen, which
 * exchanges the code only with the PKCE verifier this app made. Shows nothing; during a session it keeps nothing, and
 * MainActivity hands over to the lock as usual.
 */
class AuthRedirectActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Store(this).session == null) parseAuthRedirect(intent?.dataString)?.let { AuthStore.redirect = it }
        // The existing screen comes back to the front rather than a second copy of it.
        startActivity(
            Intent(this, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
        )
        finish()
    }
}
