package io.github.barqallayl.burkan.core.di

import android.app.Activity
import android.app.Service
import android.content.Intent
import androidx.annotation.Keep
import dev.zacsweers.metrox.android.MetroAppComponentFactory
import io.github.barqallayl.burkan.feature.apply.VulkanProbeService
import io.github.barqallayl.burkan.feature.crash.ui.CrashActivity

/**
 * Metro's component factory, with two components it is not to look up in the graph.
 *
 * The crash screen is created as it is, without the graph being built, because what it reports may be the graph failing
 * to build. So is the service that tries Vulkan, in a process that lives for one picture and needs nothing of the graph.
 */
@Keep
class BurkanAppComponentFactory : MetroAppComponentFactory() {

    override fun instantiateActivityCompat(cl: ClassLoader, className: String, intent: Intent?): Activity {
        if (className == CrashActivity::class.java.name) return CrashActivity()
        return super.instantiateActivityCompat(cl, className, intent)
    }

    override fun instantiateServiceCompat(cl: ClassLoader, className: String, intent: Intent?): Service {
        if (className == VulkanProbeService::class.java.name) return VulkanProbeService()
        return super.instantiateServiceCompat(cl, className, intent)
    }
}
