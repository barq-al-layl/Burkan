package io.github.barqallayl.burkan.core.storage

import android.os.Build
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.github.barqallayl.burkan.core.model.ShellBackend
import io.github.barqallayl.burkan.core.model.enumOrNull
import io.github.barqallayl.burkan.core.shell.PackageName
import io.github.barqallayl.burkan.designsystem.AppStyle
import io.github.barqallayl.burkan.designsystem.PaletteStyles
import io.github.barqallayl.burkan.designsystem.SeedColors
import io.github.barqallayl.burkan.designsystem.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/** The user's settings. A missing or unreadable value reads as its entry in [Defaults]. */
interface SettingsStorage {
    val appStyle: Flow<AppStyle>
    val themeMode: Flow<ThemeMode>
    val seedColor: Flow<SeedColors>
    val paletteStyle: Flow<PaletteStyles>

    /** In the Material style's dark theme, surfaces of pure black rather than the scheme's near black. */
    val pureBlack: Flow<Boolean>

    /** Apply Vulkan by itself after every restart. */
    val applyOnBoot: Flow<Boolean>

    /** Where the app gets its shell: the phone's wireless debugging, or Shizuku. */
    val shellBackend: Flow<ShellBackend>

    /** Switch wireless debugging off again after a run, when the app was the one that switched it on. */
    val turnOffWirelessDebugging: Flow<Boolean>

    /** Act on the broadcasts by which another app, Tasker for one, starts a run. */
    val allowExternalTriggers: Flow<Boolean>

    /** Apps the user never wants a full apply to restart. */
    val userExclusions: Flow<Set<PackageName>>

    suspend fun setAppStyle(style: AppStyle)
    suspend fun setThemeMode(mode: ThemeMode)
    suspend fun setSeedColor(color: SeedColors)
    suspend fun setPaletteStyle(style: PaletteStyles)
    suspend fun setPureBlack(enabled: Boolean)
    suspend fun setApplyOnBoot(enabled: Boolean)
    suspend fun setShellBackend(backend: ShellBackend)
    suspend fun setTurnOffWirelessDebugging(enabled: Boolean)
    suspend fun setAllowExternalTriggers(enabled: Boolean)

    /**
     * Replaces the user's exclusions with what [change] makes of them, read and written in one go: two changes made
     * at once both land, where reading the set, then writing it, would lose one.
     */
    suspend fun updateUserExclusions(change: (Set<PackageName>) -> Set<PackageName>)

    /**
     * What a fresh install gets, and what previews render with. The style is the exception: a Samsung phone starts
     * in One UI, which the storage decides from the phone it is on, and [appStyle] is what any other gets. The
     * colour goes with the style: [seedColor] is the one for [appStyle].
     */
    object Defaults {
        val appStyle: AppStyle = AppStyle.Material
        val themeMode: ThemeMode = ThemeMode.FollowSystem
        val seedColor: SeedColors = SeedColors.defaultFor(appStyle)
        val paletteStyle: PaletteStyles = PaletteStyles.TonalSpot

        /** On: the phones Burkan is made for have OLED screens, on which black is both deepest and dimmest. */
        const val PURE_BLACK: Boolean = true
        const val APPLY_ON_BOOT: Boolean = true
        val shellBackend: ShellBackend = ShellBackend.WirelessDebugging
        const val TURN_OFF_WIRELESS_DEBUGGING: Boolean = true

        /** On, so that automation set up before the switch existed goes on working. */
        const val ALLOW_EXTERNAL_TRIGGERS: Boolean = true
    }
}

@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
class DataStoreSettingsStorage(private val dataStore: DataStore<Preferences>) : SettingsStorage {

    private val preferences: Flow<Preferences> = dataStore.dataOrEmpty

    override val appStyle: Flow<AppStyle> =
        read { it.enumValue(Keys.appStyle) ?: AppStyle.defaultFor(Build.MANUFACTURER) }

    override val themeMode: Flow<ThemeMode> =
        read { it.enumValue(Keys.themeMode) ?: SettingsStorage.Defaults.themeMode }

