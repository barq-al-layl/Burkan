package io.github.barqallayl.burkan.feature.status.ui

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuGroup
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenuPopup
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.SplitButtonDefaults
import androidx.compose.material3.SplitButtonLayout
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.composables.icons.materialsymbols.MaterialSymbols
import com.composables.icons.materialsymbols.outlined.Keyboard_arrow_down
import com.composables.icons.materialsymbols.outlined.Refresh
import io.github.barqallayl.burkan.R
import io.github.barqallayl.burkan.designsystem.BurkanIcons
import io.github.barqallayl.burkan.designsystem.burkanMotion
import io.github.barqallayl.burkan.designsystem.component.ActionHeight
import io.github.barqallayl.burkan.designsystem.component.BurkanLoadingIndicator
import io.github.barqallayl.burkan.designsystem.component.BurkanTooltip
import io.github.barqallayl.burkan.designsystem.component.burkanButtonShapes
import io.github.barqallayl.burkan.designsystem.component.burkanTonalButtonColors

/** At rest the menu shares the dock. While following a run the only action takes its whole width. */
@Composable
internal fun HomeActionButton(state: HomeState, actions: HomeActions) {
    val main = state.mainAction
    val motion = burkanMotion
    AnimatedContent(
        targetState = main,
        modifier = Modifier.fillMaxWidth(),
        transitionSpec = { fadeIn(motion.appear()) togetherWith fadeOut(motion.vanish()) },
        label = "home action",
    ) { shown ->
        // Outgoing buttons can still be on screen when a second tap arrives.
        val live = shown == main
        val onClick: () -> Unit = {
            if (live) {
                when (shown) {
                    MainAction.Apply, MainAction.ApplyQuietly -> actions.onApplyNow()
                    is MainAction.RestartBehind -> actions.onShowBehind()
                    MainAction.Retry -> actions.onRetry()
                    MainAction.Cancel -> actions.onCancelRun()
                    MainAction.Done -> actions.onDismissRun()
                    MainAction.ChooseKeyboard -> actions.onChooseKeyboard()
                    is MainAction.OpenSetting -> actions.onOpenSetting(shown.setting)
                }
            }
        }
        val quiet = shown == MainAction.ApplyQuietly || shown == MainAction.Cancel
        val colors = if (quiet) burkanTonalButtonColors() else ButtonDefaults.buttonColors()
        val size = Modifier.fillMaxWidth().heightIn(min = ActionHeight)
        val refreshing = shown == MainAction.Retry && state.isRefreshing
        val label: @Composable () -> Unit = {
            if (refreshing) {
                BurkanLoadingIndicator(modifier = Modifier.size(24.dp), tinted = true)
            } else {
                Text(
                    text = when (shown) {
                        MainAction.Apply, MainAction.ApplyQuietly -> stringResource(state.applyLabel)
                        is MainAction.RestartBehind -> stringResource(R.string.home_behind_action)
                        MainAction.Retry -> stringResource(
                            (state.status as? StatusState.Failed)?.error?.retryLabel() ?: R.string.home_retry,
                        )
                        MainAction.Cancel -> stringResource(R.string.home_cancel_run)
                        MainAction.Done -> stringResource(R.string.home_done)
                        MainAction.ChooseKeyboard -> stringResource(R.string.home_choose_keyboard)
                        is MainAction.OpenSetting -> stringResource(R.string.home_open_setting)
                    },
                    style = ButtonDefaults.textStyleFor(ActionHeight),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(vertical = 6.dp),
                )
            }
        }
        if (shown == MainAction.Cancel || shown == MainAction.Done ||
            shown == MainAction.ChooseKeyboard || shown is MainAction.OpenSetting
        ) {
            Button(
                onClick = onClick,
                modifier = size,
                shapes = burkanButtonShapes(ActionHeight),
                // Keep the same vertical padding as the split button so the tap target stays put.
                contentPadding = PaddingValues(horizontal = 24.dp),
                colors = colors,
            ) { label() }
        } else {
            val leadingShapes = SplitButtonDefaults.leadingButtonShapesFor(ActionHeight)
            SplitButtonLayout(
                modifier = Modifier.fillMaxWidth(),
                leadingButton = {
                    SplitButtonDefaults.LeadingButton(
                        onClick = onClick,
                        enabled = !refreshing,
                        shapes = leadingShapes,
                        colors = colors,
                        contentPadding = SplitButtonDefaults.leadingButtonContentPaddingFor(ActionHeight),
                        modifier = size.opaqueWhileDisabled(!refreshing, leadingShapes.shape),
                    ) { label() }
                },
                trailingButton = { HomeActionMenu(state, actions, colors, live && state.menuOpens) },
            )
        }
    }
}

