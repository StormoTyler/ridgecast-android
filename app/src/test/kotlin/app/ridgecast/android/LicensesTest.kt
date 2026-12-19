package app.ridgecast.android

import app.ridgecast.android.content.parseMarkdown
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.File

class LicensesTest {

    private val text = File(property("ridgecast.licenses")).readText()

    private val groups = property("ridgecast.libraryGroups").split(",")

    private fun property(name: String): String = checkNotNull(System.getProperty(name)) { "$name was not set by the build" }

    /**
     * The library name on the licenses page for each Maven group in the release build, found by the
     * longest group that matches. Before adding one, check that its license is Apache 2.0, or add its
     * license to the page as well.
     */
    private val names = mapOf(
        "androidx" to "AndroidX and Jetpack Compose",
        "org.jetbrains.kotlin" to "Kotlin standard library",
        "org.jetbrains.kotlinx" to "kotlinx.coroutines and kotlinx.serialization",
        "org.jetbrains" to "JetBrains Java Annotations",
        "com.google.guava" to "Guava ListenableFuture",
        "org.jspecify" to "JSpecify",
    )

    private fun nameOf(group: String): String? =
        names.keys.filter { group == it || group.startsWith("$it.") }.maxByOrNull { it.length }?.let(names::getValue)

    @Test
    fun `every library in the release build is listed`() {
        assertTrue("androidx.compose.ui" in groups, "the release build's libraries were not found: $groups")
        val listed = parseMarkdown(text).flatMap { it.spans }.filter { it.bold }.map { it.text }
        for (group in groups) {
            val name = nameOf(group)
            assertTrue(name != null && name in listed, "$group is in the release build but not on the licenses page")
        }
    }

    @Test
    fun `only libraries in the release build are listed`() {
        val listed = parseMarkdown(text).flatMap { it.spans }.filter { it.bold }.map { it.text }
        assertEquals(groups.mapNotNull(::nameOf).toSet(), listed.toSet())
    }

    @Test
    fun `the license is printed in full and read without leftover marks`() {
        assertTrue(text.contains("Apache License Version 2.0, January 2004"))
        assertTrue(text.trimEnd().endsWith("END OF TERMS AND CONDITIONS"))
        for (number in 1..9) assertTrue(Regex("(?m)^$number\\. ").containsMatchIn(text), "section $number")
        val spans = parseMarkdown(text).flatMap { it.spans }
        assertTrue(spans.none { span -> span.text.any { it in "*[]#>" } })
    }
}
