package io.github.barqallayl.burkan.feature.apply

import android.app.Service
import android.content.Intent
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.Message
import android.os.Messenger
import android.os.Process
import android.os.RemoteException
import co.touchlab.kermit.Logger
import io.github.barqallayl.burkan.feature.apply.data.ServiceVulkanProbe
import io.github.barqallayl.burkan.feature.apply.data.drawTrialPicture

/**
 * Has the trial picture drawn ([drawTrialPicture]) and answers once it is. It runs in a process of its own, `:probe`,
 * so that a graphics driver that crashes takes down that and nothing else: see [ServiceVulkanProbe]. Each trial needs a
 * new process, as one keeps the renderer it started with.
 *
 * Made without the graph, which it has no need of: see `BurkanAppComponentFactory`.
 */
class VulkanProbeService : Service() {

    override fun onBind(intent: Intent?): IBinder = Messenger(Handler(Looper.getMainLooper(), ::onAsked)).binder

    override fun onDestroy() {
        super.onDestroy()
        Process.killProcess(Process.myPid())
    }

    private fun onAsked(message: Message): Boolean {
        try {
            drawTrialPicture()
        } catch (e: RuntimeException) {
            // Refused in an orderly way, which says nothing about how the phone's own windows fare.
            Logger.w(e) { "The trial picture could not be drawn" }
        }
        try {
            message.replyTo?.send(Message.obtain())
        } catch (_: RemoteException) {
            // Nobody waits for the answer any more.
        }
        return true
    }
}
