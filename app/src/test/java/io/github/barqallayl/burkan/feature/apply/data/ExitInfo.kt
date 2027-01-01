package io.github.barqallayl.burkan.feature.apply.data

import io.github.barqallayl.burkan.core.shell.PackageName

/** What Android answers to `exit-info` once each package in [crashes] has crashed that many times in native code. */
fun exitInfo(vararg crashes: Pair<PackageName, Int>): String = crashes.joinToString("") { (part, times) ->
    "  package: $part\n" + (1..times).joinToString("") {
        "          timestamp=2026-12-30 18:37:0$it.000 pid=${1000 + it} user=0\n" +
            "          process=$part reason=5 (APP CRASH(NATIVE)) subreason=0 (UNKNOWN) status=6\n"
    }
}
