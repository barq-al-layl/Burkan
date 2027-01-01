package io.github.barqallayl.burkan.designsystem

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import io.github.barqallayl.burkan.RoborazziTestApplication
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = RoborazziTestApplication::class)
class GlobalSettingTest {

    @get:Rule
    val rule = createComposeRule()

    private val app = object : LifecycleOwner {
        override val lifecycle = LifecycleRegistry.createUnsafe(this)
    }

    @Test
    fun `a change the phone kept quiet about is seen when the app comes back`() {
        app.lifecycle.currentState = Lifecycle.State.RESUMED
        // Not written to the phone's settings, which would tell of it.
        var phone = "before"
        var seen: String? = null
        rule.setContent {
            CompositionLocalProvider(LocalLifecycleOwner provides app) {
                seen = rememberGlobalSetting("a_setting") { phone }
            }
        }
        assertEquals("before", seen)

        rule.runOnUiThread { app.lifecycle.currentState = Lifecycle.State.STARTED }
        phone = "after"
        rule.waitForIdle()
        assertEquals("before", seen)

        rule.runOnUiThread { app.lifecycle.currentState = Lifecycle.State.RESUMED }
        rule.waitForIdle()
        assertEquals("after", seen)
    }
}
