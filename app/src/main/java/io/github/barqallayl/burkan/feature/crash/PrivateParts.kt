package io.github.barqallayl.burkan.feature.crash

/**
 * This text without what a crash report must not carry to wherever it is pasted: the phone's addresses on its network,
 * which a failed connection names, and anything that has the look of a key, a long run of letters and digits. An
 * exception quotes text the app never wrote, so it goes by the shape. The phone's own loopback address stays, since which
 * of the two was tried is what a reader wants to know; so do the frames, and the id R8 leaves in them to undo its renaming.
 */
internal fun String.withoutPrivateParts(): String = this
    .replace(IP_V4, HIDDEN_ADDRESS)
    .replace(IP_V6, HIDDEN_ADDRESS)
    .replace(LONG_RUN) { run -> if (run.value.looksLikeAKey()) HIDDEN else run.value }

/** The digit tells a key from a long name in a trace, which has none, where a key or a hash almost always does. */
private fun String.looksLikeAKey(): Boolean =
    any(Char::isDigit) && any(Char::isLetter) && !startsWith(R8_MAP_ID)

private const val HIDDEN = "<hidden>"
private const val HIDDEN_ADDRESS = "<address>"
private const val R8_MAP_ID = "r8-map-id-"

private val IP_V4 = Regex("""(?<![\w.])(?!127\.)(?:\d{1,3}\.){3}\d{1,3}(?![\w.]*\w)""")

/** Whole, or shortened with `::`, and with the network it is on. A time of day has neither. */
private val IP_V6 = Regex(
    """(?<![\w:])(?!::1(?!\w))""" +
        """(?:(?:[0-9a-f]{1,4}:){7}[0-9a-f]{1,4}|""" +
        """(?:[0-9a-f]{1,4}(?::[0-9a-f]{1,4})*)?::[0-9a-f]{1,4}(?::[0-9a-f]{1,4})*)""" +
        """(?:%\w+)?(?!\w)""",
    RegexOption.IGNORE_CASE,
)

/** No `/` and no `.`: a path and a package's name are made of short parts, and must not join into one run. */
private val LONG_RUN = Regex("""[A-Za-z0-9_+=-]{32,}""")