/**
 * The arrow beside the main action, and its menu. Without [live] it is on its way out and does nothing. It is not
 * disabled then: a disabled button is see-through, and the rows under the dock would show in it as it goes.
 */
@Composable
private fun HomeActionMenu(state: HomeState, actions: HomeActions, colors: ButtonColors, live: Boolean) {
    val motion = burkanMotion
    var menuOpen by remember { mutableStateOf(false) }
    val label = stringResource(R.string.home_more_actions)
    val trailingShapes = SplitButtonDefaults.trailingButtonShapesFor(ActionHeight)
    Box(propagateMinConstraints = true) {
        BurkanTooltip(label) {
            SplitButtonDefaults.TrailingButton(
                checked = menuOpen,
                onCheckedChange = { if (live) menuOpen = it },
                shapes = trailingShapes,
                colors = colors,
                contentPadding = SplitButtonDefaults.trailingButtonContentPaddingFor(ActionHeight),
                modifier = Modifier
                    // The split layout measures the taller half. Carry its height through the tooltip.
                    .fillMaxHeight()
                    .semantics { contentDescription = label },
            ) {
                val turn by animateFloatAsState(if (menuOpen) HALF_TURN else 0f, motion.move(), label = "menu")
                Icon(
                    MaterialSymbols.Outlined.Keyboard_arrow_down,
                    contentDescription = null,
                    modifier = Modifier
                        .size(SplitButtonDefaults.MediumTrailingButtonIconSize)
                        .graphicsLayer { rotationZ = turn },
                )
            }
        }
        DropdownMenuPopup(expanded = menuOpen && live, onDismissRequest = { menuOpen = false }) {
            DropdownMenuGroup(shapes = MenuDefaults.groupShape(0, 1)) {
                val restartIcon = MaterialSymbols.Outlined.Refresh
                HomeMenuItem(0, R.string.home_restart_all, restartIcon, state.restartAllBlock) {
                    menuOpen = false
                    actions.onRestartAll()
                }
                HomeMenuItem(1, R.string.home_revert, BurkanIcons.Undo, state.revertBlock) {
                    menuOpen = false
                    actions.onRevert()
                }
            }
        }
    }
}

/** One of the split button's menu actions, held back with the reason under it while [block] says it cannot be taken. */
@Composable
private fun HomeMenuItem(
    index: Int,
    @StringRes label: Int,
    icon: ImageVector,
    block: MenuBlock?,
    onClick: () -> Unit,
) {
    DropdownMenuItem(
        onClick = onClick,
        text = { Text(stringResource(label)) },
        shape = MenuDefaults.itemShape(index, MENU_ITEMS).shape,
        leadingIcon = { Icon(icon, contentDescription = null) },
        supportingText = block?.let { { Text(stringResource(it.reason)) } },
        enabled = block == null,
    )
}

/** What the menu says under an action it holds back. */
private val MenuBlock.reason: Int
    @StringRes get() = when (this) {
        MenuBlock.Unreachable -> R.string.home_menu_unreachable
        MenuBlock.Reading -> R.string.home_menu_reading
        MenuBlock.NothingOnVulkan -> R.string.home_menu_nothing_on_vulkan
    }

/** Restart all apps, and Back to OpenGL. */
private const val MENU_ITEMS = 2

/**
 * The screen's colour behind a button while it is disabled. A disabled button's fill is a see-through tint, which
 * over the screen's plain colour reads as grey; but Home's buttons float over the content, and there the content
 * would show through. Not while enabled: its fill is solid, and this would show at its corners as it changes shape.
 */
@Composable
private fun Modifier.opaqueWhileDisabled(enabled: Boolean, shape: Shape): Modifier =
    if (enabled) this else background(MaterialTheme.colorScheme.surface, shape)

/** The menu arrow turned to point up while its menu is open. */
internal const val HALF_TURN = 180f
