package io.github.barqallayl.burkan.feature.apply

import android.app.Application
import android.app.ForegroundServiceStartNotAllowedException
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding
import dev.zacsweers.metrox.android.ServiceKey
import io.github.barqallayl.burkan.R
import io.github.barqallayl.burkan.core.model.AppError
import io.github.barqallayl.burkan.core.model.enumOrNull
import io.github.barqallayl.burkan.core.model.messageRes
import io.github.barqallayl.burkan.core.model.settingsPage
import io.github.barqallayl.burkan.core.shell.PackageName
import io.github.barqallayl.burkan.core.ui.batteryExemptionIntent
import io.github.barqallayl.burkan.feature.apply.data.ApplyController
import io.github.barqallayl.burkan.feature.apply.data.ApplyRunState
import io.github.barqallayl.burkan.feature.apply.data.AutoApply
import io.github.barqallayl.burkan.feature.apply.data.RunAlerts
import io.github.barqallayl.burkan.feature.apply.data.RunOutcome
import io.github.barqallayl.burkan.feature.apply.data.RunPhase
import io.github.barqallayl.burkan.feature.apply.model.ApplyError
import io.github.barqallayl.burkan.feature.apply.model.ApplyKind
import io.github.barqallayl.burkan.feature.apply.model.RestartScope
import io.github.barqallayl.burkan.feature.apply.model.RunTrigger
import io.github.barqallayl.burkan.feature.apply.model.isUnattended
import io.github.barqallayl.burkan.feature.apply.ui.label
import io.github.barqallayl.burkan.feature.apply.ui.text
import io.github.barqallayl.burkan.feature.log.ui.runningLabel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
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
            val wakeLock = if (trigger.isUnattended) {
                getSystemService(PowerManager::class.java).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, WAKE_LOCK_TAG)
                    .also { it.acquire(UNATTENDED_WAKE_LOCK_TIMEOUT.inWholeMilliseconds) }
            } else {
                null
            }
            try {
                // After a restart, System UI waits for the lock: restarting it now would lock a phone just unlocked.
                execute(kind, trigger, restartScope, only)?.let { autoApply.onRunFinished(trigger, it) }
            } finally {
                if (wakeLock?.isHeld == true) wakeLock.release()
            }
            if (autoApply.isWaitingForLock()) awaitLock()
        }.also { it.invokeOnCompletion { stopIfIdle() } }
    }

    private fun awaitLock() {
        lockWait = scope.launch {
            notifications.update(notifications.waitingForLock())
            autoApply.restartSystemUiAtLocks(goOn = { queued == null }) {
                // The screen is off: keep the CPU awake for the run.
                val wakeLock = getSystemService(PowerManager::class.java)
                    .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, WAKE_LOCK_TAG)
                wakeLock.acquire(RUN_WAKE_LOCK_TIMEOUT.inWholeMilliseconds)
                runningAtLock = true
                try {
                    execute(ApplyKind.Light, RunTrigger.AtLock)
                } finally {
                    runningAtLock = false
                    if (wakeLock.isHeld) wakeLock.release()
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

        /** The button on the notice that the apply is done: restart the open apps it left behind. */
        const val ACTION_RESTART_BEHIND = "io.github.barqallayl.burkan.action.RESTART_BEHIND"

        /** The button on the notice that a run could not start from the background: start it. */
        const val ACTION_START_REQUESTED = "io.github.barqallayl.burkan.action.START_REQUESTED"

        private const val WAKE_LOCK_TAG = "Burkan:apply"
        private val RUN_WAKE_LOCK_TIMEOUT = 2.minutes

        /** A full apply was measured at 73 seconds; this is the most the CPU is held awake for one. */
        private val UNATTENDED_WAKE_LOCK_TIMEOUT = 5.minutes
    }
}

/** The run's notifications: its progress while it lasts, and a failure that outlives it. */
@Inject
@ContributesBinding(AppScope::class)
class ApplyNotifications(private val application: Application) : RunAlerts {

    private val manager = application.getSystemService(NotificationManager::class.java)

    fun createChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            application.getString(R.string.apply_channel_name),
            NotificationManager.IMPORTANCE_LOW,
        ).apply { description = application.getString(R.string.apply_channel_description) }
        manager.createNotificationChannel(channel)
    }

    /**
     * A channel of its own for the word that the apply after a restart is done, so that someone who does not want
     * to be told can turn that off in the phone's settings and still hear of a run that failed.
     */
    private fun createAppliedChannel() {
        val channel = NotificationChannel(
            APPLIED_CHANNEL_ID,
            application.getString(R.string.applied_channel_name),
            NotificationManager.IMPORTANCE_LOW,
        ).apply { description = application.getString(R.string.applied_channel_description) }
        manager.createNotificationChannel(channel)
    }

    override fun showApplied(behind: Int) {
        createAppliedChannel()
        val builder = NotificationCompat.Builder(application, APPLIED_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(application.getString(R.string.applied_title))
            .setContentIntent(openApp())
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
        if (behind > 0) {
            // Apps that started before the run keep OpenGL: the notice offers to restart them, as Home does.
            val text = application.resources.getQuantityString(R.plurals.applied_behind_text, behind, behind)
            val restart = PendingIntent.getForegroundService(
                application,
                0,
                // An action of its own. Extras do not tell two intents apart, so without one this button and the
                // one in showNotStarted would be the same PendingIntent, each doing what the other last said.
                Intent(application, ApplyService::class.java)
                    .setAction(ApplyService.ACTION_RESTART_BEHIND)
                    .putExtra(ApplyService.EXTRA_KIND, ApplyKind.OpenApps.name),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            builder.setContentText(text)
                .setStyle(NotificationCompat.BigTextStyle().bigText(text))
                .addAction(0, application.getString(R.string.home_behind_action), restart)
        } else {
            builder.setContentText(application.getString(R.string.applied_text))
        }
        val notification = builder.build()
        // A run that failed earlier in this restart has been put right: its notice gives way to this one.
        manager.cancel(FAILURE_ID)
        manager.notify(APPLIED_ID, notification)
    }

    fun progress(kind: ApplyKind, state: ApplyRunState): Notification {
        val title = kind.runningLabel
        val cancel = PendingIntent.getService(
            application,
            0,
            Intent(application, ApplyService::class.java).setAction(ApplyService.ACTION_CANCEL),
            PendingIntent.FLAG_IMMUTABLE,
        )
        val running = state as? ApplyRunState.Running
        return base()
            .setContentTitle(application.getString(title))
            .setContentText(running?.let(::progressText))
            .setOngoing(true)
            // A run started from the app's screens is one the user is waiting on, and a full apply opens other
            // apps over Burkan: Android 16 and newer may show it as a Live Update, at the top of the shade and as
            // a chip in the status bar, unless the user has turned that off for the app. The run after a restart,
            // the one at the lock and those from the tile, a shortcut or another app are left as they are.
            .setRequestPromotedOngoing(running?.trigger == RunTrigger.Manual)
            .setStyle(running?.let(::runProgress) ?: NotificationCompat.ProgressStyle().setProgressIndeterminate(true))
            .addAction(0, application.getString(R.string.apply_cancel_action), cancel)
            .build()
    }

    /** What the run is doing, and how far a step over many apps has got: "Closing 612 apps · 125 of 612". */
    private fun progressText(run: ApplyRunState.Running): String {
        val doing = application.resources.text(run.phase.label())
        val progress = (run.phase as? RunPhase.Step)?.progress ?: return doing
        val count = application.getString(R.string.home_step_progress, progress.done, progress.total)
        return application.getString(R.string.apply_progress_text, doing, count)
    }

    fun update(notification: Notification) {
        manager.notify(ONGOING_ID, notification)
    }

    override fun showFailure(error: AppError?) {
        createChannel()
        val text = application.getString(error?.messageRes() ?: R.string.apply_failed_text)
        val builder = base()
            .setContentTitle(application.getString(R.string.apply_failed_title))
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            // The message says what went wrong; trying again is this button's, as it is the screen's.
            .addAction(0, application.getString(R.string.apply_retry_action), applyAgain())
            .setAutoCancel(true)
        // A setting left as the run had it is looked at where it is set.
        (error as? ApplyError.SettingNotRestored)?.setting?.settingsPage?.let { page ->
            val open = PendingIntent.getActivity(application, 0, Intent(page), PendingIntent.FLAG_IMMUTABLE)
            builder.addAction(0, application.getString(R.string.apply_open_setting_action), open)
        }
        manager.notify(FAILURE_ID, builder.build())
    }

    /** Starts the apply that runs by itself again, from a notification's action. */
    private fun applyAgain(): PendingIntent = PendingIntent.getForegroundService(
        application,
        0,
        Intent(application, ApplyService::class.java).setAction(ApplyService.ACTION_AUTOMATIC),
        PendingIntent.FLAG_IMMUTABLE,
    )

    /** Shown while the service waits for the phone to lock, with a way to stop waiting. */
    fun waitingForLock(): Notification {
        val cancel = PendingIntent.getService(
            application,
            0,
            Intent(application, ApplyService::class.java).setAction(ApplyService.ACTION_CANCEL),
            PendingIntent.FLAG_IMMUTABLE,
        )
        val text = application.getString(R.string.apply_waiting_for_lock_text)
        return base()
            .setContentTitle(application.getString(R.string.apply_waiting_for_lock_title))
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setOngoing(true)
            .addAction(0, application.getString(R.string.apply_cancel_action), cancel)
            .build()
    }

    override fun showReadyToApply() {
        createChannel()
        val notification = base()
            .setContentTitle(application.getString(R.string.apply_ready_title))
            .setContentText(application.getString(R.string.apply_ready_text))
            .addAction(0, application.getString(R.string.apply_ready_action), applyAgain())
            .setAutoCancel(true)
            .build()
        manager.notify(FAILURE_ID, notification)
    }

    override fun showNotStarted(kind: ApplyKind) {
        createChannel()
        // Tapped, the notification is the user's own doing, which Android lets start the service.
        val start = PendingIntent.getForegroundService(
            application,
            0,
            Intent(application, ApplyService::class.java)
                .setAction(ApplyService.ACTION_START_REQUESTED)
                .putExtra(ApplyService.EXTRA_KIND, kind.name)
                .putExtra(ApplyService.EXTRA_TRIGGER, RunTrigger.External.name),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val power = application.getSystemService(PowerManager::class.java)
        val restricted = !power.isIgnoringBatteryOptimizations(application.packageName)
        val text = application.getString(
            if (restricted) R.string.apply_not_started_restricted_text else R.string.apply_not_started_text,
        )
        val builder = base()
            .setContentTitle(application.getString(R.string.apply_not_started_title))
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .addAction(0, application.getString(R.string.apply_not_started_action), start)
            .setAutoCancel(true)
        // The restriction is what stopped it, so lifting it is offered where it is named.
        if (restricted) {
            val unrestrict = PendingIntent.getActivity(
                application,
                0,
                batteryExemptionIntent(application),
                PendingIntent.FLAG_IMMUTABLE,
            )
            builder.addAction(0, application.getString(R.string.apply_not_started_unrestrict_action), unrestrict)
        }
        manager.notify(FAILURE_ID, builder.build())
    }

    private fun base(): NotificationCompat.Builder = NotificationCompat.Builder(application, CHANNEL_ID)
        .setSmallIcon(R.drawable.ic_notification)
        .setOnlyAlertOnce(true)
        .setContentIntent(openApp())

    private fun openApp(): PendingIntent? {
        val launch = application.packageManager.getLaunchIntentForPackage(application.packageName) ?: return null
        return PendingIntent.getActivity(application, 0, launch, PendingIntent.FLAG_IMMUTABLE)
    }

    companion object {
        const val CHANNEL_ID = "apply"
        const val ONGOING_ID = 10
        const val FAILURE_ID = 11
        const val APPLIED_CHANNEL_ID = "applied"
        const val APPLIED_ID = 12
    }
}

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
     * Starts a run nobody is watching: from a shortcut, or from another app. [trigger] says which. False when Android does not let the app start it from the background.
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
                    if (only != null) putExtra(
                        ApplyService.EXTRA_PACKAGES,
                        only.map { it.value }.toTypedArray(),
                    )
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
