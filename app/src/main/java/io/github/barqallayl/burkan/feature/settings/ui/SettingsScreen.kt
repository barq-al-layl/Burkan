package io.github.barqallayl.burkan.feature.settings.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import com.composables.icons.materialsymbols.MaterialSymbols
import com.composables.icons.materialsymbols.outlined.Apps
import com.composables.icons.materialsymbols.outlined.Balance
import com.composables.icons.materialsymbols.outlined.Brightness_6
import com.composables.icons.materialsymbols.outlined.Brush
import com.composables.icons.materialsymbols.outlined.Bug_report
import com.composables.icons.materialsymbols.outlined.Check
import com.composables.icons.materialsymbols.outlined.Code
import com.composables.icons.materialsymbols.outlined.Contrast
import com.composables.icons.materialsymbols.outlined.Format_paint
import com.composables.icons.materialsymbols.outlined.Info
import com.composables.icons.materialsymbols.outlined.License
import com.composables.icons.materialsymbols.outlined.Notifications
import com.composables.icons.materialsymbols.outlined.Palette
import com.composables.icons.materialsymbols.outlined.Plug_connect
import com.composables.icons.materialsymbols.outlined.Power_settings_new
import com.composables.icons.materialsymbols.outlined.Refresh
import com.composables.icons.materialsymbols.outlined.Terminal
import com.composables.icons.materialsymbols.outlined.Wifi_off
import dev.zacsweers.metrox.viewmodel.metroViewModel
import io.github.barqallayl.burkan.Appearance
import io.github.barqallayl.burkan.R
import io.github.barqallayl.burkan.core.model.ShellBackend
import io.github.barqallayl.burkan.core.navigation.ExclusionsRoute
import io.github.barqallayl.burkan.core.navigation.LicencesRoute
import io.github.barqallayl.burkan.core.navigation.LocalNavigator
import io.github.barqallayl.burkan.core.storage.SettingsStorage
import io.github.barqallayl.burkan.core.ui.notificationSettingsIntent
import io.github.barqallayl.burkan.core.ui.openSettings
import io.github.barqallayl.burkan.designsystem.AppStyle
import io.github.barqallayl.burkan.designsystem.BurkanBlue
import io.github.barqallayl.burkan.designsystem.BurkanIcons
import io.github.barqallayl.burkan.designsystem.LocalAppStyle
import io.github.barqallayl.burkan.designsystem.PaletteStyles
import io.github.barqallayl.burkan.designsystem.SeedColors
import io.github.barqallayl.burkan.designsystem.ThemeMode
import io.github.barqallayl.burkan.designsystem.component.BarSize
import io.github.barqallayl.burkan.designsystem.component.BurkanBottomSheet
import io.github.barqallayl.burkan.designsystem.component.BurkanChoiceList
import io.github.barqallayl.burkan.designsystem.component.BurkanConfirm
import io.github.barqallayl.burkan.designsystem.component.BurkanFilterRow
import io.github.barqallayl.burkan.designsystem.component.BurkanLoadingIndicator
import io.github.barqallayl.burkan.designsystem.component.BurkanPill
import io.github.barqallayl.burkan.designsystem.component.BurkanSectionTitle
import io.github.barqallayl.burkan.designsystem.component.BurkanSegment
import io.github.barqallayl.burkan.designsystem.component.BurkanSegmentItem
import io.github.barqallayl.burkan.designsystem.component.BurkanSheetPreview
import io.github.barqallayl.burkan.designsystem.component.BurkanSwatchGrid
import io.github.barqallayl.burkan.designsystem.component.BurkanTopBar
import io.github.barqallayl.burkan.designsystem.component.FilterFit
import io.github.barqallayl.burkan.designsystem.component.GroupGap
import io.github.barqallayl.burkan.designsystem.component.NavigationButtonsGlass
import io.github.barqallayl.burkan.designsystem.component.OneUiSwitch
import io.github.barqallayl.burkan.designsystem.component.ScreenMargin
import io.github.barqallayl.burkan.designsystem.component.SegmentedColumn
import io.github.barqallayl.burkan.designsystem.component.SwatchDisc
import io.github.barqallayl.burkan.designsystem.component.accentTextColor
import io.github.barqallayl.burkan.designsystem.component.clickLabel
import io.github.barqallayl.burkan.designsystem.component.glassSource
import io.github.barqallayl.burkan.designsystem.component.listInset
import io.github.barqallayl.burkan.designsystem.component.listTop
import io.github.barqallayl.burkan.designsystem.component.oneUiScrollFade
import io.github.barqallayl.burkan.designsystem.component.readableWidth
import io.github.barqallayl.burkan.designsystem.component.rememberBurkanAppBar
import io.github.barqallayl.burkan.designsystem.component.rememberSwatchColors
import io.github.barqallayl.burkan.designsystem.component.segmentContainerColor
import io.github.barqallayl.burkan.designsystem.component.topBarScroll
import io.github.barqallayl.burkan.designsystem.component.waitedLongEnough
import io.github.barqallayl.burkan.designsystem.component.wallpaperSwatchColors
import io.github.barqallayl.burkan.designsystem.emphasis
import io.github.barqallayl.burkan.designsystem.heldUntilRevealed
import io.github.barqallayl.burkan.designsystem.isDark
import io.github.barqallayl.burkan.designsystem.preview.BurkanPreview
import io.github.barqallayl.burkan.designsystem.preview.BurkanPreviewTheme
import io.github.barqallayl.burkan.designsystem.preview.BurkanPreviewWrapper
import io.github.barqallayl.burkan.designsystem.preview.LARGE_FONT_SCALE
import org.orbitmvi.orbit.compose.collectAsState
import org.orbitmvi.orbit.compose.collectSideEffect

