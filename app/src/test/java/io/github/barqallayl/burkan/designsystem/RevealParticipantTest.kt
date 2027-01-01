package io.github.barqallayl.burkan.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import io.github.barqallayl.burkan.RoborazziTestApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

/**
 * Whether a sheet changes with the screen behind it. The sheet is 600 by 200 with its corner at 300, 300 on a screen of
 * 1080 by 1920, one pixel to a dp; its old look is yellow and its new one green.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = RoborazziTestApplication::class, qualifiers = "w1080dp-h1920dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class RevealParticipantTest {

    @get:Rule
    val rule = createComposeRule()

    private val screen = Rect(0f, 0f, 1080f, 1920f)
    private val scene = RevealScene()
    private var look by mutableStateOf(Color.Yellow)
    private lateinit var scope: CoroutineScope

    private fun showSheet() {
        rule.setContent {
            scope = rememberCoroutineScope()
            CompositionLocalProvider(LocalRevealScene provides scene) {
                Box(Modifier.fillMaxSize()) {
                    RevealParticipant(Modifier.offset(300.dp, 300.dp).size(600.dp, 200.dp).testTag("sheet")) {
                        Box(Modifier.fillMaxSize().background(look))
                    }
                }
            }
        }
        // Drawn once, or there is no look to take a picture of.
        colorsAt(0 to 0)
    }

    /** Changes the look to [new], [progress] of the way through a reveal, as [ThemeReveal] does it. */
    private fun change(new: Color, reveal: Reveal, progress: Float) {
        scope.launch {
            val sheet = scene.participants.single()
            sheet.old[reveal] = assertNotNull(sheet.picture(true), "there is no picture of the old look")
            reveal.progress.snapTo(progress)
            scene.reveals += reveal
            look = new
        }
        rule.waitUntil { look == new }
        rule.waitForIdle()
    }

    private fun colorsAt(vararg places: Pair<Int, Int>): List<Color> {
        val picture = rule.onNodeWithTag("sheet").captureToImage().asAndroidBitmap()
        return places.map { (x, y) -> Color(picture.getPixel(x, y)) }
    }

    @Test
    fun `it changes in the circle of the screen behind it`() {
        showSheet()
        // From 400, 400 on the screen, which is 100, 100 on the sheet, and 320 across so far.
        val centre = Offset(400f, 400f)
        change(Color.Green, Reveal(RevealShape.Circle, screen, centre), 320f / revealRadius(centre, screen))

        assertEquals(
            listOf(Color.Green, Color.Green, Color.Yellow, Color.Yellow),
            colorsAt(100 to 100, 380 to 100, 460 to 100, 590 to 100),
        )
    }

    @Test
    fun `it changes along the line that runs down the screen`() {
        showSheet()
        // The line is at 400 on the screen, half way down the sheet.
        change(Color.Green, Reveal(RevealShape.Wipe, screen, Offset.Unspecified), 400f / screen.height)

        assertEquals(listOf(Color.Green, Color.Yellow), colorsAt(300 to 60, 300 to 140))
    }

    @Test
    fun `a second change goes over the first, which is still seen under it`() {
        showSheet()
        change(Color.Green, Reveal(RevealShape.Wipe, screen, Offset.Unspecified), 440f / screen.height)
        change(Color.Red, Reveal(RevealShape.Wipe, screen, Offset.Unspecified), 360f / screen.height)

        assertEquals(listOf(Color.Red, Color.Green, Color.Yellow), colorsAt(300 to 30, 300 to 100, 300 to 170))
    }

    @Test
    fun `with nothing changing it is drawn as it is`() {
        showSheet()

        assertEquals(listOf(Color.Yellow), colorsAt(100 to 100))
    }
}
