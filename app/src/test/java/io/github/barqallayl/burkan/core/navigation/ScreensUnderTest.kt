package io.github.barqallayl.burkan.core.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.LayoutDirection
import androidx.navigation3.runtime.NavEntry
import androidx.navigationevent.DirectNavigationEventInput
import androidx.navigationevent.NavigationEvent
import androidx.navigationevent.NavigationEventDispatcher
import androidx.navigationevent.NavigationEventDispatcherOwner
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner

/**
 * The app's screens as plain colours in its own [ScreenHost], Home in red and every other in blue, for a test to change
 * between and to swipe back, a frame at a time, on a screen 1080 pixels wide.
 */
class ScreensUnderTest(private val rule: ComposeContentTestRule) {

    lateinit var navigator: Navigator
        private set
    lateinit var page: MutableIntState
        private set
    private val back = DirectNavigationEventInput()

    fun show(
        vararg start: Route,
        rtl: Boolean = false,
        theme: @Composable (content: @Composable () -> Unit) -> Unit = { it() },
        motion: @Composable () -> ScreenMotion = { rememberScreenMotion() },
    ) = open(rtl) { theme { Screens(start.toList(), motion) } }

    /** Even pages in red and odd ones in blue. */
    fun showPages(start: Int, theme: @Composable (content: @Composable () -> Unit) -> Unit) = open(rtl = false) {
        theme {
            page = remember { mutableIntStateOf(start) }
            PageHost(shown = page.intValue, canGoBack = page.intValue > 0, onBack = {
                page.intValue = it
            }) { index, _ ->
                Box(
                    Modifier
                        .fillMaxSize()
                        .testTag("page $index")
                        .background(if (index % 2 == 0) Color.Red else Color.Blue),
                )
            }
        }
    }

    private fun open(rtl: Boolean, content: @Composable () -> Unit) {
        val owner = object : NavigationEventDispatcherOwner {
            override val navigationEventDispatcher = NavigationEventDispatcher().also { it.addInput(back) }
        }
        rule.mainClock.autoAdvance = false
        rule.setContent {
            CompositionLocalProvider(
                LocalNavigationEventDispatcherOwner provides owner,
                LocalLayoutDirection provides if (rtl) LayoutDirection.Rtl else LayoutDirection.Ltr,
            ) {
                content()
            }
        }
        frames(10)
    }

    @Composable
    private fun Screens(start: List<Route>, motion: @Composable () -> ScreenMotion) {
        navigator = rememberNavigator(start)
        ScreenHost(
            navigator = navigator,
            motion = motion(),
            entryProvider = { route ->
                NavEntry(route) {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .testTag(route.toString())
                            .background(if (route == HomeRoute) Color.Red else Color.Blue),
                    )
                }
            },
        )
    }

    /** One at a time, letting what each frame starts get going, as the clock alone would not. */
    fun frames(count: Int) = repeat(count) {
        rule.mainClock.advanceTimeByFrame()
        rule.waitForIdle()
    }

    fun change(how: Navigator.() -> Unit) = rule.runOnUiThread { navigator.how() }

    fun startSwipe(edge: Int = NavigationEvent.EDGE_LEFT) {
        rule.runOnUiThread { back.backStarted(event(0, 0, edge)) }
        frames(1)
    }

    fun swipeTo(across: Int, down: Int = 0, edge: Int = NavigationEvent.EDGE_LEFT) {
        rule.runOnUiThread { back.backProgressed(event(across, down, edge)) }
        frames(3)
    }

    /**
     * Brings the finger to rest [across] pixels over. Compose measures its speed by the clock on the wall and carries it
     * on once the finger has gone: events a few real milliseconds apart are a fling.
     */
    fun restAt(across: Int, down: Int = 0) {
        for (short in listOf(6, 4, 2, 0)) {
            swipeTo(across - short, down)
            Thread.sleep(FINGER_PAUSE)
        }
    }

    fun letGo() = rule.runOnUiThread { back.backCompleted() }

    fun giveUp() = rule.runOnUiThread { back.backCancelled() }

    private fun event(across: Int, down: Int, edge: Int) =
        NavigationEvent(swipeEdge = edge, progress = across / WIDTH, touchY = START_Y + down)

    fun placeOf(route: Route): Rect? = placeOf(route.toString())

    fun placeOf(tag: String): Rect? {
        val node = rule.onAllNodesWithTag(tag).fetchSemanticsNodes().firstOrNull() ?: return null
        // Not the node's own bounds, which are cut to the screen's.
        val drawn = node.layoutInfo.coordinates
        val foot = Offset(drawn.size.width.toFloat(), drawn.size.height.toFloat())
        return Rect(drawn.localToRoot(Offset.Zero), drawn.localToRoot(foot))
    }

    fun colorAt(x: Int, y: Int): Color = Color(rule.onRoot().captureToImage().asAndroidBitmap().getPixel(x, y))

    fun over(count: Int = 60, read: () -> Float?): List<Float> = buildList {
        repeat(count) {
            frames(1)
            read()?.let(::add)
        }
    }

    companion object {
        const val WIDTH = 1080f
        private const val START_Y = 900f

        /** Milliseconds. Compose takes a finger for stopped once more than 40 have passed since it last moved. */
        private const val FINGER_PAUSE = 60L
    }
}
