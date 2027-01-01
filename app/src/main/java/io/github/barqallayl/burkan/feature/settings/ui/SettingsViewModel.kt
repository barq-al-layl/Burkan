package io.github.barqallayl.burkan.feature.settings.ui

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.Named
import dev.zacsweers.metro.binding
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import io.github.barqallayl.burkan.Appearance
import io.github.barqallayl.burkan.core.di.AppBindings
import io.github.barqallayl.burkan.core.storage.DeviceStateStorage
import io.github.barqallayl.burkan.core.storage.SettingsStorage
import io.github.barqallayl.burkan.core.store.SettingsStore
import io.github.barqallayl.burkan.core.store.UserSettings
import io.github.barqallayl.burkan.core.model.ShellBackend
import io.github.barqallayl.burkan.designsystem.AppStyle
import io.github.barqallayl.burkan.designsystem.PaletteStyles
import io.github.barqallayl.burkan.designsystem.SeedColors
import io.github.barqallayl.burkan.designsystem.ThemeMode
import io.github.barqallayl.burkan.feature.apply.data.AutoApply
import io.github.barqallayl.burkan.feature.settings.model.About
import io.github.barqallayl.burkan.feature.setup.data.ShellBackendSwitcher
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.combine
import org.orbitmvi.orbit.OrbitContainerHost
import org.orbitmvi.orbit.viewmodel.orbitContainer

@Immutable
data class SettingsValues(
    val applyOnBoot: Boolean,
    val shellBackend: ShellBackend,
    val turnOffWirelessDebugging: Boolean,
    val allowExternalTriggers: Boolean,
    val exclusionCount: Int,
    val appearance: Appearance,
)

/** The sheets and the dialog Settings can show; one at a time. */
enum class SettingsDialog {
    Style,
    ThemeMode,
    Color,
    PaletteStyle,
    RedoSetup,
    SwitchShellBackend,
}

/** [values] is null until the settings have been read, which the store has usually done before the screen opens. */
@Immutable
data class SettingsState(
    val values: SettingsValues? = null,
    val dialog: SettingsDialog? = null,
    val version: String = "",
)

sealed interface SettingsSideEffect {
    data object Back : SettingsSideEffect
    data object OpenExclusions : SettingsSideEffect
    data object OpenLicences : SettingsSideEffect

    /** Burkan's page of notification settings, in Android's Settings. */
    data object OpenNotificationSettings : SettingsSideEffect
    data class OpenUrl(val url: String) : SettingsSideEffect
}

@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class, binding = binding<ViewModel>())
class SettingsViewModel(
    private val settings: SettingsStorage,
    private val store: SettingsStore,
    private val deviceState: DeviceStateStorage,
    private val autoApply: AutoApply,
    private val shellBackendSwitcher: ShellBackendSwitcher,
    @Named(AppBindings.APP_VERSION) version: String,
) : OrbitContainerHost<SettingsState, SettingsState, SettingsSideEffect>, ViewModel() {

    override val container = orbitContainer<SettingsState, SettingsSideEffect>(
        SettingsState(
            values = store.settings.value?.toValues(SettingsStorage.Defaults.ALLOW_EXTERNAL_TRIGGERS),
            version = version,
        ),
    ) {
        combine(store.settings.filterNotNull(), settings.allowExternalTriggers) { user, allow -> user.toValues(allow) }
            .collect { values -> reduce { state.copy(values = values) } }
    }

    private fun UserSettings.toValues(allowExternalTriggers: Boolean) = SettingsValues(
        applyOnBoot,
        shellBackend,
        turnOffWirelessDebugging,
        allowExternalTriggers,
        exclusions.size,
        appearance,
    )

    fun setApplyOnBoot(enabled: Boolean) = intent { autoApply.setEnabled(enabled) }

    fun setTurnOffWirelessDebugging(enabled: Boolean) =
        intent { settings.setTurnOffWirelessDebugging(enabled) }

    fun setAllowExternalTriggers(enabled: Boolean) = intent { settings.setAllowExternalTriggers(enabled) }

    fun openExclusions() = intent { postSideEffect(SettingsSideEffect.OpenExclusions) }

    fun openNotificationSettings() = intent { postSideEffect(SettingsSideEffect.OpenNotificationSettings) }

    fun show(dialog: SettingsDialog) = intent { reduce { state.copy(dialog = dialog) } }

    fun dismissDialog() = intent { reduce { state.copy(dialog = null) } }

    // The appearance sheets stay open after a choice, the app changing behind them so the choice can be compared;
    // the style's sheet, which a style changes as much as the screen, closes (see SettingsScreen).

    fun setAppStyle(style: AppStyle) = intent { settings.setAppStyle(style) }

    fun setThemeMode(mode: ThemeMode) = intent { settings.setThemeMode(mode) }

    fun setPureBlack(enabled: Boolean) = intent { settings.setPureBlack(enabled) }

    fun setSeedColor(color: SeedColors) = intent { settings.setSeedColor(color) }

    fun setPaletteStyle(style: PaletteStyles) = intent { settings.setPaletteStyle(style) }

    /** Forgets the pairing and starts setup from its first step; `App.kt` then shows Setup, not Welcome. */
    fun confirmRedoSetup() = intent {
        reduce { state.copy(dialog = null) }
        autoApply.stopWaiting()
        deviceState.setWelcomeSeen(true)
        deviceState.setPaired(false)
        deviceState.setSetupStepsDone(0)
        deviceState.setSetupComplete(false)
    }

    /** Makes [target] the way to a shell, and starts setup again after the steps the two share; `App.kt` then shows Setup. */
    fun confirmSwitchShellBackend(target: ShellBackend) = intent {
        reduce { state.copy(dialog = null) }
        autoApply.stopWaiting()
        shellBackendSwitcher.choose(target)
    }

    fun openSource() = intent { postSideEffect(SettingsSideEffect.OpenUrl(About.SOURCE_URL)) }

    fun reportProblem() = intent { postSideEffect(SettingsSideEffect.OpenUrl(About.REPORT_URL)) }

    fun openLicence() = intent { postSideEffect(SettingsSideEffect.OpenUrl(About.LICENCE_URL)) }

    fun openLicences() = intent { postSideEffect(SettingsSideEffect.OpenLicences) }

    fun back() = intent { postSideEffect(SettingsSideEffect.Back) }
}
