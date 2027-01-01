package io.github.barqallayl.burkan.feature.crash

import co.touchlab.kermit.LogWriter
import co.touchlab.kermit.Severity
import java.util.concurrent.atomic.AtomicReference

/**
 * Keeps the last [capacity] lines the app logged, for a crash report to end with: a trace says where the app died, and
 * the lines before it what it was doing. They are kept in memory alone, as they were logged; the report hides what is
 * private in them ([withoutPrivateParts]).
 */
class RecentLog(private val capacity: Int = 50) : LogWriter() {

    // Replaced whole at each line: any thread may log, and the one that is dying reads it.
    private val kept = AtomicReference<List<String>>(emptyList())

    /** The oldest first. */
    val lines: List<String> get() = kept.get()

    override fun log(severity: Severity, message: String, tag: String, throwable: Throwable?) {
        val cause = throwable?.let { " (${it::class.simpleName}: ${it.message})" }.orEmpty()
        val line = "$severity: $message$cause".replace('\n', ' ').take(MAX_LINE_CHARS)
        kept.updateAndGet { before -> (before + line).takeLast(capacity) }
    }

    private companion object {
        /** An exception's message can be a whole command's output. */
        const val MAX_LINE_CHARS = 500
    }
}
