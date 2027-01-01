package io.github.barqallayl.burkan.feature.status.ui

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.composables.icons.materialsymbols.MaterialSymbols
import com.composables.icons.materialsymbols.outlined.Apps
import com.composables.icons.materialsymbols.outlined.More_vert
import com.composables.icons.materialsymbols.outlined.Refresh
import com.composables.icons.materialsymbols.outlined.Verified_user
import io.github.barqallayl.burkan.R
import io.github.barqallayl.burkan.core.model.Renderer
import io.github.barqallayl.burkan.core.shell.PackageName
import io.github.barqallayl.burkan.core.ui.AppIcon
import io.github.barqallayl.burkan.core.ui.IconLoader
import io.github.barqallayl.burkan.designsystem.AppStyle
import io.github.barqallayl.burkan.designsystem.BurkanIcons
import io.github.barqallayl.burkan.designsystem.LocalAppStyle
import io.github.barqallayl.burkan.designsystem.burkanMotion
import io.github.barqallayl.burkan.designsystem.component.BurkanIconBadge
import io.github.barqallayl.burkan.designsystem.component.BurkanIconButton
import io.github.barqallayl.burkan.designsystem.component.BurkanSegmentChoice
import io.github.barqallayl.burkan.designsystem.component.BurkanSegmentItem
import io.github.barqallayl.burkan.designsystem.component.BurkanSheetActions
import io.github.barqallayl.burkan.designsystem.component.BurkanSheetHeader
import io.github.barqallayl.burkan.designsystem.component.GroupGap
import io.github.barqallayl.burkan.designsystem.component.ScreenMargin
import io.github.barqallayl.burkan.designsystem.component.SegmentedColumn
import io.github.barqallayl.burkan.feature.apply.model.RestartScope
import io.github.barqallayl.burkan.feature.status.model.BehindApp

/**
 * The open apps that are behind, by name, each ticked to be restarted, and the offer to restart the ticked ones:
 * only these, where "Restart all apps" would close everything. [renderer] is the one they are still on. Nothing is
 * restarted until the button is tapped, so a tap on a row never loses what an app holds unsaved. Keeping an app out
 * of every restart is in each row's menu, in words. The list scrolls under the buttons, which stay in reach.
 */
@Composable
internal fun ColumnScope.BehindSheet(
    apps: List<BehindApp>,
    renderer: Renderer,
    onConfirm: (Set<PackageName>) -> Unit,
    onDismiss: () -> Unit,
    icon: IconLoader = IconLoader.None,
    snackbarHost: @Composable (Modifier) -> Unit = {},
    onKeep: (PackageName) -> Unit = {},
) {
    // Every app is ticked to begin with; an app that leaves the list leaves the ticks with it.
    var unticked by rememberSaveable { mutableStateOf(emptySet<String>()) }
    val ticked = apps.map { it.packageName }.filterNot { it.value in unticked }.toSet()
    Column(
        modifier = Modifier
            .weight(1f, fill = false)
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = ScreenMargin),
        verticalArrangement = Arrangement.spacedBy(GroupGap),
    ) {
        BurkanSheetHeader(
            stringResource(R.string.home_behind_title, stringResource(renderer.nameRes)),
            modifier = Modifier.padding(horizontal = 8.dp),
            icon = MaterialSymbols.Outlined.Apps,
        )
        Text(
            stringResource(R.string.home_behind_text),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(horizontal = 8.dp),
        )
        SegmentedColumn {
            apps.forEachIndexed { index, app ->
                val isTicked = app.packageName in ticked
                BurkanSegmentItem(
                    index = index,
                    count = apps.size,
                    headline = app.label,
                    supporting = app.packageName.value,
                    supportingOneLine = true,
                    // The app is read by its name; its package name only tells rows apart on screen.
                    supportingSpoken = false,
                    checked = isTicked,
                    onCheckedChange = { tick ->
                        unticked = if (tick) unticked - app.packageName.value else unticked + app.packageName.value
                    },
                    leading = { AppIcon(app.packageName, icon) },
                    trailing = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = isTicked, onCheckedChange = null)
                            AppMenu(app, onKeep)
                        }
                    },
                )
            }
        }
    }
    // The word on an app just kept, between the list and the buttons, so it covers neither.
    snackbarHost(Modifier.animateContentSize(burkanMotion.settle()))
    BurkanSheetActions(
        modifier = Modifier
            .padding(horizontal = ScreenMargin)
            .padding(top = 12.dp, bottom = 8.dp),
        dismiss = stringResource(R.string.home_confirm_dismiss),
        onDismiss = onDismiss,
        confirm = pluralStringResource(R.plurals.home_restart_behind, ticked.size, ticked.size),
        onConfirm = { onConfirm(ticked) },
        confirmIcon = MaterialSymbols.Outlined.Refresh,
        confirmEnabled = ticked.isNotEmpty(),
    )
}

