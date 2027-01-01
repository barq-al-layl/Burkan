package io.github.barqallayl.burkan.core.navigation

import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import io.github.barqallayl.burkan.RoborazziTestApplication
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = RoborazziTestApplication::class)
class RememberNavigatorTest {

    @get:Rule
    val rule = createComposeRule()

    @Test
    fun `it opens on the last screen given, with the ones before it to go back to`() {
        lateinit var navigator: Navigator
        rule.setContent { navigator = rememberNavigator(listOf(WelcomeRoute, SetupRoute)) }

        rule.runOnIdle {
            assertEquals(SetupRoute, navigator.entries.last())
            assertTrue(navigator.canPop)

            navigator.pop()

            assertEquals(listOf<Route>(WelcomeRoute), navigator.entries.toList())
            assertFalse(navigator.canPop)
        }
    }

    @Test
    fun `a stack that was saved is restored, whatever the start is by then`() {
        lateinit var navigator: Navigator
        var start = listOf<Route>(WelcomeRoute)
        val restoration = StateRestorationTester(rule)
        restoration.setContent { navigator = rememberNavigator(start) }
        rule.runOnIdle {
            navigator.push(ConnectionRoute)
            navigator.push(SetupRoute)
        }

        start = listOf(WelcomeRoute, SetupRoute)
        restoration.emulateSavedInstanceStateRestore()

        rule.runOnIdle {
            assertEquals(listOf(WelcomeRoute, ConnectionRoute, SetupRoute), navigator.entries.toList())
        }
    }
}
