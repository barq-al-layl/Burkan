package io.github.barqallayl.burkan.designsystem.component

import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import com.composables.icons.materialsymbols.MaterialSymbols
import com.composables.icons.materialsymbols.outlined.Refresh
import io.github.barqallayl.burkan.RoborazziTestApplication
import io.github.barqallayl.burkan.designsystem.preview.BurkanPreviewTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = RoborazziTestApplication::class, qualifiers = "w360dp-h640dp-xxhdpi")
class BurkanConfirmTest {

    @get:Rule
    val rule = createComposeRule()

    private val answers = mutableListOf<String>()

    @Test
    fun `a dialog is answered once, whatever is tapped before it has gone`() {
        // Left open whatever is answered, as it is until the screen has been drawn again.
        rule.setContent {
            BurkanPreviewTheme {
                BurkanConfirm(
                    icon = MaterialSymbols.Outlined.Refresh,
                    title = "Restart apps?",
                    text = "Save your work.",
                    confirm = "Restart",
                    dismiss = "Cancel",
                    onConfirm = { answers += "restarted" },
                    onDismiss = { answers += "cancelled" },
                )
            }
        }

        rule.onNodeWithText("Restart").performTouchInput {
            click()
            advanceEventTime(90)
            click()
        }
        rule.onNodeWithText("Cancel").performTouchInput { click() }

        assertEquals(listOf("restarted"), answers)
    }
}
