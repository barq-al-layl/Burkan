package io.github.barqallayl.burkan.feature.setup.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import io.github.barqallayl.burkan.RoborazziTestApplication
import io.github.barqallayl.burkan.core.model.ShellBackend
import io.github.barqallayl.burkan.core.shell.ShellError
import io.github.barqallayl.burkan.designsystem.AppStyle
import io.github.barqallayl.burkan.designsystem.preview.BurkanPreviewTheme
import io.github.barqallayl.burkan.feature.connection.data.PairingStatus
import io.github.barqallayl.burkan.feature.connection.model.PairingError
import io.github.barqallayl.burkan.feature.setup.model.SetupStep
import io.github.barqallayl.burkan.feature.setup.model.stepsFor
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = RoborazziTestApplication::class, qualifiers = "w320dp-h640dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SetupContentTest {
    @get:Rule
    val rule = createComposeRule()

    private val actions = mutableListOf<SetupStep>()
    private var state by mutableStateOf(SetupState(done = before(SetupStep.Pair)))

    private fun before(step: SetupStep, backend: ShellBackend = ShellBackend.WirelessDebugging) =
        stepsFor(backend).takeWhile { it != step }.toSet()

    private fun show(
        style: AppStyle = AppStyle.Material,
        scale: Float = 1f,
        samsung: Boolean = false,
        blocked: Boolean = false,
    ) {
        rule.setContent {
            BurkanPreviewTheme(appStyle = style, fontScale = scale) {
                SetupContent(
                    state = state,
                    softwareInformation = samsung,
                    notificationSettings = blocked,
                    onAction = { actions += it },
                    onPass = {},
                    onSwitchBackend = {},
                    onApplyFirst = {},
                    onSkipFirstApply = {},
                )
            }
        }
    }

    @Test
    fun `the standard build number path omits the Samsung submenu`() {
        state = SetupState(done = before(SetupStep.DeveloperOptions))
        show()
        rule.onNodeWithContentDescription("Settings › About phone › Build number: Tap 7 times").assertExists()
        rule.onNodeWithText("Can’t find it?").assertIsDisplayed()
    }

    @Test
    fun `Samsung keeps Software information and a blocked permission names Settings`() {
        state = SetupState(done = emptySet())
        show(samsung = true, blocked = true)
        rule.onNodeWithText("Open notification settings").assertIsDisplayed()
        state = SetupState(done = before(SetupStep.DeveloperOptions))
        rule.onNodeWithContentDescription("Settings › About phone › Software information › Build number: Tap 7 times")
            .assertExists()
    }

    @Test
    fun `Back shows the result at double text size and Next returns to the unfinished step`() {
        show(scale = 2f)
        val back = rule.onNodeWithContentDescription("Back")
        back.performClick()
        rule.onNodeWithText("Wireless debugging is on").assertIsDisplayed()
        back.performClick()
        rule.onNodeWithText("Developer options are on").assertIsDisplayed()
        rule.onNodeWithContentDescription("Done").assertIsDisplayed()
        rule.onNodeWithText("Tap Build number 7 times.").assertDoesNotExist()
        val next = rule.onNodeWithText("Next")
        next.assertIsDisplayed().performClick()
        next.performClick()
        rule.onNodeWithText("Open Wireless debugging").performClick()
        assertEquals(listOf(SetupStep.Pair), actions)
    }

    @Test
    fun `pairing keeps the way through Settings until the code is submitted and retries the right step`() {
        show()
        val guide =
            rule.onNodeWithContentDescription(
                "Developer options › Wireless debugging › Pair device with pairing code: Tap",
            )
        val instructions = rule.onNodeWithText("6-digit code", substring = true)
        guide.assertExists()
        instructions.assertIsDisplayed()
        state = state.copy(pairing = PairingStatus.Pairing)
        guide.assertDoesNotExist()
        instructions.assertDoesNotExist()
        for (error in listOf(PairingError.WrongCode, PairingError.TimedOut, PairingError.DialogClosed)) {
            state = state.copy(pairing = PairingStatus.Failed(error))
            guide.assertExists()
            rule.onNodeWithText("Try again").performClick()
        }
        assertEquals(List(3) { SetupStep.Pair }, actions)
    }

    @Test
    fun `a lost connection retries finishing without asking for the pairing code again`() {
        state = SetupState(done = before(SetupStep.Finishing), failure = ShellError.ConnectionLost)
        show()
        rule.onNodeWithText("The connection to Wireless debugging was lost.").assertIsDisplayed()
        rule.onNodeWithText("6-digit code", substring = true).assertDoesNotExist()
        rule.onNodeWithText("Try again").performClick()
        assertEquals(listOf(SetupStep.Finishing), actions)
    }

    @Test
    @Config(qualifiers = "w411dp-h914dp-xhdpi")
    fun `the large notification drawing and the tick reserve the same space`() {
        state = SetupState(done = before(SetupStep.Notifications))
        show()
        val prompt = rule.onNodeWithText("Allow notifications").fetchSemanticsNode().boundsInRoot
        state = state.copy(isCurrentMet = true)
        val done = rule.onNodeWithText("Notifications are allowed").fetchSemanticsNode().boundsInRoot
        assertEquals(prompt.topLeft, done.topLeft)
        rule.onNodeWithContentDescription("Done").assertIsDisplayed()
    }

    // Wide enough for the heading to take one line, and so not to fill the page by itself.
    @Test
    @Config(qualifiers = "w411dp-h914dp-xhdpi")
    fun `the heading stays where it is when a step is done`() {
        state = SetupState(done = before(SetupStep.Finishing))
        show()
        fun left(heading: String) = rule.onNodeWithText(heading).fetchSemanticsNode().boundsInRoot.left
        val doing = left("Finishing setup")
        state = state.copy(isCurrentMet = true)
        assertEquals(doing, left("Burkan is connected"))
    }

    @Test
    fun `the pairing page keeps its words while it slides out`() {
        state = SetupState(done = before(SetupStep.Finishing), isCurrentMet = true)
        show()
        rule.onNodeWithText("Burkan is connected").assertIsDisplayed()
        rule.mainClock.autoAdvance = false
        state = SetupState(done = before(SetupStep.KeepPairing))
        rule.waitForIdle()
        // Far enough for the next page to be on its way in, and the last not yet out.
        repeat(4) { rule.mainClock.advanceTimeByFrame() }
        rule.onNodeWithText("Keep Burkan paired").assertExists()
        rule.onNodeWithText("Burkan is connected").assertExists()
        rule.onNodeWithText("Burkan is paired").assertDoesNotExist()
    }

    @Test
    fun `One UI shows the Shizuku result and a compact Next without pairing instructions`() {
        state = SetupState(backend = ShellBackend.Shizuku, done = before(SetupStep.Battery, ShellBackend.Shizuku))
        show(AppStyle.OneUi)
        rule.onNodeWithContentDescription("Back").performClick()
        rule.onNodeWithText("Burkan is connected").assertIsDisplayed()
        rule.onNodeWithText("6-digit code", substring = true).assertDoesNotExist()
        rule.onNodeWithText("Next").assertWidthIsEqualTo(180.dp).performClick()
        rule.onNodeWithText("Let Burkan run after a restart").assertIsDisplayed()
    }
}