@Composable
fun SettingsScreen() {
    val viewModel = metroViewModel<SettingsViewModel>()
    val state by viewModel.collectAsState()
    val navigator = LocalNavigator.current
    val uriHandler = LocalUriHandler.current
    val context = LocalContext.current
    viewModel.collectSideEffect { effect ->
        when (effect) {
            SettingsSideEffect.Back -> navigator.pop()
            SettingsSideEffect.OpenExclusions -> navigator.push(ExclusionsRoute)
            SettingsSideEffect.OpenLicences -> navigator.push(LicencesRoute)
            SettingsSideEffect.OpenNotificationSettings -> context.openSettings(notificationSettingsIntent(context))
            is SettingsSideEffect.OpenUrl -> uriHandler.openIfPossible(effect.url)
        }
    }
    SettingsContent(
        state = state,
        actions = SettingsActions(
            onBack = viewModel::back,
            onApplyOnBoot = viewModel::setApplyOnBoot,
            onTurnOffWirelessDebugging = viewModel::setTurnOffWirelessDebugging,
            onAllowExternalTriggers = viewModel::setAllowExternalTriggers,
            onOpenExclusions = viewModel::openExclusions,
            onOpenNotifications = viewModel::openNotificationSettings,
            onShow = viewModel::show,
            onDismissDialog = viewModel::dismissDialog,
            onAppStyle = viewModel::setAppStyle,
            onThemeMode = viewModel::setThemeMode,
            onPureBlack = viewModel::setPureBlack,
            onSeedColor = viewModel::setSeedColor,
            onPaletteStyle = viewModel::setPaletteStyle,
            onConfirmRedoSetup = viewModel::confirmRedoSetup,
            onConfirmSwitchShellBackend = viewModel::confirmSwitchShellBackend,
            onOpenSource = viewModel::openSource,
            onReportProblem = viewModel::reportProblem,
            onOpenLicence = viewModel::openLicence,
            onOpenLicences = viewModel::openLicences,
        ),
    )
}

private class SettingsActions(
    val onBack: () -> Unit = {},
    val onApplyOnBoot: (Boolean) -> Unit = {},
    val onTurnOffWirelessDebugging: (Boolean) -> Unit = {},
    val onAllowExternalTriggers: (Boolean) -> Unit = {},
    val onOpenExclusions: () -> Unit = {},
    val onOpenNotifications: () -> Unit = {},
    val onShow: (SettingsDialog) -> Unit = {},
    val onDismissDialog: () -> Unit = {},
    val onAppStyle: (AppStyle) -> Unit = {},
    val onThemeMode: (ThemeMode) -> Unit = {},
    val onPureBlack: (Boolean) -> Unit = {},
    val onSeedColor: (SeedColors) -> Unit = {},
    val onPaletteStyle: (PaletteStyles) -> Unit = {},
    val onConfirmRedoSetup: () -> Unit = {},
    val onConfirmSwitchShellBackend: (ShellBackend) -> Unit = {},
    val onOpenSource: () -> Unit = {},
    val onReportProblem: () -> Unit = {},
    val onOpenLicence: () -> Unit = {},
    val onOpenLicences: () -> Unit = {},
)

