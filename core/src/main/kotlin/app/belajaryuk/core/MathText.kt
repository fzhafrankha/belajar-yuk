package app.belajaryuk.core

/**
 * The LaTeX to draw for a line that holds `$...$` or `$$...$$`, or null for a plain line. A `$` opens only before a
 * non-space and closes only after one and not before a digit, so prices stay text.
 */
fun latexLine(line: String): String? {
    val math = MATH.findAll(line).toList()
    if (math.isEmpty()) return null
    val latex = StringBuilder()
    var from = 0
    fun words(until: Int) {
        val part = line.substring(from, until)
        if (part.isNotBlank()) latex.append("\\text{").append(part.replace(SPECIAL) { "\\" + it.value }).append('}')
    }
    for (match in math) {
        words(match.range.first)
        latex.append(match.groups[1]?.value ?: match.groups[2]!!.value)
        from = match.range.last + 1
    }
    words(line.length)
    return latex.toString()
}

private val MATH = Regex("""(?<!\\)(?:\$\$\s*(\S(?:.*?\S)??)\s*\$\$|\$(?![\s$])((?:\\.|[^$\\])*?(?<!\s))\$(?!\d))""")
private val SPECIAL = Regex("""[{}#%&_$]""")
