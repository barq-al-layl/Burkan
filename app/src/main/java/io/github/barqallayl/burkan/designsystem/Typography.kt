package io.github.barqallayl.burkan.designsystem

import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import io.github.barqallayl.burkan.R

/**
 * Google Sans Flex, the face Material 3 Expressive is drawn in, carried by the app as one variable file and set at
 * each weight the type scale asks for. Only the Material style is set in it: One UI's look is the phone's own font.
 */
@OptIn(ExperimentalTextApi::class)
val GoogleSansFlex: FontFamily = FontFamily(
    listOf(100, 200, 300, 400, 500, 600, 700, 800, 900).map { weight ->
        Font(
            resId = R.font.google_sans_flex,
            weight = FontWeight(weight),
            variationSettings = FontVariation.Settings(FontVariation.weight(weight)),
        )
    },
)

/**
 * Material's type scale in [fontFamily], weighted as Expressive apps set it: display and the larger headlines bold,
 * the smaller headline and titles semibold, labels medium and body text regular. Each emphasized style is a step
 * heavier than its base, so what stands out does so from bold text around it too. Sizes, line heights and letter
 * spacing are Material's own.
 */
fun materialTypography(fontFamily: FontFamily): Typography {
    val base = Typography()
    fun TextStyle.inFont(weight: FontWeight) = copy(fontFamily = fontFamily, fontWeight = weight)
    return Typography(
        displayLarge = base.displayLarge.inFont(FontWeight.Bold),
        displayMedium = base.displayMedium.inFont(FontWeight.Bold),
        displaySmall = base.displaySmall.inFont(FontWeight.Bold),
        headlineLarge = base.headlineLarge.inFont(FontWeight.Bold),
        headlineMedium = base.headlineMedium.inFont(FontWeight.Bold),
        headlineSmall = base.headlineSmall.inFont(FontWeight.SemiBold),
        titleLarge = base.titleLarge.inFont(FontWeight.SemiBold),
        titleMedium = base.titleMedium.inFont(FontWeight.SemiBold),
        titleSmall = base.titleSmall.inFont(FontWeight.SemiBold),
        bodyLarge = base.bodyLarge.inFont(FontWeight.Normal),
        bodyMedium = base.bodyMedium.inFont(FontWeight.Normal),
        bodySmall = base.bodySmall.inFont(FontWeight.Normal),
        labelLarge = base.labelLarge.inFont(FontWeight.Medium),
        labelMedium = base.labelMedium.inFont(FontWeight.Medium),
        labelSmall = base.labelSmall.inFont(FontWeight.Medium),
        displayLargeEmphasized = base.displayLargeEmphasized.inFont(FontWeight.ExtraBold),
        displayMediumEmphasized = base.displayMediumEmphasized.inFont(FontWeight.ExtraBold),
        displaySmallEmphasized = base.displaySmallEmphasized.inFont(FontWeight.ExtraBold),
        headlineLargeEmphasized = base.headlineLargeEmphasized.inFont(FontWeight.ExtraBold),
        headlineMediumEmphasized = base.headlineMediumEmphasized.inFont(FontWeight.ExtraBold),
        headlineSmallEmphasized = base.headlineSmallEmphasized.inFont(FontWeight.Bold),
        titleLargeEmphasized = base.titleLargeEmphasized.inFont(FontWeight.Bold),
        titleMediumEmphasized = base.titleMediumEmphasized.inFont(FontWeight.Bold),
        titleSmallEmphasized = base.titleSmallEmphasized.inFont(FontWeight.Bold),
        bodyLargeEmphasized = base.bodyLargeEmphasized.inFont(FontWeight.Medium),
        bodyMediumEmphasized = base.bodyMediumEmphasized.inFont(FontWeight.Medium),
        bodySmallEmphasized = base.bodySmallEmphasized.inFont(FontWeight.Medium),
        labelLargeEmphasized = base.labelLargeEmphasized.inFont(FontWeight.SemiBold),
        labelMediumEmphasized = base.labelMediumEmphasized.inFont(FontWeight.SemiBold),
        labelSmallEmphasized = base.labelSmallEmphasized.inFont(FontWeight.SemiBold),
    )
}

/** The Material style's type scale, made once. */
val MaterialTypography: Typography = materialTypography(GoogleSansFlex)
