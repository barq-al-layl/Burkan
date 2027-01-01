package io.github.barqallayl.burkan.feature.crash

import android.content.Context
import android.os.Build
import io.github.barqallayl.burkan.core.ui.ReportStamp
import io.github.barqallayl.burkan.core.ui.ownPackageInfo
import java.io.File
import java.time.ZoneId
import kotlin.time.Instant
import kotlin.time.toJavaInstant

/** What a crash report says about where it came from. */
data class CrashSource(
    val appVersion: String,
    val versionCode: Long,
    val manufacturer: String,
    val model: String,
    val androidRelease: String,
    val sdk: Int,
)

/**
 * A crash as the text of a report: where it came from, when, on which thread, then the error with its causes, as
 * Java writes them, and [recentLog], what the app logged before it. It holds nothing else: no settings, and nothing read
 * from the phone beyond its model and Android version. What the error and the log quote goes in without its private parts
 * ([withoutPrivateParts]). A trace too long to be worth sending whole is cut at [MAX_TRACE_CHARS].
 *
 * [source] is null when the phone would not say it, which is no reason to lose the rest.
 */
fun crashReportText(
    error: Throwable,
    thread: String,
    source: CrashSource?,
    at: Instant,
    zone: ZoneId,
    recentLog: List<String> = emptyList(),
): String = buildString {
    if (source == null) {
        appendLine("Burkan crash report (its version and the phone could not be read)")
    } else {
        appendLine("Burkan ${source.appVersion} (${source.versionCode}) crash report")
        appendLine(
            "Device: ${source.manufacturer} ${source.model}, Android ${source.androidRelease} (SDK ${source.sdk})",
        )
    }
    appendLine("Time: ${ReportStamp.withZone(zone).format(at.toJavaInstant())}")
    appendLine("Thread: $thread")
    appendLine()
    // Before the cut, which could otherwise leave half of something private.
    val trace = error.stackTraceToString().trimEnd().withoutPrivateParts()
    if (trace.length > MAX_TRACE_CHARS) {
        appendLine(trace.take(MAX_TRACE_CHARS))
        appendLine(CUT_MARK)
    } else {
        appendLine(trace)
    }
    if (recentLog.isNotEmpty()) {
        appendLine()
        appendLine("Logged before it, the newest last:")
        recentLog.forEach { appendLine(it.withoutPrivateParts()) }
    }
}

/**
 * The one crash report the app keeps: the newest. The process that crashed writes it and the crash screen's reads
 * it. It is in the cache, so Android clears it away by itself.
 */
class CrashReportFile(context: Context) {

    private val file: File = File(File(context.cacheDir, FOLDER), NAME)

    fun write(text: String) {
        file.parentFile?.mkdirs()
        file.writeText(text)
    }

    /** Null when there is no report, or it cannot be read. */
    fun read(): String? = runCatching { file.takeIf { it.isFile }?.readText() }.getOrNull()

    private companion object {
        const val FOLDER = "crash"
        const val NAME = "burkan-crash.txt"
    }
}

fun Context.crashSource(): CrashSource {
    val info = ownPackageInfo()
    return CrashSource(
        appVersion = info.versionName.orEmpty(),
        versionCode = info.longVersionCode,
        manufacturer = Build.MANUFACTURER,
        model = Build.MODEL,
        androidRelease = Build.VERSION.RELEASE,
        sdk = Build.VERSION.SDK_INT,
    )
}

/** Shared as text, which has to fit in what one app may hand another. */
private const val MAX_TRACE_CHARS = 40_000
private const val CUT_MARK = "… (cut short)"
