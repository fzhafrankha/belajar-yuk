package app.belajaryuk.android.ui

import android.content.Context
import android.content.res.Configuration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

/** This context in the app's language: "in" or "en", null follows the phone. */
fun Context.localized(language: String?): Context {
    language ?: return this
    // A copy, not a blank Configuration: that one would reset the user's font scale and night mode.
    val config = Configuration(resources.configuration).apply { setLocale(Locale.forLanguageTag(language)) }
    return createConfigurationContext(config)
}

/** [at] as a short time of day in this context's language and the phone's zone. */
fun Context.formatTime(at: Instant): String = formatTime(at.atZone(ZoneId.systemDefault()).toLocalTime())

/** [time] as a short time of day in this context's language. */
fun Context.formatTime(time: LocalTime): String = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT)
    .withLocale(resources.configuration.locales[0])
    .format(time)

/** [date] as a medium date in this context's language. */
fun Context.formatDate(date: LocalDate): String = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
    .withLocale(resources.configuration.locales[0])
    .format(date)
