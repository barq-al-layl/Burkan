package io.github.barqallayl.burkan.feature.apply.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.Named
import dev.zacsweers.metro.SingleIn
import io.github.barqallayl.burkan.core.storage.DataStoreDeviceStateStorage
import io.github.barqallayl.burkan.core.storage.dataOrEmpty
import io.github.barqallayl.burkan.core.storage.editOrLog
import kotlinx.coroutines.flow.first
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

/**
 * Runs to Vulkan that the phone did not live to see the end of. [CrashWatch] sees parts of the phone crash and takes it
 * back; this is for when there is nobody left to: the whole phone froze or restarted, or could no longer be reached and
 * its owner restarted it. Left at that, the apply after the restart would do it all again, every time.
 */
interface UnfinishedRuns {
    /** A run is about to put the phone on Vulkan, [at] this moment. Kept until [ended], through a restart too. */
    suspend fun begins(at: Instant)

    /** The run got to its end, whatever that was, with the phone still answering. */
    suspend fun ended()

    /** When the run that has not ended began; null when there is none. */
    suspend fun began(): Instant?

    /**
     * The phone is back from a restart, [at] this moment. Counts it if it cut a run short, forgets the run, and answers
     * how many restarts in a row have, this one with them. A run can lose its connection for good on a phone that is
     * well, so a restart later than [CUT_SHORT_WITHIN] is not laid to the run: the phone was in use in between.
     */
    suspend fun countRestart(at: Instant): Int

    companion object {
        /** How long after a run began a restart is taken for the end of it. */
        val CUT_SHORT_WITHIN = 1.hours

        fun cutsShort(began: Instant?, restart: Instant): Boolean =
            began != null && restart - began in Duration.ZERO..CUT_SHORT_WITHIN
    }
}

@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
class DataStoreUnfinishedRuns(
    @Named(DataStoreDeviceStateStorage.DEVICE_STATE_STORE) private val dataStore: DataStore<Preferences>,
) : UnfinishedRuns {

    override suspend fun begins(at: Instant) {
        dataStore.editOrLog { it[BEGAN] = at.toEpochMilliseconds() }
    }

    override suspend fun ended() {
        dataStore.editOrLog { it.remove(BEGAN) }
    }

    override suspend fun began(): Instant? = dataStore.dataOrEmpty.first()[BEGAN]?.let(Instant::fromEpochMilliseconds)

    override suspend fun countRestart(at: Instant): Int {
        dataStore.editOrLog {
            val began = it[BEGAN]?.let(Instant::fromEpochMilliseconds)
            it[IN_A_ROW] = if (UnfinishedRuns.cutsShort(began, at)) (it[IN_A_ROW] ?: 0) + 1 else 0
            it.remove(BEGAN)
        }
        return dataStore.dataOrEmpty.first()[IN_A_ROW] ?: 0
    }

    private companion object {
        val BEGAN = longPreferencesKey("vulkan_run_began")
        val IN_A_ROW = intPreferencesKey("vulkan_runs_unfinished_in_a_row")
    }
}
