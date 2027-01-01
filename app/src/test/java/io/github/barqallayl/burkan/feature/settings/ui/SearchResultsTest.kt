package io.github.barqallayl.burkan.feature.settings.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import io.github.barqallayl.burkan.RoborazziTestApplication
import io.github.barqallayl.burkan.core.shell.PackageName
import io.github.barqallayl.burkan.core.ui.IconLoader
import io.github.barqallayl.burkan.designsystem.AppStyle
import io.github.barqallayl.burkan.designsystem.preview.BurkanPreviewTheme
import io.github.barqallayl.burkan.feature.settings.model.AppFilter
import io.github.barqallayl.burkan.feature.settings.model.AppList
import io.github.barqallayl.burkan.feature.settings.model.ExcludableApp
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = RoborazziTestApplication::class, qualifiers = "w320dp-h700dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SearchResultsTest {
    @get:Rule
    val rule = createComposeRule()

    private val apps = (1..30).map { ExcludableApp(PackageName.known("org.example.chat$it"), "Chat $it") }
    private var state by mutableStateOf(ExclusionsState(apps = AppList.Loaded(apps)))
    private var query by mutableStateOf("")
    private var filter by mutableStateOf(AppFilter.All)

    private fun show(style: AppStyle) {
        rule.setContent {
            BurkanPreviewTheme(appStyle = style) {
                ExclusionsContent(state, query, filter, { query = it }, { filter = it }, {}, {}, {}, IconLoader.None)
            }
        }
    }

    @Test
    fun `All finds protected apps by label and package without making them selectable`() {
        state = state.copy(fixed = listOf(ExcludableApp(PackageName.known("example.protected"), "Blue light")))
        query = "blue"
        show(AppStyle.Material)
        rule.onNodeWithText("Blue light").assertIsDisplayed()
        rule.onNodeWithText("No app found").assertDoesNotExist()
        query = "example.protected"
        rule.onNodeWithContentDescription("Always kept", useUnmergedTree = true).assertExists()
        filter = AppFilter.Selected
        rule.onNodeWithText("Blue light").assertDoesNotExist()
        rule.onNodeWithText("No app found").assertIsDisplayed()
    }

    @Test
    fun `typing and new results keep focus until a drag in Material`() = search(AppStyle.Material)

    @Test
    fun `typing and new results keep focus until a drag in One UI`() = search(AppStyle.OneUi)

    private fun search(style: AppStyle) {
        filter = AppFilter.User
        show(style)
        val field = rule.onNode(hasSetTextAction())
        field.performTextInput("Chat")
        field.assertIsFocused()
        state = state.copy(apps = AppList.Loaded(apps.dropLast(2)))
        rule.onNodeWithText("Chat 2").assertIsDisplayed()
        field.assertIsFocused()
        rule.onNodeWithText("Chat 2").performTouchInput { swipeUp() }
        field.assertIsNotFocused()
        assertEquals("Chat", query)
        assertEquals(AppFilter.User, filter)
    }

    @Test
    fun `selected chip stays in view when another count grows`() {
        filter = AppFilter.User
        state = state.copy(excluded = apps.take(9).map { it.packageName }.toSet())
        show(AppStyle.OneUi)
        fun checkChip() {
            val node = rule.onNodeWithText("Your apps (30)").assertIsDisplayed().fetchSemanticsNode()
            assertEquals(node.size.width.toFloat(), node.boundsInRoot.width, 1f)
        }
        checkChip()
        state = state.copy(excluded = apps.take(10).map { it.packageName }.toSet())
        checkChip()
    }

    @Test
    fun `an unmatched library search can be cleared without leaving the list`() {
        rule.setContent {
            BurkanPreviewTheme {
                LicencesContent(LicencesState(sampleLibraries), onBack = {})
            }
        }
        val field = rule.onNode(hasSetTextAction())
        field.performTextInput("missing")
        field.assertIsFocused()
        rule.onNodeWithText("No library found").assertIsDisplayed()
        rule.onNodeWithText("No libraries listed").assertDoesNotExist()
        rule.onNodeWithContentDescription("Clear search").performClick()
        rule.onNodeWithText("Compose Widgets").assertIsDisplayed()
    }
}