@Composable
private fun SettingsContent(state: SettingsState, actions: SettingsActions) {
    // The title starts large and shrinks into the bar as the list is scrolled up.
    val appBar = rememberBurkanAppBar(BarSize.Large)
    val scrollState = rememberScrollState()
    Scaffold(
        modifier = Modifier.topBarScroll(appBar),
        topBar = {
            BurkanTopBar(
                title = stringResource(R.string.settings_title),
                onBack = actions.onBack,
                appBar = appBar,
                contentScroll = { scrollState.value },
            )
        },
        bottomBar = { NavigationButtonsGlass(appBar) },
    ) { innerPadding ->
        val values = state.values
        // The settings are read from the phone in a frame or two: an indicator shows only if it takes longer.
        val slow = waitedLongEnough(values == null)
        if (values == null) {
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                if (slow) BurkanLoadingIndicator()
            }
            return@Scaffold
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .glassSource(appBar)
                .padding(top = innerPadding.listTop())
                .oneUiScrollFade(scrollState)
                .verticalScroll(scrollState)
                .padding(top = innerPadding.listInset())
                // Inside the scroll, so the content runs on under the navigation bar and ends above it.
                .padding(bottom = innerPadding.calculateBottomPadding())
                .padding(horizontal = ScreenMargin)
                .padding(bottom = GroupGap)
                .readableWidth(),
            verticalArrangement = Arrangement.spacedBy(GroupGap),
        ) {
            // Four groups, each named for what its rows are about: how Vulkan is applied, how Burkan reaches the
            // phone, which Redo setup sets up again, how the app looks, and the app itself.
            Section(R.string.settings_section_applying) { ApplyingItems(values, actions) }
            Section(R.string.settings_section_connection) { ConnectionItems(values, actions) }
            Section(R.string.settings_section_appearance) {
                AppearanceItems(
                    values.appearance,
                    actions,
                )
            }
            Section(R.string.settings_section_about) { AboutItems(state.version, actions) }
        }
        state.dialog?.let { SettingsDialogs(it, values, actions) }
    }
}

/** A titled group of segments. */
@Composable
private fun Section(title: Int, content: @Composable () -> Unit) {
    Column {
        BurkanSectionTitle(stringResource(title))
        SegmentedColumn { content() }
    }
}

@Composable
private fun ApplyingItems(values: SettingsValues, actions: SettingsActions) {
    val shizuku = values.shellBackend == ShellBackend.Shizuku
    SwitchItem(
        index = 0,
        count = APPLYING_ITEMS,
        icon = MaterialSymbols.Outlined.Power_settings_new,
        title = R.string.settings_apply_on_boot,
        text = if (shizuku) R.string.settings_apply_on_boot_shizuku_text else R.string.settings_apply_on_boot_text,
        checked = values.applyOnBoot,
        onCheckedChange = actions.onApplyOnBoot,
    )
    ExclusionsItem(index = 1, count = APPLYING_ITEMS, values = values, actions = actions)
    // Each kind of notification is on Android's page, which says what each is for: the row needs no line of its own.
    BurkanSegmentItem(
        index = 2,
        count = APPLYING_ITEMS,
        headline = stringResource(R.string.settings_notifications),
        modifier = Modifier.clickLabel(stringResource(R.string.settings_open_in_phone_settings)),
        onClick = actions.onOpenNotifications,
        leading = { Icon(MaterialSymbols.Outlined.Notifications, contentDescription = null) },
        trailing = { OutwardArrow() },
    )
}

@Composable
private fun ConnectionItems(values: SettingsValues, actions: SettingsActions) {
    val oneUi = LocalAppStyle.current == AppStyle.OneUi
    val shizuku = values.shellBackend == ShellBackend.Shizuku
    // Switching wireless debugging off again is its own business: with Shizuku, Burkan switches nothing on. Redo
    // setup closes the group: it sets up the connection again.
    val count = if (shizuku) CONNECTION_ITEMS - 1 else CONNECTION_ITEMS
    // A row that opens a question, not a switch: changing it starts setup again, which a switch does not promise.
    ChoiceItem(
        index = 0,
        count = count,
        icon = MaterialSymbols.Outlined.Terminal,
        title = R.string.settings_connection,
        value = stringResource(
            if (shizuku) R.string.settings_connection_shizuku else R.string.settings_connection_wireless_debugging,
        ),
        // "Wireless debugging" leaves the name too little room beside it, and the group's other rows have a second
        // line as well.
        valueUnderName = true,
        onClick = { actions.onShow(SettingsDialog.SwitchShellBackend) },
    )
    if (!shizuku) {
        SwitchItem(
            index = 1,
            count = count,
            icon = MaterialSymbols.Outlined.Wifi_off,
            title = R.string.settings_turn_off_wireless_debugging,
            text = R.string.settings_turn_off_wireless_debugging_text,
            checked = values.turnOffWirelessDebugging,
            onCheckedChange = actions.onTurnOffWirelessDebugging,
        )
    }
    SwitchItem(
        index = count - 2,
        count = count,
        icon = MaterialSymbols.Outlined.Plug_connect,
        title = R.string.settings_external_triggers,
        text = R.string.settings_external_triggers_text,
        checked = values.allowExternalTriggers,
        onCheckedChange = actions.onAllowExternalTriggers,
    )
    BurkanSegmentItem(
        index = count - 1,
        count = count,
        headline = stringResource(R.string.settings_redo_setup),
        // With Shizuku there is no pairing to forget.
        supporting = stringResource(
            if (shizuku) R.string.settings_redo_setup_shizuku_text else R.string.settings_redo_setup_text,
        ),
        // In Material a row that forgets something says so in the error colour, its name and icon; its line under
        // them stays quiet, where the error colour would be too faint to read.
        contentColor = if (oneUi) contentColorFor(segmentContainerColor) else MaterialTheme.colorScheme.error,
        supportingColor = if (oneUi) null else MaterialTheme.colorScheme.onSurfaceVariant,
        onClick = { actions.onShow(SettingsDialog.RedoSetup) },
        leading = { Icon(MaterialSymbols.Outlined.Refresh, contentDescription = null) },
    )
}

