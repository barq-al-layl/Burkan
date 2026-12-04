package io.github.barqallayl.burkan.feature.settings.ui

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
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
import com.composables.icons.materialsymbols.outlined.Palette
import com.composables.icons.materialsymbols.outlined.Plug_connect
import com.composables.icons.materialsymbols.outlined.Power_settings_new
import com.composables.icons.materialsymbols.outlined.Refresh
import com.composables.icons.materialsymbols.outlined.Terminal
import com.composables.icons.materialsymbols.outlined.Wifi_off
import com.materialkolor.dynamiccolor.ColorSpec
import com.materialkolor.ktx.rememberDynamicScheme
import dev.zacsweers.metrox.viewmodel.metroViewModel
import io.github.barqallayl.burkan.Appearance
import io.github.barqallayl.burkan.R
import io.github.barqallayl.burkan.core.model.ShellBackend
import io.github.barqallayl.burkan.core.navigation.ExclusionsRoute
import io.github.barqallayl.burkan.core.navigation.LicencesRoute
import io.github.barqallayl.burkan.core.navigation.LocalNavigator
import io.github.barqallayl.burkan.core.storage.SettingsStorage
import io.github.barqallayl.burkan.designsystem.AppStyle
import io.github.barqallayl.burkan.designsystem.BurkanIcons
import io.github.barqallayl.burkan.designsystem.LocalAppStyle
import io.github.barqallayl.burkan.designsystem.PaletteStyles
import io.github.barqallayl.burkan.designsystem.SeedColors
import io.github.barqallayl.burkan.designsystem.ThemeMode
import io.github.barqallayl.burkan.designsystem.component.BarSize
import io.github.barqallayl.burkan.designsystem.component.BurkanBottomSheet
import io.github.barqallayl.burkan.designsystem.component.BurkanChoiceList
import io.github.barqallayl.burkan.designsystem.component.BurkanConfirm
import io.github.barqallayl.burkan.designsystem.component.BurkanLoadingIndicator
import io.github.barqallayl.burkan.designsystem.component.BurkanPill
import io.github.barqallayl.burkan.designsystem.component.BurkanSectionTitle
import io.github.barqallayl.burkan.designsystem.component.BurkanSegmentItem
import io.github.barqallayl.burkan.designsystem.component.clickLabel
import io.github.barqallayl.burkan.designsystem.component.BurkanSheetPreview
import io.github.barqallayl.burkan.designsystem.component.BurkanSwatchRow
import io.github.barqallayl.burkan.designsystem.component.BurkanSegment
import io.github.barqallayl.burkan.designsystem.component.BurkanFilterRow
import io.github.barqallayl.burkan.designsystem.component.BurkanTopBar
import io.github.barqallayl.burkan.designsystem.component.GroupGap
import io.github.barqallayl.burkan.designsystem.component.OneUiSwitch
import io.github.barqallayl.burkan.designsystem.component.ScreenMargin
import io.github.barqallayl.burkan.designsystem.component.SegmentedColumn
import io.github.barqallayl.burkan.designsystem.component.accentTextColor
import io.github.barqallayl.burkan.designsystem.component.glassSource
import io.github.barqallayl.burkan.designsystem.component.listInset
import io.github.barqallayl.burkan.designsystem.component.listTop
import io.github.barqallayl.burkan.designsystem.component.oneUiScrollFade
import io.github.barqallayl.burkan.designsystem.component.readableWidth
import io.github.barqallayl.burkan.designsystem.component.rememberBurkanAppBar
import io.github.barqallayl.burkan.designsystem.component.segmentContainerColor
import io.github.barqallayl.burkan.designsystem.component.topBarScroll
import io.github.barqallayl.burkan.designsystem.component.waitedLongEnough
import io.github.barqallayl.burkan.designsystem.heldUntilRevealed
import io.github.barqallayl.burkan.designsystem.isDark
import io.github.barqallayl.burkan.designsystem.preview.BurkanPreview
import io.github.barqallayl.burkan.designsystem.preview.BurkanPreviewTheme
import io.github.barqallayl.burkan.designsystem.preview.BurkanPreviewWrapper
import io.github.barqallayl.burkan.designsystem.preview.LargeFontScale
import io.github.barqallayl.burkan.designsystem.resolved
import org.orbitmvi.orbit.compose.collectAsState
import org.orbitmvi.orbit.compose.collectSideEffect

