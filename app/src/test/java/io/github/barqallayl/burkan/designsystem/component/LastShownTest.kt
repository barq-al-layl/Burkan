package io.github.barqallayl.burkan.designsystem.component

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.v2.createComposeRule
import io.github.barqallayl.burkan.RoborazziTestApplication
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = RoborazziTestApplication::class)
class LastShownTest {

    @get:Rule
    val rule = createComposeRule()

    @Test
    fun `a value that goes is still shown until another comes`() {
        var value by mutableStateOf<String?>(null)
        val shown = mutableListOf<String?>()
        rule.setContent { value.orLastShown().let { if (shown.isEmpty() || shown.last() != it) shown += it } }

        listOf("No Wi-Fi", null, "Another network", null).forEach {
            value = it
            rule.waitForIdle()
        }

        assertEquals(listOf(null, "No Wi-Fi", "Another network"), shown)
    }
}
