package app.ridgecast.android

import app.ridgecast.android.consent.policiesToAgreeTo
import app.ridgecast.android.content.Block
import app.ridgecast.android.content.BlockKind
import app.ridgecast.android.content.Policy
import app.ridgecast.android.content.Span
import app.ridgecast.android.content.effectiveLine
import app.ridgecast.android.content.parseMarkdown
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.File

class PolicyTest {

    private val v1 = mapOf(Policy.TERMS to "Effective May 1, 2026", Policy.PRIVACY to "Effective May 2, 2026")

    private fun bundled(policy: Policy) = File(System.getProperty("ridgecast.policies"), policy.fileName).readText()

    @Test
    fun `a new user must agree to every policy`() {
        assertEquals(Policy.entries.toSet(), policiesToAgreeTo(current = v1, agreed = emptyMap()))
    }

    @Test
    fun `a user who has agreed is not asked again`() {
        assertEquals(emptySet<Policy>(), policiesToAgreeTo(current = v1, agreed = v1))
    }

    @Test
    fun `only a policy that changed must be agreed to again`() {
        for (policy in Policy.entries) {
            assertEquals(setOf(policy), policiesToAgreeTo(current = v1 + (policy to "Effective June 1, 2026"), agreed = v1))
        }
    }

    @Test
    fun `the bundled policies have a title, an effective date and no leftover marks`() {
        for (policy in Policy.entries) {
            val text = bundled(policy)
            assertTrue(Regex("Effective [A-Z][a-z]+ [0-9]{1,2}, [0-9]{4}").matches(effectiveLine(text)), policy.name)
            val blocks = parseMarkdown(text)
            assertEquals(BlockKind.TITLE, blocks.first().kind)
            for (span in blocks.flatMap { it.spans }) {
                assertTrue(span.text.none { it in "*[]#>" }, "${policy.name}: ${span.text}")
                assertTrue(span.url == null || Regex("(https://|mailto:|sms:).+").matches(span.url), "${span.url}")
            }
        }
    }

    @Test
    fun `the bundled policies are worded for the app, not the website`() {
        val website = Regex("website|web page|request page|this page|this site|browser|posted? it here", RegexOption.IGNORE_CASE)
        for (policy in Policy.entries) assertNull(website.find(bundled(policy))?.value, policy.name)
    }

    @Test
    fun `nothing is lost when a policy is read`() {
        for (policy in Policy.entries) {
            val shown = parseMarkdown(bundled(policy)).joinToString(" ") { block -> block.spans.joinToString("") { it.text } }
            val written = bundled(policy).replace(Regex("""\]\([^)]*\)"""), "").replace(Regex("(?m)^(#+|-|>) "), "")
                .replace("**", "").replace("[", "").trim().replace(Regex("\n+"), " ")
            assertEquals(written, shown)
        }
    }

    @Test
    fun `the About page links to the source code, its sources, the donation page and the map data licenses`() {
        val blocks = parseMarkdown(File(System.getProperty("ridgecast.about"), "about.md").readText())
        val links = blocks.flatMap { it.spans }.mapNotNull { it.url }
        assertEquals(
            listOf(
                "https://github.com/StormoTyler/ridgecast-server",
                "https://www.weather.gov/",
                "https://avalanche.org/",
                "https://ko-fi.com/tylerstormo",
                "https://github.com/evansiroky/timezone-boundary-builder",
                "https://opendatacommons.org/licenses/odbl/1-0/",
                "https://www.openstreetmap.org/copyright",
            ),
            links,
        )
        assertTrue(blocks.flatMap { it.spans }.none { span -> span.text.any { it in "*[]#>" } })
    }

    @Test
    fun `each kind of block and span is read`() {
        assertEquals(
            listOf(
                Block(BlockKind.TITLE, listOf(Span("One"))),
                Block(BlockKind.HEADING, listOf(Span("Two"))),
                Block(BlockKind.SUBHEADING, listOf(Span("Three"))),
                Block(BlockKind.ITEM, listOf(Span("Four", bold = true), Span(" five"))),
                Block(BlockKind.NOTICE, listOf(Span("Six"))),
                Block(BlockKind.PARAGRAPH, listOf(Span("a "), Span("b", url = "https://c"), Span("d", bold = true), Span("."))),
            ),
            parseMarkdown("# One\n\n## Two\n### Three\n- **Four** five\n\n> Six\na [b](https://c)**d**.\n"),
        )
    }
}
