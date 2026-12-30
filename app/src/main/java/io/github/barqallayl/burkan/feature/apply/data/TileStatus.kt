package io.github.barqallayl.burkan.feature.apply.data

import io.github.barqallayl.burkan.feature.apply.model.ApplyKind
import io.github.barqallayl.burkan.feature.apply.model.StepKind
import io.github.barqallayl.burkan.feature.log.model.RunLogEntry
import io.github.barqallayl.burkan.feature.log.model.RunResult
import kotlin.time.Instant

/** What the Quick Settings tile shows. */
enum class TileStatus {
    /** Vulkan was applied since the phone started, and not undone since. */
    Active,

    /** New apps already use Vulkan. System UI will switch at the next lock. */
    WaitingForLock,

    /** Nothing was applied since the phone started, or the last word was going back to OpenGL. */
    Inactive,

    /** A run is under way. */
    Busy,

    /** Setup is not done: there is nothing the tile could start. */
    Unavailable,
}

/**
 * The tile's state, from what the app has kept: the log, and whether System UI is left for the next lock
 * ([waitingForLock]), which a run that otherwise succeeded can leave behind it. Asking the phone itself needs a
 * connection, which is too much for a tile that is redrawn whenever the shade opens; and the renderer goes back to
 * OpenGL at every restart, so a run only counts if it began after [bootedAt]. [runs] is newest first.
 *
 * A run that restarted only the open apps changed nothing about which renderer is set, and is passed over. So is one
 * that failed, unless Vulkan's crashes made it go back to OpenGL: that is as much the last word as going back by hand.
 */
fun tileStatus(
    runs: List<RunLogEntry>,
    running: Boolean,
    setupComplete: Boolean,
    waitingForLock: Boolean,
    bootedAt: Instant,
): TileStatus {
    if (!setupComplete) return TileStatus.Unavailable
    if (running) return TileStatus.Busy
    val last = runs.firstOrNull { run ->
        run.startedAt >= bootedAt && run.kind != ApplyKind.OpenApps &&
            (run.result in LEFT_ON_ITS_TARGET || run.wentBack)
    }
    return when {
        last == null || last.kind == ApplyKind.Revert || last.wentBack -> TileStatus.Inactive
        waitingForLock -> TileStatus.WaitingForLock
        else -> TileStatus.Active
    }
}

private val LEFT_ON_ITS_TARGET = setOf(RunResult.Succeeded, RunResult.AlreadyApplied, RunResult.Postponed)

private val RunLogEntry.wentBack: Boolean get() = steps.any { it.kind == StepKind.GoBack }
