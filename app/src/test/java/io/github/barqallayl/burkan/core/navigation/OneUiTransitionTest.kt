package io.github.barqallayl.burkan.core.navigation

import androidx.compose.animation.core.Easing
import androidx.compose.ui.test.junit4.v2.createComposeRule
import io.github.barqallayl.burkan.RoborazziTestApplication
import io.github.barqallayl.burkan.designsystem.AppStyle
import io.github.barqallayl.burkan.designsystem.OneUiEasing
import io.github.barqallayl.burkan.designsystem.preview.BurkanPreviewTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.abs
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * One UI's change of screen against the phone's own, as `docs/device-notes.md` has it in section 18: where a page of
 * its Settings and the page behind it were, on a screen 1080 pixels wide with 3 to a dp.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = RoborazziTestApplication::class, qualifiers = "w360dp-h640dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class OneUiTransitionTest {

    @get:Rule
    val rule = createComposeRule()

    /** Where the phone had the page [above] and the one it covers, [at] milliseconds or pixels in. */
    private class Reading(val at: Int, val above: Float, val behind: Float)

    private val opening = listOf(
        Reading(at = 8, above = 1030.7f, behind = -16.4f),
        Reading(at = 75, above = 444.2f, behind = -211.9f),
        Reading(at = 141, above = 188.8f, behind = -297.1f),
        Reading(at = 208, above = 88.8f, behind = -330.4f),
        Reading(at = 275, above = 38.3f, behind = -347.2f),
        Reading(at = 408, above = 1.7f, behind = -359.4f),
    )

    private val goingBack = listOf(
        Reading(at = 8, above = 31.0f, behind = -349.7f),
        Reading(at = 75, above = 585.8f, behind = -164.7f),
        Reading(at = 142, above = 869.3f, behind = -70.2f),
        Reading(at = 208, above = 987.9f, behind = -30.7f),
        Reading(at = 275, above = 1046.5f, behind = -11.2f),
        Reading(at = 342, above = 1073.2f, behind = -2.3f),
    )

    private val swiped = listOf(
        Reading(at = 54, above = 54f, behind = -347.8f),
        Reading(at = 295, above = 295f, behind = -309.2f),
        Reading(at = 535, above = 535f, behind = -270.8f),
        Reading(at = 595, above = 551f, behind = -267.2f),
        Reading(at = 795, above = 591f, behind = -257.2f),
        Reading(at = 1065, above = 645f, behind = -243.8f),
    )

    @Test
    fun `opening and going back, both screens are where the phone has them`() {
        fun Easing.share(at: Int, of: Int) = transform(at.toFloat() / of)

        for (reading in opening) {
            val share = OneUiOpenEasing.share(reading.at, ONE_UI_OPEN_MILLIS)
            assertNear(reading.above, WIDTH * (1 - share), "above, opening, at ${reading.at} ms")
            assertNear(reading.behind, -COVERED * share, "behind, opening, at ${reading.at} ms")
        }
        for (reading in goingBack) {
            val share = OneUiEasing.share(reading.at, ONE_UI_BACK_MILLIS)
            assertNear(reading.above, WIDTH * share, "above, going back, at ${reading.at} ms")
            assertNear(reading.behind, -COVERED * (1 - share), "behind, going back, at ${reading.at} ms")
        }
    }

    @Test
    fun `under the finger, both screens are where the phone has them`() {
        swipeFromSettings()

        for (reading in swiped) {
            screens.swipeTo(reading.at)
            assertNear(reading.above, checkNotNull(xOf(SettingsRoute)), "above, ${reading.at} px across")
            assertNear(reading.behind, checkNotNull(xOf(HomeRoute)), "behind, ${reading.at} px across")
        }
    }

    @Test
    fun `under the finger, the screen behind stays dim`() {
        swipeFromSettings()

        screens.swipeTo(100)
        assertEquals(0.82f, redAtTheLeft(), absoluteTolerance = 0.02f)
        screens.swipeTo(700)
        assertEquals(0.82f, redAtTheLeft(), absoluteTolerance = 0.02f)
    }

    @Test
    fun `right to left, the screen leaves the other way`() {
        swipeFromSettings(rtl = true)

        screens.swipeTo(295)

        assertNear(-295f, checkNotNull(xOf(SettingsRoute)), "above")
        assertNear(309.2f, checkNotNull(xOf(HomeRoute)), "behind")
    }

    @Test
    fun `let go, the screen goes on from the finger and off the edge`() {
        swipeFromSettings()
        screens.restAt(700)

        screens.letGo()
        val path = screens.over { xOf(SettingsRoute) }

        assertNear(572f, path.first(), "from where the finger left it", within = 40f)
        assertTrue(path.zipWithNext().all { (a, b) -> b >= a }, "only ever onward: $path")
        assertTrue(path.last() > WIDTH * 0.9f, "right to the edge, with no jump at the end: $path")
        assertEquals(0f, xOf(HomeRoute))
        assertEquals(1f, redAtTheLeft(), absoluteTolerance = 0.01f)

        val steps = path.zipWithNext { a, b -> b - a }.filter { it > 0.5f }
        assertTrue(steps.takeLast(4).average() < steps.max() / 4, "slower and slower to the edge: $steps")
    }

    @Test
    fun `given up, both screens go back to where they were`() {
        swipeFromSettings()
        screens.restAt(700)

        screens.giveUp()
        val path = screens.over { xOf(SettingsRoute) }

        assertTrue(path.zipWithNext().all { (a, b) -> b <= a + 1f }, "only ever back: $path")
        assertEquals(0f, path.last())
        assertNull(xOf(HomeRoute), "the screen behind is gone again")
    }

    private val screens = ScreensUnderTest(rule)

    private fun swipeFromSettings(rtl: Boolean = false) {
        screens.show(HomeRoute, rtl = rtl, theme = { content ->
            BurkanPreviewTheme(appStyle = AppStyle.OneUi) { content() }
        })
        screens.change { push(SettingsRoute) }
        screens.frames(60)
        assertNull(xOf(HomeRoute), "only Settings is left")
        screens.startSwipe()
    }

    private fun xOf(route: Route): Float? = screens.placeOf(route)?.left

    /** The screen behind shows at the left edge for as long as anything of it does. */
    private fun redAtTheLeft(): Float = screens.colorAt(2, 900).red

    private fun assertNear(phone: Float, here: Float, what: String, within: Float = 5f) =
        assertTrue(abs(phone - here) <= within, "$what: $phone on the phone, $here here")

    private companion object {
        const val WIDTH = 1080f
        val COVERED = (OneUiCoveredDistance.value * 3).toInt()
    }
}
