package io.github.barqallayl.burkan.feature.apply.data

import io.github.barqallayl.burkan.core.shell.PackageName
import io.github.barqallayl.burkan.core.shell.ShellCommands
import io.github.barqallayl.burkan.core.shell.ShellExecutor
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration.Companion.seconds

/**
 * Whether [parts] of the phone keep crashing since a run began to put them on Vulkan. How well Vulkan works is up to
 * the phone's graphics driver: with one that is broken the launcher or System UI crashes as soon as it draws, starts
 * again and crashes again, and the phone cannot be used. Android's record of why processes ended tells such a crash
 * from the ones Burkan causes itself.
 *
 * A phone that does not give that record never crashes here: the run then goes by the renderers alone.
 */
class CrashWatch(private val shell: ShellExecutor, private val parts: List<PackageName>) {

    private var before: Map<PackageName, Set<String>>? = null

    /** Before the first step: crashes from earlier are not this run's. */
    suspend fun begin() {
        before = crashes()
    }

    /**
     * The parts that have crashed [REPEATS] times since [begin]; empty while none has. Once can be chance, so after a
     * first crash it goes on looking for a few seconds. So it does when [suspicious], when something else says that a
     * part has not come up.
     */
    suspend fun crashing(suspicious: Boolean = false): Set<PackageName> {
        val before = before ?: return emptySet()
        repeat(LOOKS) { look ->
            if (look > 0) delay(PAUSE)
            val since = crashes()?.mapValues { (part, crashes) -> crashes - before[part].orEmpty() }
                ?: return emptySet()
            val repeated = since.filterValues { it.size >= REPEATS }.keys
            if (repeated.isNotEmpty()) return repeated
            if (!suspicious && since.values.all { it.isEmpty() }) return emptySet()
        }
        return emptySet()
    }

    /**
     * [crashing], for a run that has just been cancelled. The user may have cancelled it because the phone is crashing,
     * so this is not cancelled with it, and given up when the phone does not answer within [ANSWERS_WITHIN].
     */
    suspend fun crashingThoughCancelled(): Set<PackageName> =
        withContext(NonCancellable) { withTimeoutOrNull(ANSWERS_WITHIN) { crashing() } }.orEmpty()

    /** Null when the phone could not be asked. */
    private suspend fun crashes(): Map<PackageName, Set<String>>? =
        shell.run(ShellCommands.exitInfo(parts)).getOrNull()?.let { parseNativeCrashes(it.stdout) }

    companion object {
        const val REPEATS = 2
        const val LOOKS = 5
        val PAUSE = 1.seconds
        val ANSWERS_WITHIN = 10.seconds
    }
}
