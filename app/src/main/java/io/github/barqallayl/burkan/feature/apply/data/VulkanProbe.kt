package io.github.barqallayl.burkan.feature.apply.data

import android.app.ActivityManager
import android.app.Application
import android.app.ApplicationExitInfo
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.Message
import android.os.Messenger
import android.os.RemoteException
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.github.barqallayl.burkan.feature.apply.VulkanProbeService
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/**
 * Tries Vulkan on Burkan itself before any part of the phone is moved to it. Once the launcher or System UI crashes it
 * is late: Android then draws a dialog about it from its own core, which starts on Vulkan as well and takes all of
 * Android down with it (device notes, section 12).
 */
interface VulkanProbe {
    /**
     * True when drawing with the renderer new processes get crashed. False when it worked, and also when there was no
     * telling: [CrashWatch] is there for what this does not find. Asked only while new processes get Vulkan.
     */
    suspend fun crashes(): Boolean
}

/**
 * One trial that worked holds for as long as the app's process lives, which is never past a restart of the phone. So
 * the run at the lock, which has to be quick, does not wait for a second one.
 */
@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
class ServiceVulkanProbe(private val application: Application) : VulkanProbe {

    @Volatile
    private var worked = false

    override suspend fun crashes(): Boolean {
        if (worked) return false
        val began = System.currentTimeMillis()
        val drew = CompletableDeferred<Boolean>()
        val connection = object : ServiceConnection {
            override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
                val answer = Messenger(Handler(Looper.getMainLooper()) { drew.complete(true) })
                try {
                    Messenger(service).send(Message.obtain().apply { replyTo = answer })
                } catch (_: RemoteException) {
                    drew.complete(false)
                }
            }

            override fun onServiceDisconnected(name: ComponentName?) {
                drew.complete(false)
            }
        }
        val bound = application.bindService(
            Intent(application, VulkanProbeService::class.java),
            connection,
            Context.BIND_AUTO_CREATE,
        )
        try {
            if (!bound) return false
            when (withTimeoutOrNull(PATIENCE) { drew.await() }) {
                true -> return false.also { worked = true }
                null -> return false
                false -> Unit
            }
        } finally {
            // Also what a refused bind asks for. It ends the process, so the next trial gets a new one.
            application.unbindService(connection)
        }
        // Gone without an answer. That it crashed, and was not ended by Android to free memory, is asked for.
        repeat(ASKS) {
            if (crashedSince(began)) return true
            delay(PAUSE)
        }
        return false
    }

    private fun crashedSince(time: Long): Boolean =
        application.getSystemService(ActivityManager::class.java)
            .getHistoricalProcessExitReasons(application.packageName, 0, EXITS)
            .any { it.timestamp >= time && it.processName.endsWith(PROCESS) && it.isNativeCrash }

    private val ApplicationExitInfo.isNativeCrash: Boolean
        get() = isNativeCrash(reason, status)

    private companion object {
        /** As in the manifest. */
        const val PROCESS = ":probe"
        val PATIENCE = 5.seconds
        const val EXITS = 10
        const val ASKS = 20
        val PAUSE = 100.milliseconds
    }
}
