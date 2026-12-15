package io.github.barqallayl.burkan.designsystem

import android.content.Context
import android.content.Intent
import android.os.Looper
import android.os.PowerManager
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

/** The glass blurs as the phone would have it: not in battery saver, nor with transparency reduced. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = RoborazziTestApplication::class)
class GlassPreferenceTest {

    @get:Rule
    val rule = createComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val power = shadowOf(context.getSystemService(PowerManager::class.java))

    private fun batterySaver(on: Boolean) {
        power.setIsPowerSaveMode(on)
        context.sendBroadcast(Intent(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED))
        shadowOf(Looper.getMainLooper()).idle()
        rule.waitForIdle()
    }

    @Test
    fun `glass gives up its blur in battery saver, and takes it back after`() {
        var blurs: Boolean? = null
        rule.setContent { blurs = rememberGlassBlurs() }
        assertEquals(true, blurs)

        batterySaver(on = true)
        assertEquals(false, blurs)

        batterySaver(on = false)
        assertEquals(true, blurs)
    }

    @Test
    fun `One UI's Reduce transparency and blur takes the blur away while it is on`() {
        var blurs: Boolean? = null
        rule.setContent { blurs = rememberGlassBlurs() }
        assertEquals(true, blurs)

        reduceTransparency(1)
        assertEquals(false, blurs)

        reduceTransparency(0)
        assertEquals(true, blurs)
    }

    private fun reduceTransparency(value: Int) {
        Settings.Global.putInt(context.contentResolver, "accessibility_reduce_transparency", value)
        shadowOf(Looper.getMainLooper()).idle()
        rule.waitForIdle()
    }

    @Test
    fun `an app opened in battery saver starts without the blur`() {
        power.setIsPowerSaveMode(true)
        var blurs: Boolean? = null
        rule.setContent { blurs = rememberGlassBlurs() }
        assertEquals(false, blurs)
    }
}
