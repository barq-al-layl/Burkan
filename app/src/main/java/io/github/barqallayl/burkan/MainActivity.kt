package io.github.barqallayl.burkan

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding
import dev.zacsweers.metrox.android.ActivityKey
import dev.zacsweers.metrox.viewmodel.MetroViewModelFactory
import io.github.barqallayl.burkan.core.navigation.LocalReviewApps
import io.github.barqallayl.burkan.core.store.StoreWarmUp
import io.github.barqallayl.burkan.core.ui.westernDigits

@Inject
@ActivityKey
@ContributesIntoMap(AppScope::class, binding = binding<Activity>())
class MainActivity(
    private val viewModelFactory: MetroViewModelFactory,
    private val stores: StoreWarmUp,
) : ComponentActivity() {
    private val reviewApps = mutableStateOf(false)

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(newBase)
        applyOverrideConfiguration(newBase.westernDigits())
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.action == ACTION_REVIEW_APPS) reviewApps.value = true
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putBoolean(ACTION_REVIEW_APPS, reviewApps.value)
        super.onSaveInstanceState(outState)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        reviewApps.value = savedInstanceState?.getBoolean(ACTION_REVIEW_APPS)
            ?: (intent.action == ACTION_REVIEW_APPS)
        enableEdgeToEdge()
        stores.start()
        setContent {
            CompositionLocalProvider(LocalReviewApps provides reviewApps) {
                App(viewModelFactory, onThemeChange = ::styleSystemBars)
            }
        }
    }

    companion object {
        const val ACTION_REVIEW_APPS = "io.github.barqallayl.burkan.action.REVIEW_APPS"
    }

    /**
     * Colours the status and navigation bar icons for the app's theme, which need not be the system's: left alone,
     * a dark app on a light phone keeps dark icons on a dark bar.
     */
    private fun styleSystemBars(isDark: Boolean) {
        val style = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { isDark }
        enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
        window.isNavigationBarContrastEnforced = false
    }
}
