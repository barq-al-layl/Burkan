package io.github.barqallayl.burkan

import io.github.barqallayl.burkan.designsystem.AppStyle
import io.github.barqallayl.burkan.designsystem.RevealShape
import org.junit.Test
import kotlin.test.assertEquals

/** Which shape each change of look is revealed in. */
class ThemeColorsTest {

    private val dark = ThemeColors(isDark = true, appStyle = AppStyle.Material, pureBlack = false)

    @Test
    fun `a change of theme spreads from the tap`() {
        assertEquals(RevealShape.Circle, dark.revealShapeTo(dark.copy(isDark = false)))
    }

    @Test
    fun `pure black spreads from the tap`() {
        assertEquals(RevealShape.Circle, dark.revealShapeTo(dark.copy(pureBlack = true)))
    }

    @Test
    fun `a change of style wipes down the screen`() {
        assertEquals(RevealShape.Wipe, dark.revealShapeTo(dark.copy(appStyle = AppStyle.OneUi)))
    }

    @Test
    fun `a change of style and theme together wipes down the screen`() {
        assertEquals(RevealShape.Wipe, dark.revealShapeTo(dark.copy(isDark = false, appStyle = AppStyle.OneUi)))
    }
}
