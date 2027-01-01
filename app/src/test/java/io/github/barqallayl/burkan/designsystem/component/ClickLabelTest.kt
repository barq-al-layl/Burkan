package io.github.barqallayl.burkan.designsystem.component

import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import io.github.barqallayl.burkan.RoborazziTestApplication
import io.github.barqallayl.burkan.designsystem.preview.BurkanPreviewTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertEquals

/** A row given a click label keeps its own click, and TalkBack is handed the two as one action. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = RoborazziTestApplication::class)
class ClickLabelTest {

    @get:Rule
    val rule = createComposeRule()

    @Test
    fun `a labelled row keeps its click and gains the label`() {
        var clicks = 0
        rule.setContent {
            BurkanPreviewTheme {
                BurkanSegmentItem(
                    index = 0,
                    count = 1,
                    headline = "Source code",
                    modifier = Modifier.clickLabel("open in your browser"),
                    onClick = { clicks++ },
                )
            }
        }
        val row = rule.onNodeWithText("Source code")
        val action = row.fetchSemanticsNode().config[SemanticsActions.OnClick]
        assertEquals("open in your browser", action.label)

        row.performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(1, clicks)
    }
}
