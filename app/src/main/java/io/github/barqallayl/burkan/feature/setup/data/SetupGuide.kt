package io.github.barqallayl.burkan.feature.setup.data

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import androidx.core.app.NotificationCompat
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import io.github.barqallayl.burkan.R
import io.github.barqallayl.burkan.core.ui.hasSoftwareInformation
import io.github.barqallayl.burkan.feature.setup.model.SetupStep

/**
 * The instructions of a step done in Settings, carried there in a notification: the screen that showed them is out
 * of sight while the user looks for the row to tap.
 */
interface SetupGuide {
    /** Puts [step]'s instructions in a notification. */
    fun show(step: SetupStep)

    /** Takes the notification away, as the app is back in front with the instructions on screen. */
    fun clear()
}

@Inject
@ContributesBinding(AppScope::class)
class NotificationSetupGuide(private val application: Application) : SetupGuide {

    private val manager = application.getSystemService(NotificationManager::class.java)

    override fun show(step: SetupStep) {
        // Folded, a notification has room for a few words: what to do there. Where that is can wait for the rest.
        val (title, folded, text) = when (step) {
            SetupStep.DeveloperOptions -> Triple(
                R.string.setup_developer_options_title,
                R.string.setup_developer_options_folded,
                if (hasSoftwareInformation) {
                    R.string.setup_developer_options_text
                } else {
                    R.string.setup_build_number_direct
                },
            )

            SetupStep.WirelessDebugging -> Triple(
                R.string.setup_wireless_debugging_title,
                R.string.setup_wireless_debugging_folded,
                R.string.setup_wireless_debugging_text,
            )

            else -> return
        }
        // Quiet: it is there when the shade is pulled down, and does not interrupt Settings.
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                application.getString(R.string.setup_guide_channel_name),
                NotificationManager.IMPORTANCE_LOW,
            ).apply { description = application.getString(R.string.setup_guide_channel_description) },
        )
        val notification = NotificationCompat.Builder(application, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(application.getString(title))
            .setContentText(application.getString(folded))
            .setStyle(NotificationCompat.BigTextStyle().bigText(application.getString(text)))
            .setContentIntent(openApp())
            .setAutoCancel(true)
            .build()
        manager.notify(NOTIFICATION_ID, notification)
    }

    override fun clear() {
        manager.cancel(NOTIFICATION_ID)
    }

    private fun openApp(): PendingIntent? {
        val launch = application.packageManager.getLaunchIntentForPackage(application.packageName) ?: return null
        return PendingIntent.getActivity(application, 0, launch, PendingIntent.FLAG_IMMUTABLE)
    }

    private companion object {
        const val CHANNEL_ID = "setup"

        /** Apart from pairing's 1 and 2 and the runs' own. */
        const val NOTIFICATION_ID = 30
    }
}