@Composable
private fun ExclusionsItem(index: Int, count: Int, values: SettingsValues, actions: SettingsActions) {
    BurkanSegmentItem(
        index = index,
        count = count,
        headline = stringResource(R.string.settings_exclusions),
        // One UI leaves a row that opens a screen to that screen to explain itself, and writes the row's value,
        // here the count, under its name.
        supporting = if (values.exclusionCount == 0) {
            if (LocalAppStyle.current == AppStyle.OneUi) null else stringResource(R.string.settings_exclusions_none)
        } else {
            pluralStringResource(
                R.plurals.settings_exclusions_count,
                values.exclusionCount,
                values.exclusionCount,
            )
        },
        supportingColor = valueColor,
        onClick = actions.onOpenExclusions,
        leading = { Icon(MaterialSymbols.Outlined.Apps, contentDescription = null) },
        // The count is in the line under the name; a second copy of it at the end would say nothing new.
        trailing = { Chevron() },
    )
}

/**
 * How the app looks. Style opens a sheet: each of its options needs a line. In Material, the dark theme's three
 * options are chosen where they are shown, under its name, as Material shows a short choice; Pure black follows the
 * dark theme, as it changes only that. Color and Palette style open sheets of swatches, a choice made by sight; with
 * the wallpaper's colours the phone's own style is used, and Palette style says so and cannot be opened. One UI opens
 * a sheet for the dark theme too, as Samsung's own settings do, and keeps its one blue.
 */
@Composable
private fun AppearanceItems(appearance: Appearance, actions: SettingsActions) {
    val oneUi = LocalAppStyle.current == AppStyle.OneUi
    val count = if (oneUi) ONE_UI_APPEARANCE_ITEMS else APPEARANCE_ITEMS
    ChoiceItem(
        0,
        count,
        MaterialSymbols.Outlined.Brush,
        R.string.settings_style,
        stringResource(appearance.appStyle.label),
    ) {
        actions.onShow(SettingsDialog.Style)
    }
    if (oneUi) {
        ChoiceItem(
            1,
            count,
            MaterialSymbols.Outlined.Brightness_6,
            R.string.settings_theme,
            stringResource(appearance.themeMode.label),
        ) { actions.onShow(SettingsDialog.ThemeMode) }
        return
    }
    InlineChoiceItem(1, count, MaterialSymbols.Outlined.Brightness_6, R.string.settings_theme) {
        // The new look spreads from the tap: that circle is the tap's answer, so the buttons draw no ripple of their
        // own.
        CompositionLocalProvider(LocalRippleConfiguration provides null) {
            BurkanFilterRow(
                options = ThemeMode.entries,
                selected = heldUntilRevealed(appearance.themeMode),
                onSelect = actions.onThemeMode,
                label = { stringResource(it.label) },
                icon = { it.icon },
                modifier = Modifier.padding(horizontal = InlineChoicePadding),
                onContainer = true,
                fit = FilterFit.Shrink,
            )
        }
    }
    // In a light theme it is there but cannot be used, and says why. Held as the buttons are: the line that says so
    // moves the rows under it, which the old look must not show before the new one spreads.
    val dark = heldUntilRevealed(appearance.themeMode.isDark())
    SwitchItem(
        index = 2,
        count = count,
        icon = MaterialSymbols.Outlined.Contrast,
        title = R.string.settings_pure_black,
        text = if (dark) null else R.string.settings_pure_black_unavailable,
        checked = appearance.pureBlack,
        onCheckedChange = actions.onPureBlack,
        changesLook = true,
        enabled = dark,
    )
    ChoiceItem(
        3,
        count,
        MaterialSymbols.Outlined.Palette,
        R.string.settings_seed_color,
        stringResource(appearance.seedColor.label),
    ) { actions.onShow(SettingsDialog.Color) }
    val byPhone = appearance.seedColor == SeedColors.Wallpaper
    ChoiceItem(
        4,
        count,
        MaterialSymbols.Outlined.Format_paint,
        R.string.settings_palette_style,
        stringResource(if (byPhone) R.string.settings_palette_style_by_phone else appearance.paletteStyle.label),
        enabled = !byPhone,
    ) { actions.onShow(SettingsDialog.PaletteStyle) }
}

/**
 * A preference whose options are shown under its name, to be chosen where they are, in [content]: its [icon] and
 * [title] as a row's, and the options under them across the segment's width.
 */
