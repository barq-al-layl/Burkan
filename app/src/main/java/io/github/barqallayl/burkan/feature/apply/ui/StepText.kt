package io.github.barqallayl.burkan.feature.apply.ui

import android.content.res.Resources
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import io.github.barqallayl.burkan.R
import io.github.barqallayl.burkan.feature.apply.data.RunPhase
import io.github.barqallayl.burkan.feature.apply.model.RestoredSetting
import io.github.barqallayl.burkan.feature.apply.model.StepKind

/** A step or phase in words: a string, or a plural with its count. Shared by the notification, Home and the Log. */
class StepLabel(val resource: Int, val count: Int? = null)

fun StepKind.label(): StepLabel = when (this) {
    StepKind.SetRenderer -> StepLabel(R.string.step_set_renderer)
    StepKind.ClearRenderer -> StepLabel(R.string.step_clear_renderer)
    is StepKind.StopApps -> StepLabel(R.plurals.step_stop_apps, count)
    StepKind.RestartSystemUi -> StepLabel(R.string.step_restart_system_ui)
    StepKind.RestartLauncher -> StepLabel(R.string.step_restart_launcher)
    is StepKind.RelaunchApps -> StepLabel(R.plurals.step_relaunch_apps, count)
    StepKind.RestartKeyboard -> StepLabel(R.string.step_restart_keyboard)
    StepKind.GoBack -> StepLabel(R.string.step_go_back)
    is StepKind.RestoreSetting -> StepLabel(
        when (setting) {
            RestoredSetting.AutoRotation -> R.string.step_restore_auto_rotation
            RestoredSetting.AccessibilityServices -> R.string.step_restore_accessibility
            RestoredSetting.EdgeEnabled -> R.string.step_restore_edge_enabled
            RestoredSetting.EdgePanels -> R.string.step_restore_edge_panels
        },
    )
}

fun RunPhase.label(): StepLabel = when (this) {
    RunPhase.Connecting -> StepLabel(R.string.phase_connecting)
    RunPhase.ConnectingToShizuku -> StepLabel(R.string.phase_connecting_shizuku)
    RunPhase.Reading -> StepLabel(R.string.phase_reading)
    is RunPhase.Step -> kind.progressLabel()
    RunPhase.Checking -> StepLabel(R.string.phase_checking)
}

/** A step as it is under way: what is happening, where [label] names the step as a line of a list. */
private fun StepKind.progressLabel(): StepLabel = when (this) {
    StepKind.SetRenderer -> StepLabel(R.string.phase_set_renderer)
    StepKind.ClearRenderer -> StepLabel(R.string.phase_clear_renderer)
    is StepKind.StopApps -> StepLabel(R.plurals.phase_close_apps, count)
    // Said while it happens, so the lock screen it brings up is no surprise.
    StepKind.RestartSystemUi -> StepLabel(R.string.phase_restart_system_ui)
    StepKind.RestartLauncher -> StepLabel(R.string.phase_restart_launcher)
    is StepKind.RelaunchApps -> StepLabel(R.plurals.phase_reopen_apps, count)
    StepKind.RestartKeyboard -> StepLabel(R.string.phase_restart_keyboard)
    StepKind.GoBack -> StepLabel(R.string.phase_go_back)
    is StepKind.RestoreSetting -> StepLabel(
        when (setting) {
            RestoredSetting.AutoRotation -> R.string.phase_restore_auto_rotation
            RestoredSetting.AccessibilityServices -> R.string.phase_restore_accessibility
            RestoredSetting.EdgeEnabled -> R.string.phase_restore_edge_enabled
            RestoredSetting.EdgePanels -> R.string.phase_restore_edge_panels
        },
    )
}

/**
 * A phase as a line of a checklist, worded as the steps are: what is done, not what is going on. [label] is for
 * saying what a run is at while it is at it.
 */
fun RunPhase.stepLabel(): StepLabel = when (this) {
    RunPhase.Connecting -> StepLabel(R.string.step_connect)
    RunPhase.ConnectingToShizuku -> StepLabel(R.string.step_connect_shizuku)
    RunPhase.Reading -> StepLabel(R.string.step_read)
    is RunPhase.Step -> kind.label()
    RunPhase.Checking -> StepLabel(R.string.step_check)
}

fun Resources.text(label: StepLabel): String =
    label.count?.let { getQuantityString(label.resource, it, it) } ?: getString(label.resource)

@Composable
fun StepLabel.text(): String = count?.let { pluralStringResource(resource, it, it) } ?: stringResource(resource)
