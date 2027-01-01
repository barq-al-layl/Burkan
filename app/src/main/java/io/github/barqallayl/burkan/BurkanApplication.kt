package io.github.barqallayl.burkan

import android.app.Application
import android.content.Context
import dev.zacsweers.metro.createGraphFactory
import dev.zacsweers.metrox.android.MetroAppComponentProviders
import dev.zacsweers.metrox.android.MetroApplication
import io.github.barqallayl.burkan.core.di.AppGraph
import io.github.barqallayl.burkan.core.ui.westernDigits
import io.github.barqallayl.burkan.feature.crash.CrashHandler

class BurkanApplication : Application(), MetroApplication {

    private val appGraph: AppGraph by lazy { createGraphFactory<AppGraph.Factory>().create(this) }

    override val appComponentProviders: MetroAppComponentProviders
        get() = appGraph

    /** What is said outside the screens, in notifications above all, is written from this context. */
    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(base.createConfigurationContext(base.westernDigits()))
    }

    override fun onCreate() {
        super.onCreate()
        CrashHandler.install(this)
    }
}