@Composable
private fun InlineChoiceItem(index: Int, count: Int, icon: ImageVector, title: Int, content: @Composable () -> Unit) {
    BurkanSegment(index, count) {
        Row(
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = null)
            Text(stringResource(title), style = MaterialTheme.typography.titleMedium)
        }
        Box(Modifier.padding(top = 12.dp, bottom = 12.dp)) { content() }
    }
}

/** How far an inline choice's options keep from its segment's edges. */
private val InlineChoicePadding = 16.dp

/**
 * What can be done first, then what can be read, and the version last, where it is looked for when a problem is
 * reported.
 */
@Composable
private fun AboutItems(version: String, actions: SettingsActions) {
    // TalkBack says so before the row is tapped: these three leave the app for the browser.
    val opensInBrowser = Modifier.clickLabel(stringResource(R.string.settings_open_in_browser))
    BurkanSegmentItem(
        index = 0,
        count = ABOUT_ITEMS,
        headline = stringResource(R.string.settings_report_problem),
        modifier = opensInBrowser,
        onClick = actions.onReportProblem,
        leading = { Icon(MaterialSymbols.Outlined.Bug_report, contentDescription = null) },
        trailing = { OutwardArrow() },
    )
    BurkanSegmentItem(
        index = 1,
        count = ABOUT_ITEMS,
        headline = stringResource(R.string.settings_source),
        modifier = opensInBrowser,
        onClick = actions.onOpenSource,
        leading = { Icon(MaterialSymbols.Outlined.Code, contentDescription = null) },
        trailing = { OutwardArrow() },
    )
    BurkanSegmentItem(
        index = 2,
        count = ABOUT_ITEMS,
        headline = stringResource(R.string.settings_licence),
        modifier = opensInBrowser,
        onClick = actions.onOpenLicence,
        leading = { Icon(MaterialSymbols.Outlined.Balance, contentDescription = null) },
        trailing = { OutwardArrow() },
    )
    BurkanSegmentItem(
        index = 3,
        count = ABOUT_ITEMS,
        headline = stringResource(R.string.settings_licences),
        onClick = actions.onOpenLicences,
        leading = { Icon(MaterialSymbols.Outlined.License, contentDescription = null) },
        trailing = { Chevron() },
    )
    BurkanSegmentItem(
        index = 4,
        count = ABOUT_ITEMS,
        headline = stringResource(R.string.settings_version),
        leading = { Icon(MaterialSymbols.Outlined.Info, contentDescription = null) },
        // A value that only informs is a row's trailing text in Material. One UI keeps its pill.
        trailing = {
            if (LocalAppStyle.current == AppStyle.OneUi) BurkanPill(version) else TrailingValue(version)
        },
    )
}

@Composable
private fun SettingsDialogs(
    dialog: SettingsDialog,
    values: SettingsValues,
    actions: SettingsActions,
) {
    val appearance = values.appearance
    when (dialog) {
        SettingsDialog.RedoSetup -> BurkanConfirm(
            icon = MaterialSymbols.Outlined.Refresh,
            destructive = true,
            title = stringResource(R.string.settings_redo_setup_confirm_title),
            text = stringResource(
                if (values.shellBackend == ShellBackend.Shizuku) {
                    R.string.settings_redo_setup_confirm_shizuku_text
                } else {
                    R.string.settings_redo_setup_confirm_text
                },
            ),
            confirm = stringResource(R.string.settings_redo_setup_confirm_action),
            dismiss = stringResource(R.string.dialog_cancel),
            onConfirm = actions.onConfirmRedoSetup,
            onDismiss = actions.onDismissDialog,
        )

        SettingsDialog.SwitchShellBackend -> {
            val target = values.shellBackend.other
            val toShizuku = target == ShellBackend.Shizuku
            BurkanConfirm(
                icon = MaterialSymbols.Outlined.Terminal,
                title = stringResource(
                    if (toShizuku) {
                        R.string.settings_use_shizuku_confirm_title
                    } else {
                        R.string.settings_use_wireless_debugging_confirm_title
                    },
                ),
                text = stringResource(
                    if (toShizuku) {
                        R.string.settings_use_shizuku_confirm_text
                    } else {
                        R.string.settings_use_wireless_debugging_confirm_text
                    },
                ),
                confirm = stringResource(
                    if (toShizuku) {
                        R.string.settings_use_shizuku_confirm_action
                    } else {
                        R.string.settings_use_wireless_debugging_confirm_action
                    },
                ),
                dismiss = stringResource(R.string.dialog_cancel),
                onConfirm = { actions.onConfirmSwitchShellBackend(target) },
                onDismiss = actions.onDismissDialog,
            )
        }

        else -> BurkanBottomSheet(onDismiss = actions.onDismissDialog) { hide ->
            AppearanceChoices(
                dialog,
                appearance,
                actions,
                hide,
            )
        }
    }
}

