package io.github.barqallayl.burkan.core.navigation

import androidx.compose.material3.HorizontalSharedAxisNavigationTransitions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.navigationevent.NavigationEvent
import io.github.barqallayl.burkan.RoborazziTestApplication
import io.github.barqallayl.burkan.designsystem.ThemeMode
import io.github.barqallayl.burkan.designsystem.preview.BurkanPreviewTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.abs
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Material's change of screen and its back swipe, against the places Material 3 1.6's own
 * `HorizontalSharedAxisNavigationTransitions` gives on a screen 1080 by 1920 pixels, with 3 to a dp.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = RoborazziTestApplication::class, qualifiers = "w360dp-h640dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MaterialTransitionTest {

    @get:Rule
    val rule = createComposeRule()

    private val screens = ScreensUnderTest(rule)

    @Composable
    private fun materialsOwn(): ScreenMotion {
        val density = LocalDensity.current
        val scrim = HorizontalSharedAxisNavigationTransitions.scrimColor
        return ScreenMotion(
            transition = { forward ->
                with(HorizontalSharedAxisNavigationTransitions) {
                    if (forward) forwardTransform() else backwardTransform()
                }
            },
            swipe = { backEvent ->
                HorizontalSharedAxisNavigationTransitions.predictiveBackTransform(backEvent, density, scrim)
            },
            roundsCorners = true,
        )
    }

    /** Left edges and widths. */
    private class Held(
        val across: Int,
        val leaving: Float,
        val leavingWide: Float,
        val behind: Float,
        val behindWide: Float,
    )

    private val held = listOf(
        Held(across = 108, leaving = 54.2f, leavingWide = 1019.8f, behind = -158.9f, behindWide = 965.8f),
        Held(across = 270, leaving = 99.7f, leavingWide = 969.2f, behind = -133.6f, behindWide = 915.2f),
        Held(across = 540, leaving = 130.5f, leavingWide = 935.0f, behind = -116.5f, behindWide = 881.0f),
        Held(across = 1080, leaving = 145.8f, leavingWide = 918.0f, behind = -108.0f, behindWide = 864.0f),
    )

    @Test
    fun `on every frame it is what Material's own is`() {
        var own by mutableStateOf(true)
        screens.show(HomeRoute) { if (own) materialsOwn() else rememberScreenMotion() }

        val material = wayThereAndBack()
        own = false
        screens.frames(2)
        val here = wayThereAndBack()

        var goneInOne = 0
        material.zip(here).forEachIndexed { frame, (theirs, ours) ->
            theirs.zip(ours).forEach { (a, b) ->
                if (a != null && b != null) {
                    assertTrue(abs(a - b) <= 6f, "frame $frame: Material's $theirs, here $ours")
                } else if (a != b) {
                    goneInOne++
                }
            }
        }
        // A screen that has faded is taken away on one frame or the next. It counts three times: its left, top and width.
        assertTrue(goneInOne <= 3 * 8, "gone at the same time, give or take two frames each time: $goneInOne")
    }

    private fun wayThereAndBack(): List<List<Float?>> = buildList {
        fun watch(count: Int) = repeat(count) {
            screens.frames(1)
            val settings = screens.placeOf(SettingsRoute)
            val home = screens.placeOf(HomeRoute)
            add(listOf(settings?.left, settings?.top, settings?.width, home?.left, home?.top, home?.width))
        }
        screens.change { push(SettingsRoute) }
        watch(45)
        screens.change { pop() }
        watch(45)
        screens.change { push(SettingsRoute) }
        screens.frames(45)
        screens.startSwipe()
        for (across in listOf(100, 250, 400)) {
            screens.swipeTo(across, down = across / 2)
            watch(1)
        }
        screens.restAt(500, down = 200)
        screens.giveUp()
        watch(45)
        screens.startSwipe()
        screens.restAt(500, down = 200)
        screens.letGo()
        watch(45)
    }

    @Test
    fun `opening, both screens slide a fifth of the width, the new one from the end`() {
        screens.show(HomeRoute)

        screens.change { push(SettingsRoute) }
        val opened = screens.over { screens.placeOf(SettingsRoute)?.left }

        assertNear(216f, opened.first(), "where it begins", within = 12f)
        assertTrue(opened.zipWithNext().all { (a, b) -> b <= a }, "without a bounce: $opened")
        assertEquals(0f, opened.last())
        assertNull(screens.placeOf(HomeRoute))
    }

    @Test
    fun `going back, they slide the other way`() {
        screens.show(HomeRoute, SettingsRoute)

        screens.change { pop() }
        val left = screens.over { screens.placeOf(SettingsRoute)?.left }

        assertTrue(left.zipWithNext().all { (a, b) -> b >= a }, "towards the end: $left")
        assertNear(216f, left.last(), "where it is as it goes", within = 12f)
        assertEquals(0f, assertNotNull(screens.placeOf(HomeRoute)).left)
    }

    @Test
    fun `under the finger, both screens are where Material has them`() {
        screens.show(HomeRoute, SettingsRoute)
        screens.startSwipe()

        for (place in held) {
            screens.swipeTo(place.across)
            val leaving = assertNotNull(screens.placeOf(SettingsRoute))
            val behind = assertNotNull(screens.placeOf(HomeRoute))
            assertNear(place.leaving, leaving.left, "the one being left, ${place.across} px across")
            assertNear(place.leavingWide, leaving.width, "its width, ${place.across} px across")
            assertNear(place.behind, behind.left, "the one behind, ${place.across} px across")
            assertNear(place.behindWide, behind.width, "its width, ${place.across} px across")
        }
    }

    @Test
    fun `both go down with the finger, and no nearer to the edge than Material lets them`() {
        screens.show(HomeRoute, SettingsRoute)
        screens.startSwipe()

        screens.swipeTo(540)
        assertNear(960f, assertNotNull(screens.placeOf(SettingsRoute)).center.y, "level at first")
        // Half way to half the height is three quarters of the 104.9 px there are.
        screens.swipeTo(540, down = 480)
        assertNear(960f + 78.7f, assertNotNull(screens.placeOf(SettingsRoute)).center.y, "down with the finger")
        assertNear(960f + 78.7f, assertNotNull(screens.placeOf(HomeRoute)).center.y, "and the one behind with it")
        screens.swipeTo(540, down = 1_000)
        assertNear(1920f - 24f, assertNotNull(screens.placeOf(SettingsRoute)).bottom, "to 8 dp of the foot")
    }

    @Test
    fun `from the edge it came over, the screen stays in the middle`() {
        screens.show(HomeRoute, SettingsRoute)
        screens.startSwipe(NavigationEvent.EDGE_RIGHT)

        screens.swipeTo(540, edge = NavigationEvent.EDGE_RIGHT)

        assertNear(540f, assertNotNull(screens.placeOf(SettingsRoute)).center.x, "in the middle")
    }

    @Test
    fun `right to left, everything is the other way round`() {
        screens.show(HomeRoute, SettingsRoute, rtl = true)
        screens.startSwipe(NavigationEvent.EDGE_RIGHT)

        screens.swipeTo(540, edge = NavigationEvent.EDGE_RIGHT)

        assertNear(1080f - 130.5f, assertNotNull(screens.placeOf(SettingsRoute)).right, "the one being left")
        assertNear(1080f + 116.5f, assertNotNull(screens.placeOf(HomeRoute)).right, "the one behind")
    }

    @Test
    fun `what is behind the screen being left is dimmed, up to its round corner`() {
        screens.show(HomeRoute, SettingsRoute)
        screens.startSwipe()

        screens.swipeTo(540)

        assertEquals(0.8f, screens.colorAt(20, 960).red, absoluteTolerance = 0.02f)
        // Just inside the small screen's corner, which is cut round: not its blue, but the ground dimmed too.
        assertEquals(0.8f, screens.colorAt(134, 134).red, absoluteTolerance = 0.02f)
        assertEquals(Color.Blue, screens.colorAt(540, 134))
    }

    @Test
    fun `in a dark theme it is dimmed much more, or it would not be seen`() {
        screens.show(HomeRoute, SettingsRoute, theme = { content -> BurkanPreviewTheme(ThemeMode.Dark) { content() } })
        screens.startSwipe()

        screens.swipeTo(540)

        assertEquals(0.2f, screens.colorAt(20, 960).red, absoluteTolerance = 0.02f)
    }

    @Test
    fun `let go, the one behind comes into place and the other goes on and is gone`() {
        screens.show(HomeRoute, SettingsRoute)
        screens.startSwipe()
        screens.restAt(400)

        screens.letGo()
        val widths = screens.over { screens.placeOf(HomeRoute)?.width }

        assertTrue(widths.zipWithNext().all { (a, b) -> b >= a - 0.5f }, "only ever larger: $widths")
        assertEquals(1080f, widths.last())
        assertNull(screens.placeOf(SettingsRoute))
        assertEquals(1f, screens.colorAt(20, 960).red, absoluteTolerance = 0.01f)
    }

    @Test
    fun `let go, the one behind eases to its place and does not stop dead`() {
        screens.show(HomeRoute, SettingsRoute)
        screens.startSwipe()
        screens.restAt(480)

        screens.letGo()
        val steps = screens.over {
            screens.placeOf(HomeRoute)?.width
        }.zipWithNext { a, b -> b - a }.filter { it > 0.5f }

        assertTrue(steps.takeLast(4).average() < steps.max() / 4, "slower and slower to its place: $steps")
        assertTrue(steps.indexOf(steps.max()) < steps.size / 2, "with the most of it early: $steps")
    }

    @Test
    fun `let go in a dark theme, the screen does not go dark between the two`() {
        screens.show(HomeRoute, SettingsRoute, theme = { content -> BurkanPreviewTheme(ThemeMode.Dark) { content() } })
        screens.startSwipe()
        screens.restAt(480)

        screens.letGo()
        // In the middle, where the blue screen gives way to the red one: how much there is of the two together.
        val light = screens.over(30) { screens.colorAt(540, 960).let { it.red + it.blue } }

        assertTrue(light.min() > 0.55f, "never nearly black: $light")
        assertEquals(1f, light.last(), absoluteTolerance = 0.01f)
    }

    @Test
    fun `given up, both go back to where they were`() {
        screens.show(HomeRoute, SettingsRoute)
        screens.startSwipe()
        screens.restAt(400, down = 200)

        screens.giveUp()
        val widths = screens.over { screens.placeOf(SettingsRoute)?.width }

        assertTrue(widths.zipWithNext().all { (a, b) -> b >= a - 0.5f }, "only ever larger: $widths")
        assertEquals(Rect(0f, 0f, 1080f, 1920f), screens.placeOf(SettingsRoute))
        assertNull(screens.placeOf(HomeRoute))
    }

    @Test
    fun `a screen that came by a swipe is still as the next one begins`() {
        screens.show(HomeRoute, SettingsRoute, ExclusionsRoute)
        screens.startSwipe()
        screens.restAt(400)
        screens.letGo()
        screens.frames(60)

        screens.startSwipe()
        val first = listOf(assertNotNull(screens.placeOf(SettingsRoute)).width) +
            screens.over(count = 3) { screens.placeOf(SettingsRoute)?.width }

        assertTrue(first.all { it > 1079f }, "no jump before the finger has moved: $first")
    }

    private fun assertNear(material: Float, here: Float, what: String, within: Float = 2f) =
        assertTrue(abs(material - here) <= within, "$what: $material in Material, $here here")
}
