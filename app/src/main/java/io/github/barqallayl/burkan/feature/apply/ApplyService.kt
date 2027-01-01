package io.github.barqallayl.burkan.feature.apply

import android.app.Notification
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding
import dev.zacsweers.metrox.android.ServiceKey
import io.github.barqallayl.burkan.core.model.enumOrNull
import io.github.barqallayl.burkan.core.shell.PackageName
import io.github.barqallayl.burkan.feature.apply.data.ApplyController
import io.github.barqallayl.burkan.feature.apply.data.ApplyRunState
import io.github.barqallayl.burkan.feature.apply.data.AutoApply
import io.github.barqallayl.burkan.feature.apply.data.RunOutcome
import io.github.barqallayl.burkan.feature.apply.model.ApplyKind
import io.github.barqallayl.burkan.feature.apply.model.RestartScope
import io.github.barqallayl.burkan.feature.apply.model.RunTrigger
import io.github.barqallayl.burkan.feature.apply.model.isUnattended
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

/**
 * Keeps the app alive while a run is in progress. A full apply relaunches other apps over Burkan, and a cached
 * process can be frozen before its restore steps run. After a restart it also stays, in the foreground, until the
 * phone next locks, when it restarts System UI. An entry point only: the work is in [ApplyController] and
 * [AutoApply].
 */
