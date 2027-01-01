package io.github.barqallayl.burkan.core.ui

import android.content.Context
import android.view.View
import androidx.test.core.app.ApplicationProvider
import io.github.barqallayl.burkan.R
import io.github.barqallayl.burkan.RoborazziTestApplication
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.seconds

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = RoborazziTestApplication::class, qualifiers = "ar-rEG-ldrtl")
class WesternDigitsTest {

    private val phone: Context = ApplicationProvider.getApplicationContext()
    private val app: Context = phone.createConfigurationContext(phone.westernDigits())

    @Test
    fun `a number in an English sentence is written 0 to 9 on an Arabic phone`() {
        assertEquals("Restart ١٢ apps", phone.resources.getQuantityString(R.plurals.home_restart_behind, 12, 12))

        assertEquals("Restart 12 apps", app.resources.getQuantityString(R.plurals.home_restart_behind, 12, 12))
        assertEquals("1\u00A0min 13\u00A0s", app.resources.durationText(73.seconds))
    }

    @Test
    fun `the phone's language and direction stay`() {
        val configuration = app.resources.configuration

        assertEquals("ar", configuration.locales[0].language)
        assertEquals("EG", configuration.locales[0].country)
        assertEquals(View.LAYOUT_DIRECTION_RTL, configuration.layoutDirection)
    }
}
