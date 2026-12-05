package io.github.barqallayl.burkan.core.storage

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import io.github.barqallayl.burkan.designsystem.AppStyle
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import kotlin.test.assertEquals

/**
 * Material is the first look on every phone for a new install, while an install from before it keeps the style it
 * was showing: One UI on a Samsung, unless its user chose otherwise.
 */
class SettleAppStyleTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val file get() = File(folder.root, "settings.preferences_pb")

    // Spelled out, as in DataStoreSettingsStorageTest: renaming the key loses what users chose.
    private val appStyleKey = stringPreferencesKey("app_style")
    private val themeModeKey = stringPreferencesKey("theme_mode")

    @Test
    fun `a new install on a Samsung starts in Material`() = runTest {
        assertEquals(AppStyle.Material, styleOn(SAMSUNG, updated = false))
    }

    @Test
    fun `an install updated from before on a Samsung stays in One UI`() = runTest {
        assertEquals(AppStyle.OneUi, styleOn(SAMSUNG, updated = true))
    }

    @Test
    fun `an install updated from before on another phone stays in Material`() = runTest {
        assertEquals(AppStyle.Material, styleOn(PIXEL, updated = true))
    }

    @Test
    fun `settings restored from an earlier install on a Samsung stay in One UI`() = runTest {
        opened(migration = null) { store -> store.edit { it[themeModeKey] = "Dark" } }

        assertEquals(AppStyle.OneUi, styleOn(SAMSUNG, updated = false))
    }

    @Test
    fun `a style the user chose is kept`() = runTest {
        opened(migration = null) { store -> store.edit { it[appStyleKey] = "Material" } }

        assertEquals(AppStyle.Material, styleOn(SAMSUNG, updated = true))
    }

    @Test
    fun `a new install's style is written down, so a later update does not take it for an old one`() = runTest {
        styleOn(SAMSUNG, updated = false)

        assertEquals("Material", opened(migration = null) { store -> store.data.first()[appStyleKey] })
        assertEquals(AppStyle.Material, styleOn(SAMSUNG, updated = true))
    }

    /** The style the app reads on a phone by [manufacturer], opening the store as the app does. */
    private suspend fun styleOn(manufacturer: String, updated: Boolean): AppStyle =
        opened(SettleAppStyle(manufacturer) { updated }) { store -> DataStoreSettingsStorage(store).appStyle.first() }

    /**
     * Opens the store over the one file for [block], then closes it: DataStore refuses a second store over a file
     * while the first is still open, and each test opens it more than once, as the app does on each start.
     */
    private suspend fun <T> opened(migration: SettleAppStyle?, block: suspend (DataStore<Preferences>) -> T): T {
        val job = Job()
        val store = PreferenceDataStoreFactory.create(
            migrations = listOfNotNull(migration),
            scope = CoroutineScope(currentCoroutineContext() + job),
            produceFile = { file },
        )
        return try {
            block(store)
        } finally {
            job.cancelAndJoin()
        }
    }

    private companion object {
        const val SAMSUNG = "samsung"
        const val PIXEL = "Google"
    }
}
