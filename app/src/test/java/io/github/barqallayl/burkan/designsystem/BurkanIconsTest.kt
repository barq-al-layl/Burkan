package io.github.barqallayl.burkan.designsystem

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.composables.icons.materialsymbols.MaterialSymbols
import com.composables.icons.materialsymbols.outlined.Arrow_back
import com.composables.icons.materialsymbols.outlined.Arrow_outward
import com.composables.icons.materialsymbols.outlined.Chevron_left
import com.composables.icons.materialsymbols.outlined.Chevron_right
import com.composables.icons.materialsymbols.outlined.Undo
import io.github.barqallayl.burkan.RoborazziTestApplication
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.abs
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The icons that point: the set's own drawings, turned round where the app is read from right to left. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = RoborazziTestApplication::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class BurkanIconsTest {

    @get:Rule
    val rule = createComposeRule()

    private val originals = mapOf(
        BurkanIcons.Back to MaterialSymbols.Outlined.Arrow_back,
        BurkanIcons.Previous to MaterialSymbols.Outlined.Chevron_left,
        BurkanIcons.Next to MaterialSymbols.Outlined.Chevron_right,
        BurkanIcons.OpensOutside to MaterialSymbols.Outlined.Arrow_outward,
        BurkanIcons.Undo to MaterialSymbols.Outlined.Undo,
    )

    @Test
    fun `each is the set's icon whole, but for turning round`() {
        originals.forEach { (icon, original) ->
            assertTrue(icon.autoMirror, icon.name)
            assertEquals(original.root, icon.root, icon.name)
            assertEquals(original.name, icon.name)
            assertEquals(original.defaultWidth to original.defaultHeight, icon.defaultWidth to icon.defaultHeight)
            assertEquals(original.viewportWidth to original.viewportHeight, icon.viewportWidth to icon.viewportHeight)
            assertEquals(original.tintColor to original.tintBlendMode, icon.tintColor to icon.tintBlendMode)
        }
    }

    @Test
    fun `right to left, Back points to the right`() {
        rule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Box {
                    Drawn("turned", BurkanIcons.Back)
                }
            }
        }
        val rtl = ink("turned")

        assertTrue(rtl.first < rtl.second, "the arrow's head is on the left: $rtl")
    }

    @Composable
    private fun Drawn(tag: String, icon: ImageVector) {
        Image(icon, contentDescription = null, Modifier.size(96.dp).background(Color.White).testTag(tag))
    }

    /** How much is drawn in the left and in the right third: an arrow has its head where there is more. */
    private fun ink(tag: String): Pair<Int, Int> {
        val picture = rule.onNodeWithTag(tag).captureToImage().asAndroidBitmap()
        fun inkIn(columns: IntRange) = columns.sumOf { x ->
            (0 until picture.height).count { y -> abs(1f - Color(picture.getPixel(x, y)).green) > 0.5f }
        }
        val third = picture.width / 3
        return inkIn(0 until third) to inkIn(picture.width - third until picture.width)
    }
}
