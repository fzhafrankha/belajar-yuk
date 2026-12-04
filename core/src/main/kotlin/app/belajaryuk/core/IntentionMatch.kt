package app.belajaryuk.core

import java.text.Normalizer

private val FORMAT_CHARS = Regex("\\p{Cf}")

// \p{Z} is explicit because \s alone does not match non-breaking spaces on the JVM.
private val SPACE_RUN = Regex("[\\s\\p{Z}]+")

private val APOSTROPHES = Regex("[\u2018\u2019\u02BC]")

// Only these harakat: hamza (U+0654, U+0655) is part of the letter, and \p{Mn} would also drop accents.
private val HARAKAT = Regex("[\u064B-\u0652\u0670]")

/** True when [typed] is a retype of the [expected] intention. A blank intention never matches. */
fun intentionMatches(expected: String, typed: String): Boolean {
    val target = normalize(expected)
    return target.isNotEmpty() && target.equals(normalize(typed), ignoreCase = true)
}

// Format characters go before NFC: one between a letter and its mark would block composition.
private fun normalize(text: String): String =
    Normalizer.normalize(text.replace(FORMAT_CHARS, ""), Normalizer.Form.NFC)
        .replace(HARAKAT, "") // before collapsing spaces: a lone haraka would leave two
        .replace(SPACE_RUN, " ")
        .trim()
        .replace(APOSTROPHES, "'")
        .removeSuffix(".")
        .trim()