/** The options of one appearance preference, as they are listed in its sheet. */
@Composable
private fun AppearanceChoices(
    dialog: SettingsDialog,
    appearance: Appearance,
    actions: SettingsActions,
    hide: (then: () -> Unit) -> Unit = { it() },
) {
    when (dialog) {
        SettingsDialog.Style -> BurkanChoiceList(
            title = stringResource(R.string.settings_style),
            text = stringResource(R.string.settings_style_text),
            options = AppStyle.entries,
            selected = appearance.appStyle,
            label = { stringResource(it.label) },
            // A style changes the sheet as much as the screen, so there is nothing to compare in it: the sheet
            // goes, and then the new style spreads from the tap across the screen.
            onSelect = { style ->
                hide {
                    actions.onDismissDialog()
                    actions.onAppStyle(style)
                }
            },
            changesLook = true,
        )

        // Only One UI opens this: Material chooses the theme in place.
        SettingsDialog.ThemeMode -> BurkanChoiceList(
            title = stringResource(R.string.settings_theme),
            options = ThemeMode.entries,
            selected = appearance.themeMode,
            label = { stringResource(it.label) },
            onSelect = actions.onThemeMode,
            leading = { Icon(it.icon, contentDescription = null) },
            changesLook = true,
        )

        // Only Material opens these two: One UI keeps its one blue.
        SettingsDialog.Color -> ColorChoices(appearance, actions.onSeedColor)

        SettingsDialog.PaletteStyle -> {
            val isDark = appearance.themeMode.isDark()
            val seed = appearance.seedColor.color ?: BurkanBlue
            BurkanChoiceList(
                title = stringResource(R.string.settings_palette_style),
                text = stringResource(R.string.settings_palette_style_text),
                options = PaletteStyles.entries,
                selected = appearance.paletteStyle,
                label = { stringResource(it.label) },
                onSelect = actions.onPaletteStyle,
                // The names say little: each shows what it makes of the colour.
                leading = { SwatchDisc(rememberSwatchColors(seed, it.style, isDark)) },
                changesLook = true,
            )
        }

        SettingsDialog.RedoSetup, SettingsDialog.SwitchShellBackend -> Unit
    }
}

/**
 * The colours, as swatches of what each makes in the palette style chosen: the wallpaper's as the phone draws them.
 * The sheet stays open, the app changing behind it, so one colour can be tried after another.
 */
@Composable
private fun ColorChoices(appearance: Appearance, onSelect: (SeedColors) -> Unit) {
    val isDark = appearance.themeMode.isDark()
    Column {
        Text(
            stringResource(R.string.settings_seed_color),
            style = emphasis(MaterialTheme.typography.titleLarge, MaterialTheme.typography.titleLargeEmphasized),
            modifier = Modifier
                .padding(horizontal = 24.dp)
                .semantics { heading() },
        )
        BurkanSwatchGrid(
            options = SeedColors.entries,
            selected = appearance.seedColor,
            label = { stringResource(it.label) },
            onSelect = onSelect,
            swatch = { color ->
                val seed = color.color
                if (seed == null) {
                    wallpaperSwatchColors()
                } else {
                    rememberSwatchColors(seed, appearance.paletteStyle.style, isDark)
                }
            },
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(ScreenMargin),
        )
    }
}

@Composable
private fun SwitchItem(
    index: Int,
    count: Int,
    icon: ImageVector,
    title: Int,
    text: Int?,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    changesLook: Boolean = false,
    enabled: Boolean = true,
) {
    val haptics = LocalHapticFeedback.current
    // A switch that changes the app's look holds still until the new look has begun to spread, with no ripple and no
    // change of shape under the finger, as the appearance sheets' rows do: the old look is pictured as it is tapped.
    val shown = if (changesLook) heldUntilRevealed(checked) else checked
    CompositionLocalProvider(
        LocalRippleConfiguration provides if (changesLook) null else LocalRippleConfiguration.current,
    ) {
        SwitchRow(index, count, icon, title, text, shown, enabled, pressMorph = !changesLook) {
            // A switch answers the finger as the phone's own do: a tick on, a softer one off.
            haptics.performHapticFeedback(if (checked) HapticFeedbackType.ToggleOff else HapticFeedbackType.ToggleOn)
            onCheckedChange(!checked)
        }
    }
}

