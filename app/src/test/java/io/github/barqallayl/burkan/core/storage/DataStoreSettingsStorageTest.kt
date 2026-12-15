package io.github.barqallayl.burkan.core.storage

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import io.github.barqallayl.burkan.core.model.ShellBackend
import io.github.barqallayl.burkan.core.shell.PackageName
import io.github.barqallayl.burkan.designsystem.PaletteStyles
import io.github.barqallayl.burkan.designsystem.SeedColors
import io.github.barqallayl.burkan.designsystem.ThemeMode
import java.io.File
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DataStoreSettingsStorageTest {

    @get:Rule
    val folder = TemporaryFolder()

    // The key names are spelled out rather than shared, so renaming one, which loses what users chose, fails here.
    private val themeModeKey = stringPreferencesKey("theme_mode")
    private val shellBackendKey = stringPreferencesKey("shell_backend")
    private val seedColorKey = stringPreferencesKey("seed_color")
    private val paletteStyleKey = stringPreferencesKey("palette_style")

    @Test
    fun `a fresh install reads the defaults`() = runTest {
        val storage = DataStoreSettingsStorage(dataStore())

        assertEquals(SettingsStorage.Defaults.themeMode, storage.themeMode.first())
    }

    @Test
    fun `stored choices are read back`() = runTest {
        val dataStore = dataStore()
        dataStore.edit {
            it[themeModeKey] = "Dark"
        }
        val storage = DataStoreSettingsStorage(dataStore)

        assertEquals(ThemeMode.Dark, storage.themeMode.first())
    }

    @Test
    fun `values this version does not know read as the defaults`() = runTest {
        val dataStore = dataStore()
        dataStore.edit {
            it[themeModeKey] = "Sepia"
        }
        val storage = DataStoreSettingsStorage(dataStore)

        assertEquals(SettingsStorage.Defaults.themeMode, storage.themeMode.first())
    }

    @Test
    fun `the Material style starts in blue, in tonal spot`() = runTest {
        val storage = DataStoreSettingsStorage(dataStore())

        assertEquals(SeedColors.Blue, storage.seedColor.first())
        assertEquals(PaletteStyles.TonalSpot, storage.paletteStyle.first())
    }

    @Test
    fun `a colour and a palette style chosen in version 1_2_0 come back`() = runTest {
        val dataStore = dataStore()
        // As version 1.2.0 wrote them, before the choice was taken away and offered again.
        dataStore.edit {
            it[seedColorKey] = "Teal"
            it[paletteStyleKey] = "Vibrant"
        }
        val storage = DataStoreSettingsStorage(dataStore)

        assertEquals(SeedColors.Teal, storage.seedColor.first())
        assertEquals(PaletteStyles.Vibrant, storage.paletteStyle.first())
    }

    @Test
    fun `the restart settings are on by default and nothing is excluded`() = runTest {
        val storage = DataStoreSettingsStorage(dataStore())

        assertTrue(storage.applyOnBoot.first())
        assertTrue(storage.turnOffWirelessDebugging.first())
        assertTrue(storage.allowExternalTriggers.first())
        assertEquals(emptySet(), storage.userExclusions.first())
    }

    @Test
    fun `the shell comes from wireless debugging until the user chooses Shizuku`() = runTest {
        val dataStore = dataStore()
        val storage = DataStoreSettingsStorage(dataStore)
        assertEquals(ShellBackend.WirelessDebugging, storage.shellBackend.first())

        storage.setShellBackend(ShellBackend.Shizuku)
        assertEquals(ShellBackend.Shizuku, storage.shellBackend.first())
        assertEquals("Shizuku", dataStore.data.first()[shellBackendKey])

        dataStore.edit { it[shellBackendKey] = "Adb" }
        assertEquals(ShellBackend.WirelessDebugging, storage.shellBackend.first())
    }

    @Test
    fun `every setting written reads back`() = runTest {
        val storage = DataStoreSettingsStorage(dataStore())
        val excluded = setOf(PackageName.known("com.example.notes"), PackageName.known("org.example.chat"))

        storage.setThemeMode(ThemeMode.Light)
        storage.setSeedColor(SeedColors.Wallpaper)
        storage.setPaletteStyle(PaletteStyles.Cmf)
        storage.setApplyOnBoot(false)
        storage.setTurnOffWirelessDebugging(false)
        storage.setAllowExternalTriggers(false)
        storage.updateUserExclusions { excluded }

        assertEquals(ThemeMode.Light, storage.themeMode.first())
        assertEquals(SeedColors.Wallpaper, storage.seedColor.first())
        assertEquals(PaletteStyles.Cmf, storage.paletteStyle.first())
        assertFalse(storage.applyOnBoot.first())
        assertFalse(storage.turnOffWirelessDebugging.first())
        assertFalse(storage.allowExternalTriggers.first())
        assertEquals(excluded, storage.userExclusions.first())
    }

    @Test
    fun `two changes to the exclusions at once both land`() = runTest {
        val storage = DataStoreSettingsStorage(dataStore())
        val notes = PackageName.known("com.example.notes")
        val chat = PackageName.known("org.example.chat")

        listOf(notes, chat).map { app -> async { storage.updateUserExclusions { it + app } } }.awaitAll()

        assertEquals(setOf(notes, chat), storage.userExclusions.first())
    }

    @Test
    fun `a stored exclusion that is not a package name never comes back out`() = runTest {
        val dataStore = dataStore()
        dataStore.edit { it[stringSetPreferencesKey("user_exclusions")] = setOf("com.example.notes", "a;reboot") }

        val exclusions = DataStoreSettingsStorage(dataStore).userExclusions.first()

        assertEquals(setOf(PackageName.known("com.example.notes")), exclusions)
    }

    private fun TestScope.dataStore(): DataStore<Preferences> = PreferenceDataStoreFactory.create(
        scope = backgroundScope,
        produceFile = { File(folder.root, "settings.preferences_pb") },
    )
}
