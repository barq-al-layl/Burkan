package io.github.barqallayl.burkan.feature.settings.ui

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import com.mikepenz.aboutlibraries.Libs
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import io.github.barqallayl.burkan.core.model.AppError
import arrow.core.Either
import io.github.barqallayl.burkan.feature.settings.data.LibraryStore
import io.github.barqallayl.burkan.feature.settings.model.SettingsError
import kotlinx.coroutines.flow.filterNotNull
import org.orbitmvi.orbit.OrbitContainerHost
import org.orbitmvi.orbit.viewmodel.orbitContainer

/** [libraries] is null until read, and stays null when [error] says it could not be. */
@Immutable
data class LicencesState(val libraries: Libs? = null, val error: AppError? = null)

sealed interface LicencesSideEffect {
    data object Back : LicencesSideEffect

    /** A library's own screen, with the text of its licence: [id] is its id in the list. */
    data class Open(val id: String) : LicencesSideEffect
}

@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class, binding = binding<ViewModel>())
class LicencesViewModel(
    private val store: LibraryStore,
) : OrbitContainerHost<LicencesState, LicencesState, LicencesSideEffect>, ViewModel() {

    override val container = orbitContainer<LicencesState, LicencesSideEffect>(store.libraries.value.toState()) {
        store.load()
        store.libraries.filterNotNull().collect { read -> reduce { read.toState() } }
    }

    private fun Either<SettingsError, Libs>?.toState() = LicencesState(this?.getOrNull(), this?.leftOrNull())

    fun back() = intent { postSideEffect(LicencesSideEffect.Back) }

    fun open(id: String) = intent { postSideEffect(LicencesSideEffect.Open(id)) }
}