@Composable
fun SettingsScreen() {
    val viewModel = metroViewModel<SettingsViewModel>()
    val state by viewModel.collectAsState()
    val navigator = LocalNavigator.current
    val uriHandler = LocalUriHandler.current
    viewModel.collectSideEffect { effect ->
        when (effect) {
            SettingsSideEffect.Back -> navigator.pop()
            SettingsSideEffect.OpenExclusions -> navigator.push(ExclusionsRoute)
            SettingsSideEffect.OpenLicences -> navigator.push(LicencesRoute)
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
            onShow = viewModel::show,
            onDismissDialog = viewModel::dismissDialog,
            onAppStyle = viewModel::setAppStyle,
            onThemeMode = viewModel::setThemeMode,
            onSeedColor = viewModel::setSeedColor,
            onPaletteStyle = viewModel::setPaletteStyle,
            onPureBlack = viewModel::setPureBlack,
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
    val onShow: (SettingsDialog) -> Unit = {},
    val onDismissDialog: () -> Unit = {},
    val onAppStyle: (AppStyle) -> Unit = {},
    val onThemeMode: (ThemeMode) -> Unit = {},
    val onSeedColor: (SeedColors) -> Unit = {},
    val onPaletteStyle: (PaletteStyles) -> Unit = {},
    val onPureBlack: (Boolean) -> Unit = {},
    val onConfirmRedoSetup: () -> Unit = {},
    val onConfirmSwitchShellBackend: () -> Unit = {},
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
 * How the app looks. Style and Palette style open sheets: their options need a line or a picture each. In Material,
 * the dark theme's three options and the colours are chosen where they are shown, under their names, as Material
 * shows a short choice; Pure black follows the dark theme, as it changes only that. One UI opens a sheet for each,
 * as Samsung's own settings do.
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
        ChoiceItem(
            2,
            count,
            MaterialSymbols.Outlined.Palette,
            R.string.settings_seed_color,
            stringResource(appearance.seedColor.label),
            swatch = appearance.seedColor.resolved(),
        ) { actions.onShow(SettingsDialog.SeedColor) }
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
            )
        }
    }
    // In a light theme it is there but cannot be used.
    SwitchItem(
        index = 2,
        count = count,
        icon = MaterialSymbols.Outlined.Contrast,
        title = R.string.settings_pure_black,
        text = null,
        checked = appearance.pureBlack,
        onCheckedChange = actions.onPureBlack,
        changesLook = true,
        enabled = appearance.themeMode.isDark(),
    )
    // Picked by sight, from swatches of what each colour makes.
    InlineChoiceItem(3, count, MaterialSymbols.Outlined.Palette, R.string.settings_seed_color) {
        BurkanSwatchRow(
            options = SeedColors.entries,
            selected = appearance.seedColor,
            label = { stringResource(it.label) },
            onSelect = actions.onSeedColor,
            swatch = { color, size -> SeedSwatch(color, appearance, size) },
            contentPadding = InlineChoicePadding / 2,
        )
    }
    // Palette styles are Material's: One UI has one palette. With the wallpaper's colour the scheme is the phone's
    // own, in the style chosen for the phone: the row stays, to say so, and the choice made here waits for a colour
    // of the app's own.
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

