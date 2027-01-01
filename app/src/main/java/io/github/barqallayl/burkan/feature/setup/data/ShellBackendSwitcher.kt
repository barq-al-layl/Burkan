package io.github.barqallayl.burkan.feature.setup.data

import dev.zacsweers.metro.Inject
import io.github.barqallayl.burkan.core.model.ShellBackend
import io.github.barqallayl.burkan.core.storage.DeviceStateStorage
import io.github.barqallayl.burkan.core.storage.SettingsStorage
import io.github.barqallayl.burkan.feature.setup.model.SHARED_STEPS
import kotlinx.coroutines.flow.first

/**
 * Changes the way to a shell. Each has steps of its own, so setup keeps the ones the two start with and goes through the
 * rest again, and is no longer complete: `App.kt` shows Setup. The pairing is kept, for the way back.
 *
 * Settings and Setup's own screens offer it.
 */
@Inject
class ShellBackendSwitcher(
    private val settings: SettingsStorage,
    private val deviceState: DeviceStateStorage,
) {
    /**
     * Makes [target] the connection; choosing the one already in use changes nothing. It is named rather than turned to
     * the other one, so that a button tapped twice does not turn it back.
     */
    suspend fun choose(target: ShellBackend) {
        if (settings.shellBackend.first() == target) return
        settings.setShellBackend(target)
        deviceState.setSetupStepsDone(minOf(deviceState.setupStepsDone.first(), SHARED_STEPS))
        deviceState.setSetupComplete(false)
    }
}
