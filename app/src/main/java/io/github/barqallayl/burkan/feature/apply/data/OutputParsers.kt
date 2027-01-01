package io.github.barqallayl.burkan.feature.apply.data

import io.github.barqallayl.burkan.core.shell.PackageName
import io.github.barqallayl.burkan.core.shell.parseComponentPackage

/*
 * Parsers for the shell output formats in docs/device-notes.md. Each takes the raw stdout and returns domain
 * values; raw output goes no further than this package.
 */

/** `pm list packages`: one `package:<name>` per line. Lines that are not a valid package name are skipped. */
fun parsePackageList(stdout: String): List<PackageName> =
    stdout.lineSequence()
        .map { it.trim() }
        .filter { it.startsWith(PACKAGE_PREFIX) }
        .mapNotNull { PackageName.parse(it.removePrefix(PACKAGE_PREFIX)) }
        .distinct()
        .toList()

/** `ime list -s`: one component per line; the package is the part before `/`. */
fun parseInputMethodPackages(stdout: String): Set<PackageName> =
    stdout.lineSequence().mapNotNull(::parseComponentPackage).toSet()

/**
 * `dumpsys wallpaper`: the first line containing `mWallpaperComponent=`. The first `ComponentInfo{` in the dump is
 * `mDefaultWallpaperComponent`, which is always SystemUI's image wallpaper, so it must not be used.
 */
fun parseWallpaperPackage(stdout: String): PackageName? =
    stdout.lineSequence()
        .firstOrNull { WALLPAPER_MARKER in it }
        ?.substringAfter(WALLPAPER_MARKER)
        ?.let { between(it, COMPONENT_START, "/") }
        ?.let(PackageName::parse)

/**
 * `dumpsys activity processes`: the [candidates] that appear in the dump as a whole token. Splitting on everything
 * that cannot be in a package name keeps `com.android.settings` from matching inside
 * `com.android.settings.intelligence`, and reads the dump once rather than once per package.
 */
fun parseRunningPackages(stdout: String, candidates: Set<PackageName>): Set<PackageName> {
    val byName = candidates.associateBy { it.value }
    return stdout.splitToSequence(NOT_IN_PACKAGE_NAME).mapNotNull { byName[it] }.toSet()
}

/**
 * `dumpsys activity processes`: the packages at work in a foreground service, from the list of processes by recent use.
 * Each of its lines gives the process's state, `FGS` for one of these, and then its id and name, `package` or
 * `package:process`.
 */
fun parseForegroundServicePackages(stdout: String): Set<PackageName> =
    stdout.lineSequence()
        .mapNotNull { FOREGROUND_SERVICE_PROCESS.find(it) }
        .mapNotNull { PackageName.parse(it.groupValues[1]) }
        .toSet()

/**
 * `dumpsys activity recents`: the package of each task the recent apps show, which is what the user has opened and not
 * swiped away. The home app's own tasks are left out. Empty when the dump lists none.
 */
fun parseRecentPackages(stdout: String): Set<PackageName> {
    val packages = mutableSetOf<PackageName>()
    var isHome = false
    for (line in stdout.lineSequence()) {
        if (RECENT_TASK in line) isHome = HOME_TASK in line
        if (!isHome && RECENT_COMPONENT in line) {
            parseComponentPackage(line.substringAfter(RECENT_COMPONENT))?.let(packages::add)
        }
    }
    return packages
}

/** The packages behind the widgets in use: their providers, and the apps hosting them. */
data class WidgetPackages(val providers: Set<PackageName>, val hosts: Set<PackageName>)

/**
 * `dumpsys appwidget`: top-level sections start in column 0. Providers in use are the `provider=` lines of
 * `Widgets:`; hosts are the `hostId=HostId` lines of `Hosts:`.
 */
