package io.github.barqallayl.burkan.core.storage

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DataStoreDeviceStateStorageTest {

    @get:Rule
    val folder = TemporaryFolder()

    private fun TestScope.dataStore() =
        preferencesStore(backgroundScope) { File(folder.root, "device_state.preferences_pb") }

    @Test
    fun `Welcome left for Setup is seen, and behind Setup until setup is complete`() = runTest {
        val storage = DataStoreDeviceStateStorage(dataStore())
        assertFalse(storage.isWelcomeBehindSetup.first())

        storage.leaveWelcomeForSetup()
        assertTrue(storage.isWelcomeSeen.first())
        assertTrue(storage.isWelcomeBehindSetup.first())

        // Another connection, chosen part way, does not make it any less the first setup.
        storage.setSetupComplete(false)
        assertTrue(storage.isWelcomeBehindSetup.first())

        storage.setSetupComplete(true)
        assertFalse(storage.isWelcomeBehindSetup.first())
    }

    @Test
    fun `setup run again has no Welcome behind it`() = runTest {
        val storage = DataStoreDeviceStateStorage(dataStore())
        storage.leaveWelcomeForSetup()
        storage.setSetupComplete(true)

        storage.setWelcomeSeen(true)
        storage.setSetupComplete(false)

        assertFalse(storage.isWelcomeBehindSetup.first())
    }

    @Test
    fun `a phone updated part way through setup has no Welcome behind it`() = runTest {
        val dataStore = dataStore()
        dataStore.edit { it[booleanPreferencesKey("welcome_seen")] = true }

        assertFalse(DataStoreDeviceStateStorage(dataStore).isWelcomeBehindSetup.first())
    }
}
