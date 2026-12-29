package io.github.barqallayl.burkan.feature.log.ui

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import io.github.barqallayl.burkan.feature.log.data.RunLogStore
import io.github.barqallayl.burkan.feature.log.model.RunLogEntry
import kotlinx.coroutines.flow.filterNotNull
import org.orbitmvi.orbit.OrbitContainerHost
import org.orbitmvi.orbit.viewmodel.orbitContainer
import kotlin.time.Instant

/**
 * [runs] is null until the log has been read, which the store has usually done before the screen opens. [isUnreadable] says the stored log could not be read. A run is
 * identified by when it started.
 */
@Immutable
data class LogState(
    val runs: List<RunLogEntry>? = null,
    val isUnreadable: Boolean = false,
    val expanded: Set<Instant> = emptySet(),
)

sealed interface LogSideEffect {
    /** The screen turns the runs into text; a ViewModel holds no user-facing text. */
    data class Share(val runs: List<RunLogEntry>) : LogSideEffect
    data object Back : LogSideEffect
}

@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class, binding = binding<ViewModel>())
class LogViewModel(
    private val runLog: RunLogStore,
) : OrbitContainerHost<LogState, LogState, LogSideEffect>, ViewModel() {

    override val container = orbitContainer<LogState, LogSideEffect>(
        LogState(runs = runLog.log.value?.runs, isUnreadable = runLog.log.value?.isUnreadable == true),
    ) {
        runLog.log.filterNotNull().collect { log ->
            reduce { state.copy(runs = log.runs, isUnreadable = log.isUnreadable) }
        }
    }

    fun toggle(run: RunLogEntry) = intent {
        val id = run.startedAt
        reduce { state.copy(expanded = if (id in state.expanded) state.expanded - id else state.expanded + id) }
    }

    /** Export the snapshot the owner saw, even if another run arrives before sharing. */
    fun share(visible: List<RunLogEntry>) = intent {
        if (visible.isNotEmpty()) postSideEffect(LogSideEffect.Share(visible))
    }

    fun back() = intent { postSideEffect(LogSideEffect.Back) }
}