/** A colour as its swatch: what it makes in the palette style chosen, or the phone's own for the wallpaper's. */
@Composable
private fun SeedSwatch(color: SeedColors, appearance: Appearance, size: Dp) {
    if (color == SeedColors.Wallpaper) {
        PhoneSwatch(size)
    } else {
        PaletteSwatch(appearance.paletteStyle, color.resolved(), appearance.themeMode.isDark(), size)
    }
}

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
            val toShizuku = values.shellBackend == ShellBackend.WirelessDebugging
            BurkanConfirm(
                icon = MaterialSymbols.Outlined.Terminal,
                title = stringResource(
                    if (toShizuku) R.string.settings_use_shizuku_confirm_title else R.string.settings_use_wireless_debugging_confirm_title,
                ),
                text = stringResource(
                    if (toShizuku) R.string.settings_use_shizuku_confirm_text else R.string.settings_use_wireless_debugging_confirm_text,
                ),
                confirm = stringResource(
                    if (toShizuku) R.string.settings_use_shizuku_confirm_action else R.string.settings_use_wireless_debugging_confirm_action,
                ),
                dismiss = stringResource(R.string.dialog_cancel),
                onConfirm = actions.onConfirmSwitchShellBackend,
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

        // Only One UI opens these two: Material chooses the theme and the colour in place.
        SettingsDialog.ThemeMode -> BurkanChoiceList(
            title = stringResource(R.string.settings_theme),
            options = ThemeMode.entries,
            selected = appearance.themeMode,
            label = { stringResource(it.label) },
            onSelect = actions.onThemeMode,
            leading = { Icon(it.icon, contentDescription = null) },
            changesLook = true,
        )

        SettingsDialog.SeedColor -> BurkanChoiceList(
            title = stringResource(R.string.settings_seed_color),
            options = SeedColors.entries,
            selected = appearance.seedColor,
            label = { stringResource(it.label) },
            onSelect = actions.onSeedColor,
            changesLook = true,
            // One UI has no palette styles: the colour alone.
            leading = {
                Box(
                    Modifier
                        .size(24.dp)
                        .background(it.resolved(), CircleShape),
                )
            },
        )

        SettingsDialog.PaletteStyle -> BurkanChoiceList(
            title = stringResource(R.string.settings_palette_style),
            options = PaletteStyles.entries,
            selected = appearance.paletteStyle,
            label = { stringResource(it.label) },
            onSelect = actions.onPaletteStyle,
            changesLook = true,
            leading = { PaletteSwatch(it, appearance.seedColor.resolved(), appearance.themeMode.isDark()) },
        )

        SettingsDialog.RedoSetup, SettingsDialog.SwitchShellBackend -> Unit
    }
}

/**
 * What a palette style makes of the chosen colour, as one disc: its primary colour over its secondary and its
 * tertiary. The names alone say little, and two styles can differ only in the colours that are not the main one.
 *
 * The three are shown at tones of their own, the same in a light theme and a dark one: the primary light, the
 * secondary lighter still, the tertiary deeper. As the scheme's own roles they are near black in a light theme
 * and pastel in a dark one, and at one tone between them two close hues run together. Stepped in lightness, the
 * three parts stay apart whatever their hues, which is how Android's own colour pickers draw such a disc.
 */
@Composable
private fun PaletteSwatch(style: PaletteStyles, seedColor: Color, isDark: Boolean, diameter: Dp = 32.dp) {
    // Generated the way the theme generates its own, so the hues are the ones choosing the row would give.
    val scheme = rememberDynamicScheme(
        seedColor = seedColor,
        isDark = isDark,
        style = style.style,
        specVersion = ColorSpec.SpecVersion.SPEC_2026,
    )
    val primary = Color(scheme.primaryPalette.tone(SWATCH_PRIMARY_TONE))
    val secondary = Color(scheme.secondaryPalette.tone(SWATCH_SECONDARY_TONE))
    val tertiary = Color(scheme.tertiaryPalette.tone(SWATCH_TERTIARY_TONE))
    SwatchDisc(primary, secondary, tertiary, diameter)
}

/**
 * What the wallpaper's colour gives: the phone's own scheme, whatever palette style is chosen here. Its palettes are
 * Android's, at the same tones as [PaletteSwatch]'s: 200 is tone 80, 100 is tone 90, 400 is tone 60.
 */
@Composable
private fun PhoneSwatch(diameter: Dp) {
    SwatchDisc(
        primary = colorResource(android.R.color.system_accent1_200),
        secondary = colorResource(android.R.color.system_accent2_100),
        tertiary = colorResource(android.R.color.system_accent3_400),
        diameter = diameter,
    )
}

/** A disc of three colours: [primary] across its top, [secondary] then [tertiary] in the direction of reading. */
@Composable
private fun SwatchDisc(primary: Color, secondary: Color, tertiary: Color, diameter: Dp) {
    Canvas(
        Modifier
            .size(diameter)
            .clip(CircleShape),
    ) {
        val half = Size(size.width / 2, size.height / 2)
        drawRect(primary, size = Size(size.width, half.height))
        // In the direction of reading: the secondary colour comes before the tertiary.
        val secondaryFirst = layoutDirection == LayoutDirection.Ltr
        drawRect(if (secondaryFirst) secondary else tertiary, Offset(0f, half.height), half)
        drawRect(if (secondaryFirst) tertiary else secondary, Offset(half.width, half.height), half)
    }
}

