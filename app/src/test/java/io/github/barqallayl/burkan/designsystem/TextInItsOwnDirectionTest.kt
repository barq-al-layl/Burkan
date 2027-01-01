package io.github.barqallayl.burkan.designsystem

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.ResolvedTextDirection
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import io.github.barqallayl.burkan.RoborazziTestApplication
import io.github.barqallayl.burkan.designsystem.preview.BurkanPreviewTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.abs
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The app's English on a phone whose language is written from right to left. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = RoborazziTestApplication::class, qualifiers = "ar-rLY-ldrtl")
class TextInItsOwnDirectionTest {

    @get:Rule
    val rule = createComposeRule()

    private val layouts = mutableMapOf<String, TextLayoutResult>()

    private fun show(vararg texts: String, screen: LayoutDirection? = null, style: (Typography) -> TextStyle) {
        rule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides (screen ?: LocalLayoutDirection.current)) {
                BurkanPreviewTheme {
                    Column {
                        texts.forEach { text ->
                            Text(
                                text,
                                modifier = Modifier.fillMaxWidth(),
                                style = style(MaterialTheme.typography),
                                onTextLayout = { layouts[text] = it },
                            )
                        }
                    }
                }
            }
        }
        rule.waitForIdle()
    }

    private fun directionOf(text: String) = layouts.getValue(text).getParagraphDirection(0)

    private fun assertAtTheRight(text: String) = layouts.getValue(text).let {
        assertTrue(abs(it.size.width - it.getLineRight(0)) <= 1f, "$text ends at ${it.getLineRight(0)}")
    }

    private fun assertAtTheLeft(text: String) = layouts.getValue(text).let {
        assertTrue(it.getLineLeft(0) <= 1f, "$text starts at ${it.getLineLeft(0)}")
    }

    @Test
    fun `a sentence is laid out in the direction of its own words, at the side the screen starts from`() {
        show("Restart apps?", "المصحف") { it.titleLarge }

        assertEquals(ResolvedTextDirection.Ltr, directionOf("Restart apps?"))
        assertEquals(ResolvedTextDirection.Rtl, directionOf("المصحف"))
        assertAtTheRight("Restart apps?")
        assertAtTheRight("المصحف")
    }

    @Test
    fun `an app's Arabic name on an English phone stays beside its icon`() {
        show("Chrome", "المصحف", screen = LayoutDirection.Ltr) { it.titleMedium }

        assertEquals(ResolvedTextDirection.Rtl, directionOf("المصحف"))
        assertAtTheLeft("Chrome")
        assertAtTheLeft("المصحف")
    }

    @Test
    fun `every style of both scales does it`() {
        listOf(MaterialTypography, OneUiTypography).forEach { scale ->
            val styles = scale.inItsOwnDirection(LayoutDirection.Rtl).styles()
            val others = styles.filterValues {
                it.textDirection != TextDirection.Content || it.textAlign != TextAlign.Right
            }

            assertEquals(emptySet(), others.keys)
        }
    }

    /** Read off the class, so that a style Material adds is asked about too. */
    private fun Typography.styles(): Map<String, TextStyle> = Typography::class.java.methods
        .filter { it.returnType == TextStyle::class.java && it.parameterCount == 0 }
        .associate { it.name to it.invoke(this) as TextStyle }
        .also { check(it.size >= 30) { "Only ${it.size} styles were found" } }
}