    /** Until the user chooses a colour, it is the one that goes with the style in use. */
    override val seedColor: Flow<SeedColors> = read {
        it.enumValue(Keys.seedColor)
            ?: SeedColors.defaultFor(it.enumValue(Keys.appStyle) ?: AppStyle.defaultFor(Build.MANUFACTURER))
    }

    override val paletteStyle: Flow<PaletteStyles> =
        read { it.enumValue(Keys.paletteStyle) ?: SettingsStorage.Defaults.paletteStyle }

    override val pureBlack: Flow<Boolean> =
        read { it[Keys.pureBlack] ?: SettingsStorage.Defaults.PURE_BLACK }

    override val applyOnBoot: Flow<Boolean> =
        read { it[Keys.applyOnBoot] ?: SettingsStorage.Defaults.APPLY_ON_BOOT }

    override val shellBackend: Flow<ShellBackend> =
        read { it.enumValue(Keys.shellBackend) ?: SettingsStorage.Defaults.shellBackend }

    override val turnOffWirelessDebugging: Flow<Boolean> =
        read {
            it[Keys.turnOffWirelessDebugging]
                ?: SettingsStorage.Defaults.TURN_OFF_WIRELESS_DEBUGGING
        }

    override val allowExternalTriggers: Flow<Boolean> =
        read { it[Keys.allowExternalTriggers] ?: SettingsStorage.Defaults.ALLOW_EXTERNAL_TRIGGERS }

    /** A stored name that is not a valid package name is dropped: it never reaches a command. */
    override val userExclusions: Flow<Set<PackageName>> =
        read { it.userExclusions() }

    override suspend fun setAppStyle(style: AppStyle) = write(Keys.appStyle, style.name)

    override suspend fun setThemeMode(mode: ThemeMode) = write(Keys.themeMode, mode.name)

    override suspend fun setSeedColor(color: SeedColors) = write(Keys.seedColor, color.name)

    override suspend fun setPaletteStyle(style: PaletteStyles) =
        write(Keys.paletteStyle, style.name)

    override suspend fun setPureBlack(enabled: Boolean) = write(Keys.pureBlack, enabled)

    override suspend fun setApplyOnBoot(enabled: Boolean) = write(Keys.applyOnBoot, enabled)

    override suspend fun setShellBackend(backend: ShellBackend) = write(Keys.shellBackend, backend.name)

    override suspend fun setTurnOffWirelessDebugging(enabled: Boolean) =
        write(Keys.turnOffWirelessDebugging, enabled)

    override suspend fun setAllowExternalTriggers(enabled: Boolean) = write(Keys.allowExternalTriggers, enabled)

    override suspend fun updateUserExclusions(change: (Set<PackageName>) -> Set<PackageName>) {
        dataStore.editOrLog { preferences ->
            preferences[Keys.userExclusions] = change(preferences.userExclusions()).map { it.value }.toSet()
        }
    }

    private fun Preferences.userExclusions(): Set<PackageName> =
        this[Keys.userExclusions].orEmpty().mapNotNull(PackageName::parse).toSet()

    private fun <T> read(transform: (Preferences) -> T): Flow<T> =
        preferences.map(transform).distinctUntilChanged()

    private suspend fun <T> write(key: Preferences.Key<T>, value: T) {
        dataStore.editOrLog { it[key] = value }
    }

    private inline fun <reified E : Enum<E>> Preferences.enumValue(key: Preferences.Key<String>): E? =
        enumOrNull<E>(this[key])

    private object Keys {
        val appStyle = stringPreferencesKey("app_style")
        val themeMode = stringPreferencesKey("theme_mode")
        val seedColor = stringPreferencesKey("seed_color")
        val paletteStyle = stringPreferencesKey("palette_style")
        val pureBlack = booleanPreferencesKey("pure_black")
        val applyOnBoot = booleanPreferencesKey("apply_on_boot")
        val shellBackend = stringPreferencesKey("shell_backend")
        val turnOffWirelessDebugging = booleanPreferencesKey("turn_off_wireless_debugging")
        val allowExternalTriggers = booleanPreferencesKey("allow_external_triggers")
        val userExclusions = stringSetPreferencesKey("user_exclusions")
    }
}