@Composable
private fun SwitchRow(
    index: Int,
    count: Int,
    icon: ImageVector,
    title: Int,
    text: Int?,
    checked: Boolean,
    enabled: Boolean,
    pressMorph: Boolean,
    onClick: () -> Unit,
) {
    // Unavailable, the row keeps its place and dims, as Material dims what cannot be used.
    val content = contentColorFor(segmentContainerColor).let { if (enabled) it else it.copy(alpha = DISABLED_ALPHA) }
    BurkanSegmentItem(
        index = index,
        count = count,
        headline = stringResource(title),
        supporting = text?.let { stringResource(it) },
        contentColor = content,
        // A setting that is on is not a selected row: only the switch shows it. The row still reads as a switch.
        modifier = Modifier.semantics(mergeDescendants = true) {
            role = Role.Switch
            toggleableState = ToggleableState(checked)
            if (!enabled) disabled()
        },
        onClick = onClick.takeIf { enabled },
        pressMorph = pressMorph,
        leading = { Icon(icon, contentDescription = null) },
        trailing = {
            if (LocalAppStyle.current == AppStyle.OneUi) {
                OneUiSwitch(checked)
            } else {
                Switch(
                    checked = checked,
                    onCheckedChange = null,
                    enabled = enabled,
                    thumbContent = {
                        if (checked) {
                            Icon(
                                MaterialSymbols.Outlined.Check,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    },
                )
            }
        },
    )
}

/** How far an unavailable row's content fades: Material's own for a disabled control. */
private const val DISABLED_ALPHA = 0.38f

/**
 * A preference that opens a sheet of choices. In Material what is chosen now sits at the end of the row, before the
 * chevron, so the group reads as two columns: the names down one side, their values down the other. One UI writes
 * it under the name, in the accent colour, and has no chevron. At a large text size Material writes it under the name
 * too: at the end of the row it would be cut short.
 */
@Composable
private fun ChoiceItem(
    index: Int,
    count: Int,
    icon: ImageVector,
    title: Int,
    value: String,
    enabled: Boolean = true,
    valueUnderName: Boolean = false,
    onClick: () -> Unit,
) {
    val oneUi = LocalAppStyle.current == AppStyle.OneUi
    val underName = valueUnderName || oneUi || LocalDensity.current.fontScale > VALUE_UNDER_NAME_ABOVE_FONT_SCALE
    // Unavailable, the row keeps its place and dims, as a switch's row does.
    val content = contentColorFor(segmentContainerColor).let { if (enabled) it else it.copy(alpha = DISABLED_ALPHA) }
    BurkanSegmentItem(
        index = index,
        count = count,
        headline = stringResource(title),
        supporting = if (underName) value else null,
        supportingColor = valueColor,
        contentColor = content,
        modifier = Modifier.semantics { if (!enabled) disabled() },
        onClick = onClick.takeIf { enabled },
        leading = { Icon(icon, contentDescription = null) },
        trailing = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (!underName) TrailingValue(value)
                Chevron()
            }
        },
    )
}

/** What a row is set to, or simply says, at its end. */
@Composable
private fun TrailingValue(value: String) {
    Text(
        value,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.widthIn(max = VALUE_MAX_WIDTH),
    )
}

/** The colour of a row's second line when that line is its value: One UI's accent. Material has no such line. */
private val valueColor: Color?
    @Composable
    get() = if (LocalAppStyle.current == AppStyle.OneUi) accentTextColor else null

/** A value longer than this is cut short, so the row's name always has the room it needs. */
private val VALUE_MAX_WIDTH = 150.dp

/** Marks a row that opens another screen or a sheet in the app. One UI's rows carry no such mark. */
@Composable
private fun Chevron() {
    if (LocalAppStyle.current == AppStyle.OneUi) return
    Icon(BurkanIcons.Next, contentDescription = null)
}

/**
 * Marks a row that leaves the app, for a page in the browser or in the phone's Settings, where a chevron would
 * promise a screen of its own.
 */
@Composable
private fun OutwardArrow() {
    if (LocalAppStyle.current == AppStyle.OneUi) return
    Icon(BurkanIcons.OpensOutside, contentDescription = null)
}

private const val APPLYING_ITEMS = 3
private const val CONNECTION_ITEMS = 4
private const val ABOUT_ITEMS = 5
private const val APPEARANCE_ITEMS = 5
private const val ONE_UI_APPEARANCE_ITEMS = 2

/** Above this text size a value goes under its row's name, where it has the row's width. */
private const val VALUE_UNDER_NAME_ABOVE_FONT_SCALE = 1.15f

private fun sample(
    dialog: SettingsDialog? = null,
    exclusions: Int = 0,
    appStyle: AppStyle = AppStyle.Material,
) = SettingsState(
    values = SettingsValues(
        applyOnBoot = SettingsStorage.Defaults.APPLY_ON_BOOT,
        shellBackend = SettingsStorage.Defaults.shellBackend,
        turnOffWirelessDebugging = SettingsStorage.Defaults.TURN_OFF_WIRELESS_DEBUGGING,
        allowExternalTriggers = SettingsStorage.Defaults.ALLOW_EXTERNAL_TRIGGERS,
        exclusionCount = exclusions,
        appearance = sampleAppearance(appStyle),
    ),
    dialog = dialog,
    version = "1.0.0",
)

private fun sampleAppearance(appStyle: AppStyle = AppStyle.Material) = Appearance(
    appStyle = appStyle,
    themeMode = SettingsStorage.Defaults.themeMode,
)

@PreviewWrapper(BurkanPreviewWrapper::class)
@BurkanPreview
@Composable
private fun SettingsPreview() = SettingsContent(sample(exclusions = 3), SettingsActions())

