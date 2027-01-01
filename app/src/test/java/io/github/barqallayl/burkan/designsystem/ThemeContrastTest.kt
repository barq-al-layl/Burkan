package io.github.barqallayl.burkan.designsystem

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import com.materialkolor.PaletteStyle
import com.materialkolor.dynamiccolor.ColorSpec
import com.materialkolor.material3.dynamicColorScheme
import io.github.barqallayl.burkan.designsystem.component.SHEET_GROUP_ALPHA
import io.github.barqallayl.burkan.designsystem.component.SUPPORTING_ALPHA
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ThemeContrastTest {
    @Test
    fun `One UI keeps marks blue and text readable on the screen and inside sheets`() {
        for (dark in listOf(false, true)) {
            for (contrast in listOf(0.0, 0.5, 1.0)) {
                val scheme = dynamicColorScheme(
                    seedColor = BurkanBlue,
                    isDark = dark,
                    contrastLevel = contrast,
                    style = PaletteStyle.Fidelity,
                    specVersion = ColorSpec.SpecVersion.SPEC_2026,
                ).withOneUiSurfaces(dark)
                with(scheme) {
                    assertEquals(BurkanBlue, primary)
                    // A run's title is in the accent itself, large enough to need no more than 3:1.
                    reads(primary, surfaceContainer, atLeast = 3f)
                    reads(onPrimary, OneUiButtonBlue)
                    reads(onPrimaryContainer, primaryContainer)
                    val sheetGroup = onSurface.copy(alpha = SHEET_GROUP_ALPHA).compositeOver(surfaceContainerHigh)
                    for (background in listOf(surface, surfaceContainer, surfaceContainerHigh, sheetGroup)) {
                        reads(onPrimaryContainer, background)
                        reads(onSurface.copy(alpha = SUPPORTING_ALPHA), background)
                        reads(onSurface, background)
                    }
                    for (background in listOf(surface, surfaceContainer)) reads(onSurfaceVariant, background)
                    for (background in listOf(surfaceContainerHigh, sheetGroup)) {
                        reads(oneUiRaisedQuietText(dark), background)
                    }
                }
            }
        }
    }

    @Test
    fun `Material labels stay readable with warm and cool seeds and pure black`() {
        for (seed in listOf(SeedColors.Red, SeedColors.Teal)) {
            for ((dark, black) in listOf(false to false, true to false, true to true)) {
                for (contrast in listOf(0.0, 1.0)) {
                    val scheme = dynamicColorScheme(
                        seedColor = requireNotNull(seed.color),
                        isDark = dark,
                        isAmoled = black,
                        contrastLevel = contrast,
                        style = PaletteStyles.Default.style,
                        specVersion = ColorSpec.SpecVersion.SPEC_2026,
                    )
                    with(scheme) {
                        reads(onPrimary, primary)
                        reads(onPrimaryContainer, primaryContainer)
                        reads(onSecondaryContainer, secondaryContainer)
                        reads(onSurface, surface)
                        reads(onSurfaceVariant, surfaceContainer)
                        reads(error, surfaceContainer)
                    }
                }
            }
        }
    }

    private fun reads(text: Color, background: Color, atLeast: Float = 4.5f) {
        val a = text.compositeOver(background).luminance()
        val b = background.luminance()
        val contrast = (maxOf(a, b) + 0.05f) / (minOf(a, b) + 0.05f)
        assertTrue(contrast >= atLeast, "$text on $background measured $contrast")
    }
}
