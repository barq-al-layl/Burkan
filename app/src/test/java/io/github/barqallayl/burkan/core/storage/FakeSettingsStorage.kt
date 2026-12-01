package io.github.barqallayl.burkan.core.storage

import io.github.barqallayl.burkan.core.model.ShellBackend
import io.github.barqallayl.burkan.core.shell.PackageName
import io.github.barqallayl.burkan.designsystem.AppStyle
import io.github.barqallayl.burkan.designsystem.PaletteStyles
import io.github.barqallayl.burkan.designsystem.SeedColors
import io.github.barqallayl.burkan.designsystem.ThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

/** Holds what is written, starting from the defaults. */
class FakeSettingsStorage : SettingsStorage {
    override val appStyle = MutableStateFlow(SettingsStorage.Defaults.appStyle)
    override val themeMode = MutableStateFlow(SettingsStorage.Defaults.themeMode)
    override val seedColor = MutableStateFlow(SettingsStorage.Defaults.seedColor)
    override val paletteStyle = MutableStateFlow(SettingsStorage.Defaults.paletteStyle)
    override val pureBlack = MutableStateFlow(SettingsStorage.Defaults.PURE_BLACK)
    override val applyOnBoot = MutableStateFlow(SettingsStorage.Defaults.APPLY_ON_BOOT)
    override val shellBackend = MutableStateFlow(SettingsStorage.Defaults.shellBackend)
    override val turnOffWirelessDebugging =
        MutableStateFlow(SettingsStorage.Defaults.TURN_OFF_WIRELESS_DEBUGGING)
    override val allowExternalTriggers = MutableStateFlow(SettingsStorage.Defaults.ALLOW_EXTERNAL_TRIGGERS)
    override val userExclusions = MutableStateFlow(emptySet<PackageName>())

    override suspend fun setAppStyle(style: AppStyle) {
        appStyle.value = style
    }

    override suspend fun setThemeMode(mode: ThemeMode) {
        themeMode.value = mode
    }

    override suspend fun setSeedColor(color: SeedColors) {
        seedColor.value = color
    }

    override suspend fun setPaletteStyle(style: PaletteStyles) {
        paletteStyle.value = style
    }

    override suspend fun setPureBlack(enabled: Boolean) {
        pureBlack.value = enabled
    }

    override suspend fun setApplyOnBoot(enabled: Boolean) {
        applyOnBoot.value = enabled
    }

    override suspend fun setShellBackend(backend: ShellBackend) {
        shellBackend.value = backend
    }

    override suspend fun setTurnOffWirelessDebugging(enabled: Boolean) {
        turnOffWirelessDebugging.value = enabled
    }

    override suspend fun setAllowExternalTriggers(enabled: Boolean) {
        allowExternalTriggers.value = enabled
    }

    override suspend fun updateUserExclusions(change: (Set<PackageName>) -> Set<PackageName>) {
        userExclusions.update(change)
    }
}
