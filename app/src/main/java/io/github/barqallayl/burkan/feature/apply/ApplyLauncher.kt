package io.github.barqallayl.burkan.feature.apply

import android.app.Application
import android.app.ForegroundServiceStartNotAllowedException
import android.content.Intent
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import io.github.barqallayl.burkan.core.shell.PackageName
import io.github.barqallayl.burkan.feature.apply.model.ApplyKind
import io.github.barqallayl.burkan.feature.apply.model.RestartScope
import io.github.barqallayl.burkan.feature.apply.model.RunTrigger

/** Starts and cancels runs. */
interface ApplyLauncher {
    /** [scope] is how many apps a full apply restarts; [only] limits an open-apps run to the packages it names. */
    fun start(kind: ApplyKind, scope: RestartScope = RestartScope.All, only: Set<PackageName>? = null)

    /** Waits for the next lock to restart System UI, if a run after a restart left it for then. */
    fun awaitLock()

    /**
     * Starts the automatic apply. False when Android does not let the app start it from the background, which it
     * allows after a restart but not always later.
     */
    fun startAutomatic(): Boolean

    /**
     * Starts a run nobody is watching: from a shortcut, or from another app. [trigger] says which. False when Android
     * does not let the app start it from the background.
     */
    fun startUnattended(kind: ApplyKind, trigger: RunTrigger): Boolean

    fun cancel()
}

@Inject
@ContributesBinding(AppScope::class)
class ServiceApplyLauncher(private val application: Application) : ApplyLauncher {

    override fun start(kind: ApplyKind, scope: RestartScope, only: Set<PackageName>?) {
        application.startForegroundService(
            Intent(application, ApplyService::class.java)
                .putExtra(ApplyService.EXTRA_KIND, kind.name)
                .putExtra(ApplyService.EXTRA_SCOPE, scope.name)
                .apply {
                    if (only != null) {
                        putExtra(
                            ApplyService.EXTRA_PACKAGES,
                            only.map { it.value }.toTypedArray(),
                        )
                    }
                },
        )
    }

    override fun awaitLock() {
        try {
            application.startForegroundService(
                Intent(application, ApplyService::class.java).setAction(ApplyService.ACTION_AWAIT_LOCK),
            )
        } catch (_: ForegroundServiceStartNotAllowedException) {
            // Asked from the background: the service that left System UI for the lock is still waiting for it.
        }
    }

    override fun startAutomatic(): Boolean = try {
        application.startForegroundService(
            Intent(application, ApplyService::class.java).setAction(ApplyService.ACTION_AUTOMATIC),
        )
        true
    } catch (_: ForegroundServiceStartNotAllowedException) {
        false
    }

    override fun startUnattended(kind: ApplyKind, trigger: RunTrigger): Boolean = try {
        application.startForegroundService(
            Intent(application, ApplyService::class.java)
                .putExtra(ApplyService.EXTRA_KIND, kind.name)
                .putExtra(ApplyService.EXTRA_TRIGGER, trigger.name),
        )
        true
    } catch (_: ForegroundServiceStartNotAllowedException) {
        false
    }

    override fun cancel() {
        application.startService(Intent(application, ApplyService::class.java).setAction(ApplyService.ACTION_CANCEL))
    }
}
