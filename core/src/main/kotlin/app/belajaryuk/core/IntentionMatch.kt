package app.belajaryuk.core

import java.text.Normalizer

private val FORMAT_CHARS = Regex("\\p{Cf}")

// \p{Z} is explicit because \s alone does not match non-breaking spaces on the JVM.
private val SPACE_RUN = Regex("[\\s\\p{Z}]+")

/** True when [typed] is a retype of the [expected] intention. A blank intention never matches. */
fun intentionMatches(expected: String, typed: String): Boolean {
    val target = normalize(expected)
    return target.isNotEmpty() && target.equals(normalize(typed), ignoreCase = true)
}

// Format characters go before NFC: one between a letter and its mark would block composition.
private fun normalize(text: String): String =
    Normalizer.normalize(text.replace(FORMAT_CHARS, ""), Normalizer.Form.NFC)
        .replace(SPACE_RUN, " ")
        .trim()
