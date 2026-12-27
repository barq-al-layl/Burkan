package io.github.barqallayl.burkan.designsystem.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import io.github.barqallayl.burkan.RoborazziTestApplication
import io.github.barqallayl.burkan.designsystem.AppStyle
import io.github.barqallayl.burkan.designsystem.preview.BurkanPreviewTheme
import io.github.barqallayl.burkan.feature.setup.ui.PageDock
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = RoborazziTestApplication::class, qualifiers = "w600dp-h800dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ActionPairTest {
    @get:Rule
    val rule = createComposeRule()

    private fun bounds(label: String) = rule.onNodeWithText(label).fetchSemanticsNode().boundsInRoot

    @Test
    fun `Material sheet keeps both callbacks when labels need their own row`() = checkSheet(AppStyle.Material)

    @Test
    fun `One UI sheet keeps both callbacks when labels need their own row`() = checkSheet(AppStyle.OneUi)

    private fun checkSheet(style: AppStyle) {
        var scale by mutableStateOf(1f)
        val actions = mutableListOf<String>()
        val confirm = "Restart 125 apps"
        val dismiss = "Cancel"
        rule.setContent {
            BurkanPreviewTheme(appStyle = style, fontScale = scale) {
                Box(Modifier.width(420.dp)) {
                    BurkanSheetActions(
                        confirm = confirm,
                        dismiss = dismiss,
                        onConfirm = { actions += confirm },
                        onDismiss = { actions += dismiss },
                    )
                }
            }
        }
        assertTrue(bounds(dismiss).right < bounds(confirm).left)
        rule.runOnIdle { scale = 2f }
        assertTrue(bounds(confirm).bottom < bounds(dismiss).top)
        rule.onNodeWithText(confirm).performClick()
        rule.onNodeWithText(dismiss).performClick()
        assertEquals(listOf(confirm, dismiss), actions)
    }

    @Test
    fun `setup gives a long primary action the first row and keeps the quiet alternative`() {
        val primary = "Open Wireless debugging"
        val secondary = "Already on"
        rule.setContent {
            BurkanPreviewTheme(fontScale = 2f) {
                Box(Modifier.width(320.dp)) {
                    PageDock(primary = primary, onPrimary = {}, secondary = secondary, secondaryQuiet = true)
                }
            }
        }
        assertTrue(bounds(primary).bottom < bounds(secondary).top)
    }
}
