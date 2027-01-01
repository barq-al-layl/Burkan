package io.github.barqallayl.burkan

import org.junit.Test
import kotlin.test.assertEquals

/**
 * A library updated ahead of the BOM can raise one of the two alone. Everything compiles, every other test passes, and
 * the app crashes at the first drag.
 */
class ComposeVersionsTest {

    @Test
    fun `Compose UI and Foundation are of one version`() {
        assertEquals(versionOf("androidx.compose.ui_ui"), versionOf("androidx.compose.foundation_foundation"))
    }

    private fun versionOf(library: String): String =
        checkNotNull(javaClass.getResource("/META-INF/$library.version")) { "$library says no version" }
            .readText()
            .trim()
}