@Inject
@ServiceKey
@ContributesIntoMap(AppScope::class, binding = binding<Service>())
class ApplyService(
    private val controller: ApplyController,
    private val autoApply: AutoApply,
    private val notifications: ApplyNotifications,
) : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var run: Job? = null
    private var lockWait: Job? = null

    /** True while the run at the lock is under way, inside [lockWait]. Only the main thread touches it. */
    private var runningAtLock = false

    /** A run asked for while the run at the lock was under way: started once that one has ended. */
    private var queued: (() -> Unit)? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        notifications.createChannel()
        val automatic = intent?.action == ACTION_AUTOMATIC
        val kind = if (automatic) {
            ApplyKind.Light
        } else {
            enumOrNull<ApplyKind>(intent?.getStringExtra(EXTRA_KIND))
        }
        val waiting = intent?.action == ACTION_AWAIT_LOCK || (run?.isActive != true && lockWait?.isActive == true)
        startInForeground(
            if (waiting) {
                notifications.waitingForLock()
            } else {
                notifications.progress(kind ?: ApplyKind.Light, controller.state.value)
            },
        )
        when {
            intent?.action == ACTION_CANCEL -> cancel()
            intent?.action == ACTION_AWAIT_LOCK -> if (run?.isActive != true && lockWait?.isActive != true) awaitLock()
            run?.isActive == true || kind == null -> Unit
            else -> {
                val scope = enumOrNull<RestartScope>(intent?.getStringExtra(EXTRA_SCOPE)) ?: RestartScope.All
                // Only the triggers a run can be started with from outside are taken from the intent.
                val unattended = enumOrNull<RunTrigger>(intent?.getStringExtra(EXTRA_TRIGGER))
                    ?.takeIf { it.isUnattended }
                val only = intent?.getStringArrayExtra(EXTRA_PACKAGES)
                    ?.mapNotNullTo(mutableSetOf(), PackageName::parse)
                val trigger = if (automatic) RunTrigger.Boot else unattended ?: RunTrigger.Manual
                if (runningAtLock) {
                    // The run at the lock is half way through restarting System UI. Started now, this one would
                    // find the app busy and be dropped, and ending the wait would cancel the run it lives in. It
                    // takes its turn instead.
                    queued = { start(kind, trigger, scope, only) }
                } else {
                    start(kind, trigger, scope, only)
                    // A run started by hand replaces the wait for the lock; it restarts System UI itself. The wait
                    // ends only once the run is under way: cancelled, it ends at once, on this thread, and stops
                    // the service if nothing else is running then, which takes the run that was about to start
                    // down with it.
                    lockWait?.cancel()
                }
            }
        }
        // A cancelled run is still restoring settings until it completes; it stops the service itself then.
        stopIfIdle()
        return START_NOT_STICKY
    }

    private fun start(kind: ApplyKind, trigger: RunTrigger, restartScope: RestartScope, only: Set<PackageName>?) {
        run = scope.launch {
            // A run nobody is watching may start with the screen off: keep the CPU awake until it has ended.
            val wakeLock = if (trigger.isUnattended) keepAwake(UNATTENDED_WAKE_LOCK_TIMEOUT) else null
            try {
                // After a restart, System UI waits for the lock: restarting it now would lock a phone just unlocked.
                execute(kind, trigger, restartScope, only)?.let { autoApply.onRunFinished(trigger, it) }
            } finally {
                wakeLock?.letGo()
            }
            if (autoApply.isWaitingForLock()) awaitLock()
        }.also { it.invokeOnCompletion { stopIfIdle() } }
    }

    private fun awaitLock() {
        lockWait = scope.launch {
            notifications.update(notifications.waitingForLock())
            autoApply.restartSystemUiAtLocks(goOn = { queued == null }) {
                // The screen is off: keep the CPU awake for the run.
                val wakeLock = keepAwake(RUN_WAKE_LOCK_TIMEOUT)
                runningAtLock = true
                try {
                    execute(ApplyKind.Light, RunTrigger.AtLock)
                } finally {
                    runningAtLock = false
                    wakeLock.letGo()
                    // Shown again in case the phone was unlocked first and the wait starts over.
                    notifications.update(notifications.waitingForLock())
                }
            }
            // The run that was waiting its turn. It takes the wait's place: once it has ended, it waits for the
            // lock again itself if System UI is still left for then.
            queued?.let { next ->
                queued = null
                next()
            }
        }.also { it.invokeOnCompletion { stopIfIdle() } }
    }

    /** Runs the apply, with its progress in the notification. Null when another run held the app. */
    private suspend fun execute(
        kind: ApplyKind,
        trigger: RunTrigger,
        restartScope: RestartScope = RestartScope.All,
        only: Set<PackageName>? = null,
    ): RunOutcome? {
        val progress = scope.launch {
            controller.state.collect { state ->
                if (state is ApplyRunState.Running) notifications.update(notifications.progress(kind, state))
            }
        }
        try {
            return controller.run(kind, trigger, restartScope, only)
        } finally {
            withContext(NonCancellable) { progress.cancel() }
        }
    }

    private fun cancel() {
        queued = null
        run?.cancel()
        lockWait?.let { wait ->
            wait.cancel()
            // Nothing waits for the lock any more, so Home must not say System UI will switch then.
            scope.launch { autoApply.cancelSystemUiAtLock() }.invokeOnCompletion { stopIfIdle() }
        }
    }

    /** Keeps the CPU awake until [letGo], or for [timeout] at most. */
    private fun keepAwake(timeout: Duration): PowerManager.WakeLock =
        getSystemService(PowerManager::class.java).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, WAKE_LOCK_TAG)
            .also { it.acquire(timeout.inWholeMilliseconds) }

    private fun PowerManager.WakeLock.letGo() {
        // Past its timeout it is let go already, and letting go twice is an error.
        if (isHeld) release()
    }

    private fun stopIfIdle() {
        if (run?.isCompleted != false && lockWait?.isCompleted != false) {
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }

    private fun startInForeground(notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                ApplyNotifications.ONGOING_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
            )
        } else {
            // Android 13 has no special-use type; a plain foreground service is allowed there.
            startForeground(ApplyNotifications.ONGOING_ID, notification)
        }
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        const val EXTRA_KIND = "kind"
        const val EXTRA_SCOPE = "scope"

        /** The packages an open-apps run is limited to, when it restarts one app rather than all that are behind. */
        const val EXTRA_PACKAGES = "packages"

        /** [RunTrigger.External], by name, for a run started without the app's screens. */
        const val EXTRA_TRIGGER = "trigger"
        const val ACTION_CANCEL = "io.github.barqallayl.burkan.action.CANCEL_RUN"

        /** The light apply after a restart, which skips itself when Vulkan is already in place. */
        const val ACTION_AUTOMATIC = "io.github.barqallayl.burkan.action.AUTOMATIC_RUN"

        /** Waits for the next lock to restart System UI, when a run after a restart left it for then. */
        const val ACTION_AWAIT_LOCK = "io.github.barqallayl.burkan.action.AWAIT_LOCK"

        /** The button on the notice that a run could not start from the background: start it. */
        const val ACTION_START_REQUESTED = "io.github.barqallayl.burkan.action.START_REQUESTED"

        private const val WAKE_LOCK_TAG = "Burkan:apply"
        private val RUN_WAKE_LOCK_TIMEOUT = 2.minutes

        /** A full apply was measured at 73 seconds; this is the most the CPU is held awake for one. */
        private val UNATTENDED_WAKE_LOCK_TIMEOUT = 5.minutes
    }
}