fun parseWidgetPackages(stdout: String): WidgetPackages {
    val providers = mutableSetOf<PackageName>()
    val hosts = mutableSetOf<PackageName>()
    var section = ""
    stdout.lineSequence().forEach { line ->
        if (line.isNotEmpty() && !line.first().isWhitespace()) {
            section = line.trimEnd()
        } else if (section == "Widgets:" && "provider=" in line) {
            between(line, COMPONENT_START, "/")?.let(PackageName::parse)?.let(providers::add)
        } else if (section == "Hosts:" && "hostId=HostId" in line) {
            between(line, "pkg:", "}")?.let(PackageName::parse)?.let(hosts::add)
        }
    }
    return WidgetPackages(providers = providers, hosts = hosts)
}

private fun between(text: String, start: String, end: String): String? {
    val from = text.indexOf(start).takeIf { it >= 0 }?.plus(start.length) ?: return null
    val to = text.indexOf(end, startIndex = from).takeIf { it >= 0 } ?: return null
    return text.substring(from, to)
}

/**
 * `dumpsys activity exit-info <package>`, for one package after another: the crashes in native code among the ends it
 * lists, by package, each as the line that says when it was and which process. An `am crash` is listed as an
 * exception (reason 4) and a `force-stop` as asked for by the user (10), so neither is counted. A native crash is
 * reason 5, or, when Android hears of the process's death before it hears of the crash, 2 with the signal that ended
 * it.
 */
fun parseNativeCrashes(stdout: String): Map<PackageName, Set<String>> {
    val crashes = mutableMapOf<PackageName, MutableSet<String>>()
    var current: MutableSet<String>? = null
    var time = ""
    for (line in stdout.lineSequence().map { it.trim() }) {
        when {
            line.startsWith(EXIT_PACKAGE) ->
                current = PackageName.parse(line.removePrefix(EXIT_PACKAGE).trim())
                    ?.let { crashes.getOrPut(it, ::mutableSetOf) }

            line.startsWith(EXIT_TIME) -> time = line
            line.startsWith(EXIT_PROCESS) && isNativeCrash(line) -> current?.add(time)
        }
    }
    return crashes
}

private fun isNativeCrash(line: String): Boolean = isNativeCrash(
    reason = EXIT_REASON.find(line)?.groupValues?.get(1)?.toIntOrNull(),
    signal = EXIT_STATUS.find(line)?.groupValues?.get(1)?.toIntOrNull(),
)

/** [reason] and [signal] are `ApplicationExitInfo`'s, as numbers. */
internal fun isNativeCrash(reason: Int?, signal: Int?): Boolean =
    reason == CRASHED_NATIVELY || (reason == SIGNALED && signal in CRASH_SIGNALS)

private const val EXIT_PACKAGE = "package: "
private const val EXIT_TIME = "timestamp="
private const val EXIT_PROCESS = "process="
private val EXIT_REASON = Regex("""\breason=(\d+)""")
private val EXIT_STATUS = Regex("""\bstatus=(\d+)""")

/** `ApplicationExitInfo.REASON_SIGNALED` and `REASON_CRASH_NATIVE`. */
private const val SIGNALED = 2
private const val CRASHED_NATIVELY = 5

/** SIGILL, SIGABRT, SIGBUS, SIGFPE and SIGSEGV: a fault of the process's own, not a SIGKILL from outside it. */
private val CRASH_SIGNALS = setOf(4, 6, 7, 8, 11)

private val FOREGROUND_SERVICE_PROCESS = Regex("""^\s*(?:Proc|PERS) #\s*\d+: .*?/FGS\b.*? \d+:([A-Za-z0-9_.]+)""")
private const val RECENT_TASK = "* Recent #"
private const val HOME_TASK = " type=home"
private const val RECENT_COMPONENT = "mActivityComponent="

private const val PACKAGE_PREFIX = "package:"
private const val WALLPAPER_MARKER = "mWallpaperComponent="
private const val COMPONENT_START = "ComponentInfo{"
private val NOT_IN_PACKAGE_NAME = Regex("[^A-Za-z0-9_.]+")