/** An app's own menu in the list of apps left behind: what can be done with it besides restarting it now. */
@Composable
private fun AppMenu(app: BehindApp, onKeep: (PackageName) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        BurkanIconButton(
            MaterialSymbols.Outlined.More_vert,
            stringResource(R.string.home_behind_more, app.label),
            { open = true },
        )
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.home_behind_keep)) },
                onClick = {
                    open = false
                    onKeep(app.packageName)
                },
                leadingIcon = { Icon(MaterialSymbols.Outlined.Verified_user, contentDescription = null) },
            )
        }
    }
}

/**
 * Asks before the full apply, and how far it should go: every app, as it opens, or only the most recent few. What
 * the choice costs is said under it, and the usage access a shorter list needs only while one is chosen. The choices
 * scroll under the buttons, which stay in reach at any text size.
 */
@Composable
internal fun ColumnScope.RestartAllSheet(
    scope: RestartScope,
    keptCount: Int,
    locks: Boolean,
    onScope: (RestartScope) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    onOpenKept: () -> Unit = {},
) {
    Column(
        modifier = Modifier
            .weight(1f, fill = false)
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = ScreenMargin),
        verticalArrangement = Arrangement.spacedBy(GroupGap),
    ) {
        BurkanSheetHeader(
            stringResource(R.string.home_confirm_title),
            modifier = Modifier.padding(horizontal = 8.dp),
            icon = MaterialSymbols.Outlined.Refresh,
        )
        Text(
            if (locks) {
                stringResource(R.string.home_confirm_text) + " " + stringResource(R.string.home_confirm_lock_text)
            } else {
                stringResource(R.string.home_confirm_text)
            },
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(horizontal = 8.dp),
        )
        // What the run leaves alone, said before it starts, and the way to the list of them.
        if (keptCount > 0) {
            SegmentedColumn {
                BurkanSegmentItem(
                    index = 0,
                    count = 1,
                    headline = pluralStringResource(R.plurals.home_confirm_kept, keptCount, keptCount),
                    onClick = onOpenKept,
                    leading = { BurkanIconBadge(MaterialSymbols.Outlined.Verified_user) },
                    trailing = { if (LocalAppStyle.current != AppStyle.OneUi) Icon(BurkanIcons.Next, null) },
                )
            }
        }
        Column {
            SegmentedColumn(modifier = Modifier.selectableGroup()) {
                RestartScope.entries.forEachIndexed { index, option ->
                    BurkanSegmentChoice(
                        index = index,
                        count = RestartScope.entries.size,
                        text = option.label(),
                        supporting = if (option == scope && option.limit != null) {
                            stringResource(R.string.home_confirm_usage_text)
                        } else {
                            null
                        },
                        modifier = Modifier.keptInView(option == scope && option.limit != null, 16.dp),
                        selected = option == scope,
                        onClick = { onScope(option) },
                    )
                }
            }
            Text(
                stringResource(R.string.home_confirm_scope_text),
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .padding(top = 8.dp),
            )
        }
    }
    BurkanSheetActions(
        modifier = Modifier
            .padding(horizontal = ScreenMargin)
            .padding(top = 12.dp, bottom = 8.dp),
        dismiss = stringResource(R.string.home_confirm_dismiss),
        onDismiss = onDismiss,
        confirm = stringResource(R.string.home_confirm_action),
        onConfirm = onConfirm,
        confirmIcon = MaterialSymbols.Outlined.Refresh,
    )
}

@Composable
private fun RestartScope.label(): String {
    val limit = limit ?: return stringResource(R.string.restart_scope_all)
    return pluralStringResource(R.plurals.restart_scope_recent, limit, limit)
}
