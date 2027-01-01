package io.github.barqallayl.burkan.core.navigation

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.v2.createComposeRule
import io.github.barqallayl.burkan.designsystem.AppStyle
import io.github.barqallayl.burkan.designsystem.preview.BurkanPreviewTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w360dp-h640dp-xxhdpi")
class PageHostTest(private val style: AppStyle) {

    @get:Rule
    val rule = createComposeRule()

    private val screens = ScreensUnderTest(rule)

    private fun show(page: Int) =
        screens.showPages(page) { content -> BurkanPreviewTheme(appStyle = style) { content() } }

    @Test
    fun `the page in hand stays above the one being brought back`() {
        show(page = 3)

        screens.startSwipe()
        screens.restAt(480)

        assertNotNull(screens.placeOf("page 2"))
        assertEquals(Color.Blue, screens.colorAt(700, 900))
    }

    @Test
    fun `and so does one that was itself gone back to`() {
        show(page = 3)
        screens.startSwipe()
        screens.restAt(480)
        screens.letGo()
        screens.frames(60)

        screens.startSwipe()
        screens.restAt(480)

        assertNotNull(screens.placeOf("page 1"))
        assertEquals(Color.Red, screens.colorAt(700, 900))
    }

    @Test
    fun `let go, the page before takes its place`() {
        show(page = 3)

        screens.startSwipe()
        screens.restAt(480)
        screens.letGo()
        screens.frames(60)

        assertEquals(2, screens.page.intValue)
        assertNull(screens.placeOf("page 3"))
        assertEquals(0f, screens.placeOf("page 2")?.left)
        assertEquals(Color.Red, screens.colorAt(700, 900))
    }

    @Test
    fun `given up, the page in hand is back and whole`() {
        show(page = 3)

        screens.startSwipe()
        screens.restAt(480)
        screens.giveUp()
        screens.frames(60)

        assertEquals(3, screens.page.intValue)
        assertNull(screens.placeOf("page 2"))
        val page = assertNotNull(screens.placeOf("page 3"))
        assertEquals(0f, page.left)
        assertEquals(ScreensUnderTest.WIDTH, page.width)
        assertEquals(Color.Blue, screens.colorAt(2, 2))
    }

    @Test
    fun `the back button goes back a page too`() {
        show(page = 3)

        screens.letGo()
        screens.frames(2)
        assertEquals(2, screens.page.intValue)
        screens.frames(60)

        assertNull(screens.placeOf("page 3"))
        assertEquals(Color.Red, screens.colorAt(700, 900))
    }

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun styles() = AppStyle.entries
    }
}