@PreviewWrapper(BurkanPreviewWrapper::class)
@BurkanPreview
@Composable
private fun SettingsLoadingPreview() = SettingsContent(SettingsState(), SettingsActions())

/** The Appearance group, below the fold of the whole screen: the theme chosen in place. */
@PreviewWrapper(BurkanPreviewWrapper::class)
@BurkanPreview
@Composable
private fun SettingsAppearancePreview() = AppearancePreview(sampleAppearance())

/** In the dark theme Pure black can be used, and is on until turned off. */
@BurkanPreview
@Composable
private fun SettingsAppearanceDarkPreview() {
    BurkanPreviewTheme(themeMode = ThemeMode.Dark) {
        AppearancePreview(sampleAppearance().copy(themeMode = ThemeMode.Dark))
    }
}

/** At one and a half times the text size the dark theme is still one row: its labels get smaller to fit. */
@BurkanPreview
@Composable
private fun SettingsAppearanceLargeTextPreview() {
    BurkanPreviewTheme(fontScale = 1.5f) {
        AppearancePreview(sampleAppearance())
    }
}

@Composable
private fun AppearancePreview(appearance: Appearance) {
    Box(
        Modifier
            .background(MaterialTheme.colorScheme.surface)
            .padding(ScreenMargin),
    ) {
        Section(R.string.settings_section_appearance) { AppearanceItems(appearance, SettingsActions()) }
    }
}

@PreviewWrapper(BurkanPreviewWrapper::class)
@BurkanPreview
@Composable
private fun SettingsRedoSetupPreview() =
    SettingsContent(sample(SettingsDialog.RedoSetup), SettingsActions())

@BurkanPreview
@Composable
private fun SettingsDarkPreview() {
    BurkanPreviewTheme(themeMode = ThemeMode.Dark) {
        SettingsContent(sample(exclusions = 1), SettingsActions())
    }
}

@BurkanPreview
@Composable
private fun SettingsLargeTextPreview() {
    BurkanPreviewTheme(fontScale = LARGE_FONT_SCALE) {
        SettingsContent(sample(), SettingsActions())
    }
}

@BurkanPreview
@Composable
private fun SettingsOneUiPreview() {
    BurkanPreviewTheme(appStyle = AppStyle.OneUi) {
        SettingsContent(sample(exclusions = 3, appStyle = AppStyle.OneUi), SettingsActions())
    }
}

@BurkanPreview
@Composable
private fun SettingsOneUiDarkPreview() {
    BurkanPreviewTheme(themeMode = ThemeMode.Dark, appStyle = AppStyle.OneUi) {
        SettingsContent(sample(exclusions = 3, appStyle = AppStyle.OneUi), SettingsActions())
    }
}

/** With the wallpaper's colours, Palette style is the phone's and cannot be opened. */
@BurkanPreview
@Composable
private fun SettingsAppearanceWallpaperPreview() {
    BurkanPreviewTheme(seedColor = SeedColors.Wallpaper) {
        AppearancePreview(sampleAppearance().copy(seedColor = SeedColors.Wallpaper))
    }
}

@BurkanPreview
@Composable
private fun SettingsColorSheetPreview() {
    BurkanPreviewTheme(seedColor = SeedColors.Teal) {
        BurkanSheetPreview {
            AppearanceChoices(
                SettingsDialog.Color,
                sampleAppearance().copy(seedColor = SeedColors.Teal),
                SettingsActions(),
            )
        }
    }
}

/** At the largest text size the names stay whole, in fewer columns. */
@BurkanPreview
@Composable
private fun SettingsColorSheetLargeTextDarkPreview() {
    BurkanPreviewTheme(themeMode = ThemeMode.Dark, fontScale = 2f) {
        BurkanSheetPreview {
            AppearanceChoices(
                SettingsDialog.Color,
                sampleAppearance().copy(themeMode = ThemeMode.Dark),
                SettingsActions(),
            )
        }
    }
}

@BurkanPreview
@Composable
private fun SettingsPaletteSheetPreview() {
    BurkanPreviewTheme(seedColor = SeedColors.Teal, paletteStyle = PaletteStyles.Vibrant) {
        BurkanSheetPreview {
            AppearanceChoices(
                SettingsDialog.PaletteStyle,
                sampleAppearance().copy(seedColor = SeedColors.Teal, paletteStyle = PaletteStyles.Vibrant),
                SettingsActions(),
            )
        }
    }
}

@BurkanPreview
@Composable
private fun SettingsStyleSheetOneUiPreview() {
    BurkanPreviewTheme(appStyle = AppStyle.OneUi) {
        BurkanSheetPreview {
            AppearanceChoices(
                SettingsDialog.Style,
                sampleAppearance(appStyle = AppStyle.OneUi),
                SettingsActions(),
            )
        }
    }
}
