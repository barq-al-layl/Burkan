package io.github.barqallayl.burkan.feature.apply.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import java.io.File
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class DataStoreUnfinishedRunsTest {

    @get:Rule
    val folder = TemporaryFolder()

    @Test
    fun `restarts that cut a run short are counted while they come in a row`() = runTest {
        val runs = DataStoreUnfinishedRuns(dataStore())
        assertEquals(0, runs.countRestart(now), "nothing has run yet")

        runs.begins(now)
        assertEquals(1, runs.countRestart(now + 2.minutes))
        runs.begins(now)
        assertEquals(2, runs.countRestart(now + 2.minutes))

        runs.begins(now)
        runs.ended()
        assertEquals(0, runs.countRestart(now + 2.minutes), "a run that got to its end starts the count again")
    }

    @Test
    fun `a restart with no run before it starts the count again too`() = runTest {
        val runs = DataStoreUnfinishedRuns(dataStore())
        runs.begins(now)
        assertEquals(1, runs.countRestart(now + 2.minutes))

        assertEquals(0, runs.countRestart(now + 4.minutes))
    }

    @Test
    fun `a restart long after a run lost its connection did not cut it short`() = runTest {
        val runs = DataStoreUnfinishedRuns(dataStore())
        repeat(3) {
            runs.begins(now)
            assertEquals(now, runs.began())
            assertEquals(0, runs.countRestart(now + 3.days))
            assertNull(runs.began(), "forgotten all the same")
        }

        runs.begins(now)
        assertEquals(0, runs.countRestart(now - 1.minutes), "the clock was set back, which says nothing")
    }

    private val now = FixedClock.now()

    private fun TestScope.dataStore(): DataStore<Preferences> = PreferenceDataStoreFactory.create(
        scope = backgroundScope,
        produceFile = { File(folder.root, "device_state.preferences_pb") },
    )
}
