package app.ridgecast.android.content

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp

/** A Markdown text. [onLink] is called with the address of a link that is tapped. */
@Composable
fun MarkdownView(text: String, onLink: (String) -> Unit, modifier: Modifier = Modifier) {
    val blocks = remember(text) { parseMarkdown(text) }
    val type = MaterialTheme.typography
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        for (block in blocks) {
            when (block.kind) {
                BlockKind.TITLE -> Heading(block.spans, type.headlineMedium, onLink)
                BlockKind.HEADING -> Heading(block.spans, type.titleLarge, onLink)
                BlockKind.SUBHEADING -> Heading(block.spans, type.titleMedium, onLink)
                BlockKind.PARAGRAPH -> SpanText(block.spans, type.bodyMedium, onLink)
                BlockKind.ITEM -> Row {
                    Text("\u2022", style = type.bodyMedium, modifier = Modifier.padding(horizontal = 8.dp))
                    SpanText(block.spans, type.bodyMedium, onLink)
                }
                BlockKind.NOTICE -> Card(Modifier.fillMaxWidth()) {
                    SpanText(block.spans, type.bodyLarge, onLink, Modifier.padding(16.dp))
                }
            }
        }
    }
}

@Composable
private fun Heading(spans: List<Span>, style: TextStyle, onLink: (String) -> Unit) {
    SpanText(spans, style, onLink, Modifier.padding(top = 8.dp).semantics { heading() })
}

@Composable
private fun SpanText(spans: List<Span>, style: TextStyle, onLink: (String) -> Unit, modifier: Modifier = Modifier) {
    val linkStyle = SpanStyle(MaterialTheme.colorScheme.primary, textDecoration = TextDecoration.Underline)
    val text = buildAnnotatedString {
        for (span in spans) {
            when {
                span.url != null ->
                    withLink(LinkAnnotation.Clickable(span.url, TextLinkStyles(linkStyle)) { onLink(span.url) }) {
                        append(span.text)
                    }
                span.bold -> withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(span.text) }
                else -> append(span.text)
            }
        }
    }
    Text(text, style = style, modifier = modifier)
}
