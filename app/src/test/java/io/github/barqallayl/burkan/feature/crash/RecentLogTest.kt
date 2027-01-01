package io.github.barqallayl.burkan.feature.crash

import co.touchlab.kermit.Severity
import org.junit.Test
import java.io.IOException
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class RecentLogTest {

    @Test
    fun `only the newest lines are kept, the oldest of them first`() {
        val log = RecentLog(capacity = 2)

        listOf("one", "two", "three").forEach { log.log(Severity.Info, it, "Burkan", null) }

        assertEquals(listOf("Info: two", "Info: three"), log.lines)
    }

    @Test
    fun `a line says what was thrown`() {
        val log = RecentLog()

        log.log(Severity.Warn, "Disconnecting failed", "Burkan", IOException("Stream closed"))

        assertEquals(listOf("Warn: Disconnecting failed (IOException: Stream closed)"), log.lines)
    }

    @Test
    fun `a message of several lines is kept as one`() {
        val log = RecentLog()

        log.log(Severity.Warn, "Run log unreadable\nJSON input: broken", "Burkan", null)

        assertEquals(listOf("Warn: Run log unreadable JSON input: broken"), log.lines)
    }

    @Test
    fun `a line as long as a command's output is cut`() {
        val log = RecentLog()

        log.log(Severity.Error, "x".repeat(10_000), "Burkan", null)

        assertTrue(log.lines.single().length <= 500)
    }
}
