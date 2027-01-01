package io.github.barqallayl.burkan.designsystem.component

import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.ui.test.junit4.v2.createComposeRule
import io.github.barqallayl.burkan.RoborazziTestApplication
import io.github.barqallayl.burkan.designsystem.AppStyle
import io.github.barqallayl.burkan.designsystem.preview.BurkanPreviewTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/**
 * Which corners of a segment are its group's own, read as four letters from the top start clockwise: `O` for the group's
 * and `i` for one where two segments meet.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = RoborazziTestApplication::class)
class SegmentedShapeTest {

    @get:Rule
    val rule = createComposeRule()

    private fun corners(style: AppStyle): List<String> {
        val places = listOf(0 to 1, 0 to 3, 1 to 3, 2 to 3)
        val shapes = mutableMapOf<Pair<Int, Int>, CornerBasedShape>()
        rule.setContent {
            BurkanPreviewTheme(appStyle = style) {
                places.forEach { (index, count) ->
                    shapes[index to count] = segmentedShape(index, count) as CornerBasedShape
                }
            }
        }
        rule.waitForIdle()
        val own = shapes.getValue(0 to 1).topStart
        return places.map(shapes::getValue).map { shape ->
            listOf(shape.topStart, shape.topEnd, shape.bottomEnd, shape.bottomStart)
                .joinToString("") { if (it == own) "O" else "i" }
        }
    }

    @Test
    fun `in Material only the group's ends are round`() =
        assertEquals(listOf("OOOO", "OOii", "iiii", "iiOO"), corners(AppStyle.Material))

    @Test
    fun `in One UI only the group's ends are round`() =
        assertEquals(listOf("OOOO", "OOii", "iiii", "iiOO"), corners(AppStyle.OneUi))

    @Test
    fun `a segment counted outside its group is refused`() {
        listOf(3 to 3, 0 to 0, -1 to 3).forEach { (index, count) ->
            assertFailsWith<IllegalArgumentException> { requireInGroup(index, count) }
        }
    }
}