/** Material's tones run from 0, black, to 100, white. */
private const val SWATCH_PRIMARY_TONE = 80
private const val SWATCH_SECONDARY_TONE = 90
private const val SWATCH_TERTIARY_TONE = 60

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
    swatch: Color? = null,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val oneUi = LocalAppStyle.current == AppStyle.OneUi
    val underName = oneUi || LocalDensity.current.fontScale > VALUE_UNDER_NAME_ABOVE_FONT_SCALE
    // Unavailable, the row keeps its place and dims, as a switch row does.
    val content = contentColorFor(segmentContainerColor).let { if (enabled) it else it.copy(alpha = DISABLED_ALPHA) }
    BurkanSegmentItem(
        index = index,
        count = count,
        headline = stringResource(title),
        modifier = if (enabled) Modifier else Modifier.semantics { disabled() },
        supporting = if (underName) value else null,
        supportingColor = valueColor?.takeIf { enabled },
        contentColor = content,
        onClick = onClick.takeIf { enabled },
        leading = { Icon(icon, contentDescription = null) },
        trailing = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (swatch != null) Box(
                    Modifier
                        .size(14.dp)
                        .background(swatch, CircleShape),
                )
                if (!underName) {
                    TrailingValue(value, enabled)
                }
                Chevron()
            }
        },
    )
}

/** What a row is set to, or simply says, at its end. */
@Composable
private fun TrailingValue(value: String, enabled: Boolean = true) {
    val color = MaterialTheme.colorScheme.onSurfaceVariant
    Text(
        value,
        style = MaterialTheme.typography.bodyMedium,
        color = if (enabled) color else color.copy(alpha = DISABLED_ALPHA),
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

/** Marks a row that leaves the app for a page in the browser, where a chevron would promise a screen of its own. */
@Composable
private fun OutwardArrow() {
    if (LocalAppStyle.current == AppStyle.OneUi) return
    Icon(BurkanIcons.OpensOutside, contentDescription = null)
}


private const val APPLYING_ITEMS = 2
private const val CONNECTION_ITEMS = 4
private const val ABOUT_ITEMS = 5
private const val APPEARANCE_ITEMS = 5
private const val ONE_UI_APPEARANCE_ITEMS = 3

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

private fun sampleAppearance(
    appStyle: AppStyle = AppStyle.Material,
    seedColor: SeedColors = SeedColors.Blue,
) = Appearance(
    appStyle = appStyle,
    themeMode = SettingsStorage.Defaults.themeMode,
    seedColor = seedColor,
    paletteStyle = SettingsStorage.Defaults.paletteStyle,
)

@PreviewWrapper(BurkanPreviewWrapper::class)
@BurkanPreview
@Composable
private fun SettingsPreview() = SettingsContent(sample(exclusions = 3), SettingsActions())

@PreviewWrapper(BurkanPreviewWrapper::class)
@BurkanPreview
@Composable
private fun SettingsLoadingPreview() = SettingsContent(SettingsState(), SettingsActions())

/** The Appearance group, below the fold of the whole screen: the theme and the colour chosen in place. */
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

/** With the wallpaper's colour, the phone sets the palette: the row says so and cannot be opened. */
@BurkanPreview
@Composable
private fun SettingsWallpaperPreview() {
    BurkanPreviewTheme(seedColor = SeedColors.Wallpaper) {
        AppearancePreview(sampleAppearance(seedColor = SeedColors.Wallpaper))
    }
}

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
    BurkanPreviewTheme(fontScale = LargeFontScale) {
        SettingsContent(sample(), SettingsActions())
    }
}

@BurkanPreview
@Composable
private fun SettingsPaletteStyleSheetTealPreview() {
    BurkanPreviewTheme(seedColor = SeedColors.Teal) {
        BurkanSheetPreview {
            AppearanceChoices(
                SettingsDialog.PaletteStyle,
                sampleAppearance().copy(seedColor = SeedColors.Teal),
                SettingsActions(),
            )
        }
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
