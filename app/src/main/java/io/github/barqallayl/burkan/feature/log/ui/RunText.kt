package io.github.barqallayl.burkan.feature.log.ui

import android.content.res.Resources
import androidx.annotation.StringRes
import io.github.barqallayl.burkan.R
import io.github.barqallayl.burkan.core.model.Renderer
import io.github.barqallayl.burkan.core.model.RendererStatus
import io.github.barqallayl.burkan.core.ui.durationText
import io.github.barqallayl.burkan.feature.apply.model.ApplyKind
import io.github.barqallayl.burkan.feature.apply.model.RunTrigger
import io.github.barqallayl.burkan.feature.apply.model.StepKind
import io.github.barqallayl.burkan.feature.connection.model.ConnectionRoute
import io.github.barqallayl.burkan.feature.log.model.RunLogEntry
import io.github.barqallayl.burkan.feature.log.model.RunResult

/** Names for the parts of a run, shared by Home, the Log and the exported log. */
@get:StringRes
val ApplyKind.label: Int
    get() = when (this) {
        ApplyKind.Light -> R.string.kind_light
        ApplyKind.Full -> R.string.kind_full
        ApplyKind.OpenApps -> R.string.kind_open_apps
        ApplyKind.Revert -> R.string.kind_revert
    }

/** What a run of this kind is called while it is under way. */
@get:StringRes
val ApplyKind.runningLabel: Int
    get() = when (this) {
        ApplyKind.Light -> R.string.apply_running_light_title
        ApplyKind.Full -> R.string.apply_running_full_title
        ApplyKind.OpenApps -> R.string.apply_running_open_apps_title
        ApplyKind.Revert -> R.string.apply_running_revert_title
    }

@get:StringRes
val RunTrigger.label: Int
    get() = when (this) {
        RunTrigger.Manual -> R.string.trigger_manual
        RunTrigger.Boot -> R.string.trigger_boot
        RunTrigger.AtLock -> R.string.trigger_at_lock
        RunTrigger.External -> R.string.trigger_external
    }

@get:StringRes
val RunResult.label: Int
    get() = when (this) {
        RunResult.Succeeded -> R.string.result_succeeded
        RunResult.Failed -> R.string.result_failed
        RunResult.Cancelled -> R.string.result_cancelled
        RunResult.AlreadyApplied -> R.string.result_already_applied
        RunResult.Postponed -> R.string.result_postponed
    }

/**
 * How the run ended, in words. A run that found nothing to change says "already applied" when it was applying
 * Vulkan, and that there was nothing to do otherwise: going back to OpenGL, or restarting open apps.
 */
@get:StringRes
val RunLogEntry.resultLabel: Int
    get() = when {
        result != RunResult.AlreadyApplied -> result.label
        kind == ApplyKind.Light || kind == ApplyKind.Full -> result.label
        else -> R.string.result_nothing_to_do
    }

/** A renderer's name. */
@get:StringRes
val Renderer.label: Int
    get() = when (this) {
        Renderer.Vulkan -> R.string.renderer_vulkan
        Renderer.OpenGL -> R.string.renderer_opengl
        Renderer.NotDrawn -> R.string.renderer_not_drawn
        Renderer.Unknown -> R.string.renderer_unknown
    }

/** How a run reached the shell. The Wi-Fi address itself is left out: the log is shared. */
@get:StringRes
private val ConnectionRoute.label: Int
    get() = when (this) {
        ConnectionRoute.Loopback -> R.string.log_route_loopback
        ConnectionRoute.WifiAddress -> R.string.log_route_wifi
        ConnectionRoute.Shizuku -> R.string.log_route_shizuku
    }

private data class Reading(@param:StringRes val name: Int, val before: Renderer, val after: Renderer) {
    val changed get() = before != after
    val comparable get() = before.known && after.known
    private val Renderer.known get() = this == Renderer.OpenGL || this == Renderer.Vulkan
}

/** Compare only observed renderers. An undrawn keyboard, for instance, says nothing about a switch. */
internal fun Resources.rendererSummary(run: RunLogEntry): List<String> {
    val before = run.before ?: return emptyList()
    val after = run.after ?: return emptyList()
    val readings = listOf(
        Reading(R.string.home_row_new_apps, before.newApps, after.newApps),
        Reading(R.string.home_row_system_ui, before.systemUi, after.systemUi),
        Reading(R.string.home_row_launcher, before.launcher, after.launcher),
        Reading(R.string.home_row_keyboard, before.keyboard, after.keyboard),
    )
    if (readings.all { it.comparable && !it.changed }) {
        // Restarting an app moves it to the renderer new apps get, which these four readings do not show.
        val restartedApps = run.steps.any { it.kind is StepKind.StopApps }
        return if (restartedApps) emptyList() else listOf(getString(R.string.log_unchanged))
    }

    // Lead with changes. Keep exceptions to the new-app setting, even if they stayed as they were.
    val known = readings.filter { it.comparable }
    val changed = known.filter { it.changed }
    val exceptions = known.filter { !it.changed && (changed.isEmpty() || it.after != after.newApps) }
    val separator = getString(R.string.list_separator)
    return (changed + exceptions).groupBy { it.changed to it.after }.map { (change, parts) ->
        val (switched, renderer) = change
        val names = parts.map { getString(it.name) }
        val subject = names.singleOrNull()
            ?: getString(R.string.log_join_parts, names.dropLast(1).joinToString(separator), names.last())
        getString(if (switched) R.string.log_switched else R.string.log_stayed, subject, getString(renderer.label))
    }
}

internal fun Resources.runReadings(run: RunLogEntry): List<String> = buildList {
    run.before?.let { add(getString(R.string.log_before, surfacesText(it))) }
    run.after?.let { add(getString(R.string.log_after, surfacesText(it))) }
}

/** The file always includes the exact readings. On screen they open separately under Details. */
fun Resources.runDetailLines(run: RunLogEntry, includeReadings: Boolean = true): List<String> = buildList {
    run.preparing?.let { add(getString(R.string.log_preparing, durationText(it))) }
    run.route?.let { add(getString(it.label)) }
    if (includeReadings) addAll(runReadings(run))
    run.behind?.let { count ->
        // Left on the renderer new apps were moved off, named where the run read where they went.
        val leftOn = when (run.after?.newApps) {
            Renderer.Vulkan -> Renderer.OpenGL
            Renderer.OpenGL -> Renderer.Vulkan
            else -> null
        }
        add(
            if (leftOn == null) {
                getQuantityString(R.plurals.log_behind, count, count)
            } else {
                getQuantityString(R.plurals.log_behind_on, count, count, getString(leftOn.label))
            },
        )
    }
}

private fun Resources.surfacesText(status: RendererStatus): String = getString(
    R.string.log_surfaces,
    getString(status.newApps.label),
    getString(status.systemUi.label),
    getString(status.launcher.label),
    getString(status.keyboard.label),
)
