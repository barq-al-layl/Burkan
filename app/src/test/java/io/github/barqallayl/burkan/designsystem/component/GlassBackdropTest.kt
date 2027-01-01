package io.github.barqallayl.burkan.designsystem.component

import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import io.github.barqallayl.burkan.RoborazziTestApplication
import io.github.barqallayl.burkan.designsystem.AppStyle
import io.github.barqallayl.burkan.designsystem.preview.BurkanPreviewTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** How far the screens are frosted behind a sheet, as it comes and goes. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = RoborazziTestApplication::class, qualifiers = "w360dp-h640dp-xxhdpi")
class GlassBackdropTest {

    @get:Rule
    val rule = createComposeRule()

    private val backdrop = GlassBackdrop()
    private var open by mutableStateOf(false)

    private fun openSheet(style: AppStyle = AppStyle.Material) {
        rule.setContent {
            BurkanPreviewTheme(appStyle = style) {
                CompositionLocalProvider(LocalGlassBackdrop provides backdrop) {
                    if (open) {
                        BurkanBottomSheet(onDismiss = { open = false }) { hide ->
                            TextButton(onClick = { hide { open = false } }, Modifier.height(300.dp)) { Text("Done") }
                        }
                    }
                }
            }
        }
        rule.mainClock.autoAdvance = false
        open = true
    }

    /** What [GlassBackdrop.risen] is on each frame until it has not changed for a while. */
    private fun followed(): List<Float> = buildList {
        repeat(60) {
            rule.mainClock.advanceTimeByFrame()
            rule.waitForIdle()
            add(backdrop.risen)
        }
    }

    private fun comesAndGoesWithTheSheet(style: AppStyle) {
        openSheet(style)
        val rising = followed()
        assertEquals(1f, rising.last())
        assertTrue(rising.any { it > 0f && it < 1f }, "the blur was there before the sheet: $rising")

        rule.onNodeWithText("Done").performClick()
        val leaving = followed()
        assertTrue(leaving.any { it > 0f && it < 1f }, "the blur outlasted the sheet: $leaving")
        assertEquals(leaving.sortedDescending(), leaving, "the blur came back on the way")
        assertEquals(0f, leaving.last())
        assertEquals(emptyList(), backdrop.sheets.toList())
    }

    @Test
    fun `the blur comes and goes with the sheet`() = comesAndGoesWithTheSheet(AppStyle.Material)

    @Test
    fun `the blur comes and goes with One UI's floating sheet`() = comesAndGoesWithTheSheet(AppStyle.OneUi)

    @Test
    fun `the blur clears under the finger that pulls the sheet down`() {
        openSheet()
        followed()

        val handle = rule.onNodeWithContentDescription("Dismiss sheet")
        val pulled = List(5) { step ->
            handle.performTouchInput {
                if (step == 0) down(center)
                moveBy(Offset(0f, 80f))
            }
            repeat(2) { rule.mainClock.advanceTimeByFrame() }
            rule.waitForIdle()
            backdrop.risen
        }

        assertEquals(pulled.distinct().sortedDescending(), pulled)
        assertTrue(pulled.last() < 0.8f, "still blurred by ${pulled.last()} with the sheet well down")
    }

    @Test
    fun `of two sheets the one further up counts`() {
        val leaving = mutableFloatStateOf(1f)
        val coming = mutableFloatStateOf(0.4f)
        backdrop.sheets += listOf(leaving, coming)
        assertEquals(1f, backdrop.risen)

        leaving.floatValue = 0.2f
        assertEquals(0.4f, backdrop.risen)

        backdrop.sheets -= listOf(leaving, coming)
        assertEquals(0f, backdrop.risen)
    }
}
