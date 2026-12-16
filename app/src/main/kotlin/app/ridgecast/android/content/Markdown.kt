package app.ridgecast.android.content

/** One paragraph, heading or list item of a Markdown text. */
data class Block(val kind: BlockKind, val spans: List<Span>)

enum class BlockKind(val start: String) {
    TITLE("# "), HEADING("## "), SUBHEADING("### "), ITEM("- "), NOTICE("> "), PARAGRAPH("")
}

/** A piece of text that looks the same throughout. [url] is where it leads, if it is a link. */
data class Span(val text: String, val bold: Boolean = false, val url: String? = null)

// **bold** or [text](url)
private val special = Regex("""\*\*(.+?)\*\*|\[(.+?)]\((.+?)\)""")

/**
 * Reads the small part of Markdown that shared/tools/update_policies.py writes, with each block on
 * one line.
 */
fun parseMarkdown(text: String): List<Block> = text.lines().filter { it.isNotBlank() }.map { line ->
    val kind = BlockKind.entries.first { line.startsWith(it.start) }
    Block(kind, parseSpans(line.removePrefix(kind.start)))
}

private fun parseSpans(text: String): List<Span> {
    val matches = special.findAll(text).toList()
    // the plain text between the matches starts where one ends and stops where the next begins
    val starts = listOf(0) + matches.map { it.range.last + 1 }
    val ends = matches.map { it.range.first } + text.length
    val plain = starts.zip(ends) { start, end -> Span(text.substring(start, end)) }
    val marked = matches.map { match ->
        val (bold, label, url) = match.destructured
        if (bold.isNotEmpty()) Span(bold, bold = true) else Span(label, url = url)
    }
    return plain.flatMapIndexed { i, span -> listOfNotNull(span, marked.getOrNull(i)) }.filter { it.text.isNotEmpty() }
}
