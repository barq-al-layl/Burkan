package io.github.barqallayl.burkan.feature.status.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.dp
import com.composables.icons.materialsymbols.MaterialSymbols
import com.composables.icons.materialsymbols.outlined.Check
import com.composables.icons.materialsymbols.outlined.History
import com.composables.icons.materialsymbols.outlined.Power_settings_new
import io.github.barqallayl.burkan.R
import io.github.barqallayl.burkan.designsystem.AppStyle
import io.github.barqallayl.burkan.designsystem.BurkanIcons
import io.github.barqallayl.burkan.designsystem.LocalAppStyle
import io.github.barqallayl.burkan.designsystem.burkanMotion
import io.github.barqallayl.burkan.designsystem.component.BurkanIconBadge
import io.github.barqallayl.burkan.designsystem.component.BurkanSegment
import io.github.barqallayl.burkan.designsystem.component.BurkanSegmentItem
import io.github.barqallayl.burkan.designsystem.component.GroupGap
import io.github.barqallayl.burkan.designsystem.component.SegmentedColumn
import io.github.barqallayl.burkan.designsystem.component.accentTextColor
import io.github.barqallayl.burkan.feature.apply.data.ApplyRunState
import io.github.barqallayl.burkan.feature.log.model.RunLogEntry
import io.github.barqallayl.burkan.feature.log.ui.RunResultBadge
import io.github.barqallayl.burkan.feature.log.ui.RunSummary
import io.github.barqallayl.burkan.feature.log.ui.failureMessage
import io.github.barqallayl.burkan.feature.status.model.Headline
import java.time.ZoneId

/** Keep the run in focus until the user dismisses it, in either Material layout. */
@Composable
internal fun MaterialDetails(state: HomeState, zone: ZoneId, actions: HomeActions, showError: Boolean) {
    val motion = burkanMotion
    AnimatedVisibility(visible = !state.showsRun, enter = motion.expandInPlace(), exit = motion.shrinkInPlace()) {
        Column {
            Spacer(Modifier.height(GroupGap))
            Details(state, zone, actions, showError)
        }
    }
}

/** A shortcut to Settings. Tapping the value never changes the preference behind the user's back. */
@Composable
internal fun OneUiBootSetting(enabled: Boolean?, onOpenSettings: () -> Unit) {
    if (enabled == null) return
    Spacer(Modifier.height(GroupGap))
    BurkanSegmentItem(
        index = 0,
        count = 1,
        headline = stringResource(R.string.settings_apply_on_boot),
        supporting = stringResource(if (enabled) R.string.value_on else R.string.value_off),
        supportingColor = accentTextColor,
        onClick = onOpenSettings,
        leading = { BurkanIconBadge(MaterialSymbols.Outlined.Power_settings_new) },
    )
}

@Composable
internal fun Details(state: HomeState, zone: ZoneId, actions: HomeActions, showError: Boolean) {
    val motion = burkanMotion
    val oneUi = LocalAppStyle.current == AppStyle.OneUi
    val applyOnBoot = state.applyOnBoot.takeUnless { oneUi }
    // Nothing to start while a run is under way, nor while the phone cannot be asked.
    val idle = state.run == ApplyRunState.Idle && state.status !is StatusState.Failed
    // The way back is offered once there is something to go back from: anything at all on Vulkan.
    val applied = state.headline
    val revertRow = oneUi && (
        applied == Headline.VulkanActive || applied == Headline.PartlyApplied ||
            applied == Headline.WaitingForLock
        )
    val count = 1 + (if (applyOnBoot == null) 0 else 1) + (if (revertRow) 1 else 0)
    // A failed run's reason adds a line to its row: the group grows to take it instead of jumping.
    SegmentedColumn(modifier = Modifier.animateContentSize(motion.settle())) {
        LastRun(state.lastRun, zone, count, actions.onOpenLog, showError)
        if (applyOnBoot != null) {
            ApplyOnBootSwitch(applyOnBoot, count, actions.onApplyOnBoot)
        }
        if (revertRow) {
            BurkanSegmentItem(
                index = count - 1,
                count = count,
                headline = stringResource(R.string.home_revert),
                modifier = Modifier.unavailableUnless(idle),
                onClick = actions.onRevert.takeIf { idle },
                leading = { BurkanIconBadge(BurkanIcons.Undo) },
                trailing = { Icon(BurkanIcons.Next, contentDescription = null) },
            )
        }
    }
}

/**
 * Whether Vulkan is applied by itself after a restart, as a switch, in the Material style: the row flips it, as
 * Settings' own switch does, and says under its name what being on or off means.
 */
@Composable
private fun ApplyOnBootSwitch(checked: Boolean, count: Int, onCheckedChange: (Boolean) -> Unit) {
    val haptics = LocalHapticFeedback.current
    BurkanSegmentItem(
        index = 1,
        count = count,
        headline = stringResource(R.string.settings_apply_on_boot),
        supporting = stringResource(
            if (checked) R.string.home_after_restart_on_text else R.string.home_after_restart_off_text,
        ),
        // A setting that is on is not a selected row: only the switch shows it. The row still reads as a switch.
        modifier = Modifier.semantics(mergeDescendants = true) {
            role = Role.Switch
            toggleableState = ToggleableState(checked)
        },
        onClick = {
            haptics.performHapticFeedback(if (checked) HapticFeedbackType.ToggleOff else HapticFeedbackType.ToggleOn)
            onCheckedChange(!checked)
        },
        leading = { BurkanIconBadge(MaterialSymbols.Outlined.Power_settings_new) },
        trailing = {
            Switch(
                checked = checked,
                onCheckedChange = null,
                thumbContent = {
                    if (checked) {
                        Icon(MaterialSymbols.Outlined.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                },
            )
        },
    )
}

/**
 * A row that does nothing while a run is under way: dimmed, and said to be unavailable to whoever cannot see that.
 */
private fun Modifier.unavailableUnless(available: Boolean): Modifier =
    if (available) this else alpha(STALE_ALPHA).semantics { disabled() }

/** The newest run, as the log shows it. It opens the log. */
@Composable
private fun LastRun(
    run: RunLogEntry?,
    zone: ZoneId,
    count: Int,
    onOpenLog: () -> Unit,
    showError: Boolean,
) {
    if (run == null) {
        BurkanSegmentItem(
            index = 0,
            count = count,
            headline = stringResource(R.string.home_last_run),
            supporting = stringResource(R.string.home_no_runs),
            leading = { BurkanIconBadge(MaterialSymbols.Outlined.History) },
        )
        return
    }
    BurkanSegment(index = 0, count = count, onClick = onOpenLog) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            // As far from its badge as the rows under it are from theirs.
            horizontalArrangement = Arrangement.spacedBy(RunBadgeGap),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RunResultBadge(run.result)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                val reason = run.failureMessage?.takeIf { showError }
                RunSummary(run, zone, reasonShown = reason != null)
                // Only a run that failed has more to say.
                reason?.let { message ->
                    Text(
                        stringResource(message),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
            Icon(
                BurkanIcons.Next,
                contentDescription = stringResource(R.string.home_open_log),
            )
        }
    }
}
