package io.github.barqallayl.burkan.designsystem.component

import android.content.Context
import android.os.Looper
import android.provider.Settings
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.test.core.app.ApplicationProvider
import io.github.barqallayl.burkan.RoborazziTestApplication
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = RoborazziTestApplication::class)
class AnimationsRemovedTest {

    @get:Rule
    val rule = createComposeRule()

    private fun animatorScale(scale: Float) {
        val context: Context = ApplicationProvider.getApplicationContext()
        Settings.Global.putFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, scale)
        shadowOf(Looper.getMainLooper()).idle()
        rule.waitForIdle()
    }

    @Test
    fun `turned on and off with the app open, it is noticed`() {
        var removed: Boolean? = null
        rule.setContent { removed = animationsRemoved() }
        assertEquals(false, removed)

        animatorScale(0f)
        assertEquals(true, removed)

        animatorScale(1f)
        assertEquals(false, removed)
    }

    @Test
    fun `slower or quicker animations are not removed ones`() {
        animatorScale(0.5f)
        var removed: Boolean? = null
        rule.setContent { removed = animationsRemoved() }
        assertEquals(false, removed)
    }
}
