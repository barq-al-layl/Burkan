package io.github.barqallayl.burkan.feature.apply

import android.app.Application
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import io.github.barqallayl.burkan.MainActivity
import io.github.barqallayl.burkan.R
import io.github.barqallayl.burkan.core.model.AppError
import io.github.barqallayl.burkan.core.model.messageRes
import io.github.barqallayl.burkan.core.model.settingsPage
import io.github.barqallayl.burkan.core.ui.batteryExemptionIntent
import io.github.barqallayl.burkan.feature.apply.data.ApplyRunState
import io.github.barqallayl.burkan.feature.apply.data.RunAlerts
import io.github.barqallayl.burkan.feature.apply.data.RunPhase
import io.github.barqallayl.burkan.feature.apply.model.ApplyError
import io.github.barqallayl.burkan.feature.apply.model.ApplyKind
import io.github.barqallayl.burkan.feature.apply.model.RunTrigger
import io.github.barqallayl.burkan.feature.apply.ui.label
import io.github.barqallayl.burkan.feature.apply.ui.text
import io.github.barqallayl.burkan.feature.log.ui.runningLabel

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
            val review = PendingIntent.getActivity(
                application,
                0,
                Intent(application, MainActivity::class.java).setAction(MainActivity.ACTION_REVIEW_APPS),
                PendingIntent.FLAG_IMMUTABLE,
            )
            builder.setContentText(text)
                .setStyle(NotificationCompat.BigTextStyle().bigText(text))
                .addAction(0, application.getString(R.string.home_behind_action), review)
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
            .addAction(0, application.getString(R.string.apply_cancel_action), cancelRun())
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
            .setAutoCancel(true)
        // The message says what went wrong; trying again is this button's, as it is the screen's. Not where trying
        // again is what would crash the phone: that is left to Apply now, in the app.
        if (error !is ApplyError.VulkanTrouble) {
            builder.addAction(0, application.getString(R.string.apply_retry_action), applyAgain())
        }
        // A setting left as the run had it is looked at where it is set.
        (error as? ApplyError.SettingNotRestored)?.setting?.settingsPage?.let { page ->
            val open = PendingIntent.getActivity(application, 0, Intent(page), PendingIntent.FLAG_IMMUTABLE)
            builder.addAction(0, application.getString(R.string.apply_open_setting_action), open)
        }
        manager.notify(FAILURE_ID, builder.build())
    }

    /** Stops the run, or the wait for the lock, from a notification's action. */
    private fun cancelRun(): PendingIntent = PendingIntent.getService(
        application,
        0,
        Intent(application, ApplyService::class.java).setAction(ApplyService.ACTION_CANCEL),
        PendingIntent.FLAG_IMMUTABLE,
    )

    /** Starts the apply that runs by itself again, from a notification's action. */
    private fun applyAgain(): PendingIntent = PendingIntent.getForegroundService(
        application,
        0,
        Intent(application, ApplyService::class.java).setAction(ApplyService.ACTION_AUTOMATIC),
        PendingIntent.FLAG_IMMUTABLE,
    )

    /** Shown while the service waits for the phone to lock, with a way to stop waiting. */
    fun waitingForLock(): Notification {
        val text = application.getString(R.string.apply_waiting_for_lock_text)
        return base()
            .setContentTitle(application.getString(R.string.apply_waiting_for_lock_title))
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setOngoing(true)
            .addAction(0, application.getString(R.string.apply_cancel_action), cancelRun())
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
