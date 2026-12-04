package app.belajaryuk.android.ui

import android.content.Context
import android.content.res.Configuration
import java.util.Locale

/** This context in the app's language: "in" or "en", null follows the phone. */
fun Context.localized(language: String?): Context {
    language ?: return this
    // A copy, not a blank Configuration: that one would reset the user's font scale and night mode.
    val config = Configuration(resources.configuration).apply { setLocale(Locale.forLanguageTag(language)) }
    return createConfigurationContext(config)
}
