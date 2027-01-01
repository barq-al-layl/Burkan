package io.github.barqallayl.burkan.designsystem

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Typography
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.materialkolor.PaletteStyle
import com.materialkolor.dynamiccolor.ColorSpec
import com.materialkolor.material3.DynamicMaterialExpressiveTheme
import com.materialkolor.material3.rememberDynamicColorScheme
import io.github.barqallayl.burkan.designsystem.component.LocalAnimationsRemoved
import io.github.barqallayl.burkan.designsystem.component.rememberAnimationsRemoved

/**
 * The app's theme, in one of its two styles.
 *
 * As [AppStyle.Material] it is Material 3 Expressive with a scheme generated from [seedColor] in [paletteStyle] under
 * Material's 2026 colour spec, and Material's type scale set in Google Sans Flex, the face the app carries. With
 * [SeedColors.Wallpaper] the scheme is the phone's own, as Android's apps are drawn in it: the wallpaper's other
 * colours and the style chosen for the phone are in it, so [paletteStyle] does not apply. As [AppStyle.OneUi] it
 * follows One UI 8.5: the accent is [BurkanBlue] whatever colour the Material style has, as Samsung's own apps keep
 * theirs, the surfaces are One UI's greys and the type scale is One UI's, in the phone's own font. Every appearance choice
 * arrives as a parameter; shapes are Material's own. [pureBlack] sets the Material style's dark surfaces in pure
 * black; One UI's dark theme is black already.
 */
@Composable
fun BurkanTheme(
    isDarkTheme: Boolean,
    appStyle: AppStyle = AppStyle.Material,
    pureBlack: Boolean = false,
    seedColor: SeedColors = SeedColors.Default,
    paletteStyle: PaletteStyles = PaletteStyles.Default,
    content: @Composable () -> Unit,
) {
    // Each style builds its theme its own way, so the content sits at a different place in each. Moved between
    // them, it keeps its state: changing the style must not start the app again from its first screen.
    val currentContent by rememberUpdatedState(content)
    val content = remember { movableContentOf { currentContent() } }
    val statusColors = remember(isDarkTheme) { statusColors(isDarkTheme) }
    val screen = LocalLayoutDirection.current
    val typography = remember(appStyle, screen) {
        val scale = when (appStyle) {
            AppStyle.Material -> MaterialTypography
            AppStyle.OneUi -> OneUiTypography
        }
        scale.inItsOwnDirection(screen)
    }
    // The phone's contrast setting, which the schemes generated here follow as the phone's own scheme does.
    val contrast = contrastLevel(rememberSystemContrast())
    CompositionLocalProvider(
        LocalAppStyle provides appStyle,
        LocalStatusColors provides statusColors,
        LocalAnimationsRemoved provides rememberAnimationsRemoved(),
    ) {
        when (appStyle) {
            AppStyle.Material -> {
                val color = seedColor.color
                if (color == null) {
                    MaterialExpressiveTheme(
                        colorScheme = rememberPhoneColorScheme(isDarkTheme, pureBlack),
                        motionScheme = MotionScheme.expressive(),
                        typography = typography,
                        content = content,
                    )
                } else {
                    DynamicMaterialExpressiveTheme(
                        seedColor = color,
                        isDark = isDarkTheme,
                        isAmoled = pureBlack,
                        style = paletteStyle.style,
                        specVersion = ColorSpec.SpecVersion.SPEC_2026,
                        contrastLevel = contrast,
                        typography = typography,
                        content = content,
                    )
                }
            }

            AppStyle.OneUi -> {
                // The accent keeps the seed's own hue, as One UI's colour palette does.
                val accents = rememberDynamicColorScheme(
                    seedColor = BurkanBlue,
                    isDark = isDarkTheme,
                    style = PaletteStyle.Fidelity,
                    contrastLevel = contrast,
                    specVersion = ColorSpec.SpecVersion.SPEC_2026,
                )
                val colors = remember(accents, isDarkTheme) { accents.withOneUiSurfaces(isDarkTheme) }
                MaterialExpressiveTheme(
                    colorScheme = colors,
                    typography = typography,
                    content = content,
                )
            }
        }
    }
}

/**
 * The phone's own scheme, made from its wallpaper as Android's apps have it. It follows the phone's contrast setting by
 * itself, and a new wallpaper or contrast changes the configuration, which builds it again. [pureBlack] sets the dark
 * theme's screen in black and its text in white, as the generated schemes do, and leaves the containers' tones.
 */
@Composable
private fun rememberPhoneColorScheme(isDark: Boolean, pureBlack: Boolean): ColorScheme {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    return remember(context, configuration, isDark, pureBlack) {
        when {
            !isDark -> dynamicLightColorScheme(context)
            !pureBlack -> dynamicDarkColorScheme(context)
            else -> dynamicDarkColorScheme(context).copy(
                background = Color.Black,
                onBackground = Color.White,
                surface = Color.Black,
                onSurface = Color.White,
            )
        }
    }
}

/**
 * The fill of One UI's buttons: its accent, a shade darker. White on the accent itself measures 3.7:1, and a label
 * needs 4.5. Marks, switches and large words keep the accent.
 */
internal val OneUiButtonBlue = Color(0xFF126EBE)

/** One UI's quiet text on what it raises off its cards. See [raisedQuietText]. */
internal fun oneUiRaisedQuietText(isDark: Boolean): Color = if (isDark) Color(0xFFB0B0B8) else Color(0xFF595962)

/**
 * Quiet text on a raised surface: a sheet, a neutral pill, the floating search. One UI's own grey is made for its
 * screens and cards, and measures under 4.5:1 on these, so it is a shade stronger here. Material's quiet colour reads
 * on all of its surfaces.
 */
val raisedQuietText: Color
    @Composable
    @ReadOnlyComposable
    get() {
        val scheme = MaterialTheme.colorScheme
        if (LocalAppStyle.current != AppStyle.OneUi) return scheme.onSurfaceVariant
        return oneUiRaisedQuietText(isDark = scheme.surface.luminance() < DARK_SURFACE_LUMINANCE)
    }

private const val DARK_SURFACE_LUMINANCE = 0.5f

/**
 * One UI's surfaces and its single accent laid over a generated scheme, as of One UI 8.5: a light grey screen with
 * white cards, or a black screen with near-black cards, a lighter grey for what floats over them, and a hairline
 * between rows.
 */
internal fun ColorScheme.withOneUiSurfaces(isDark: Boolean): ColorScheme {
    val accent = BurkanBlue
    val screen = if (isDark) Color(0xFF000000) else Color(0xFFF2F2F6)
    val card = if (isDark) Color(0xFF1A1A1C) else Color(0xFFFCFCFF)
    val raised = if (isDark) Color(0xFF2C2C2F) else Color(0xFFE8E8EE)
    val text = if (isDark) Color(0xFFFAFAFF) else Color(0xFF1B1B1F)
    val quietText = if (isDark) Color(0xFF9C9CA3) else Color(0xFF6E6E76)
    val blueText = if (isDark) Color(0xFF85C3FF) else Color(0xFF07579B)
    return copy(
        // One accent, the same in both themes, as Samsung's is: what is marked or switched on is this colour, and what
        // is only tinted with it is a tint of it. The generated scheme would give a pale primary in the dark theme and
        // a deep one for its containers. Only small text and the fill under a label leave it, to be read.
        primary = accent,
        onPrimary = Color.White,
        primaryContainer = accent.copy(alpha = if (isDark) 0.24f else 0.14f).compositeOver(card),
        onPrimaryContainer = blueText,
        inversePrimary = accent,
        background = screen,
        onBackground = text,
        surface = screen,
        onSurface = text,
        onSurfaceVariant = quietText,
        surfaceVariant = raised,
        surfaceContainerLowest = card,
        surfaceContainerLow = card,
        surfaceContainer = card,
        surfaceContainerHigh = raised,
        surfaceContainerHighest = raised,
        surfaceBright = card,
        surfaceDim = screen,
        outlineVariant = if (isDark) Color(0xFF303034) else Color(0xFFE2E2E8),
    )
}

/**
 * Material's type scale in the system's own font, which on a Galaxy is Samsung's, reweighted the way One UI sets
 * its screens: a row's name is regular at 18 sp, a group's label small and semibold, and the titles of screens and
 * cards bold.
 */
internal val OneUiTypography: Typography = Typography().let { base ->
    base.copy(
        headlineMedium = base.headlineMedium.copy(fontWeight = FontWeight.Bold),
        headlineSmall = base.headlineSmall.copy(fontWeight = FontWeight.Bold),
        titleLarge = base.titleLarge.copy(fontWeight = FontWeight.Bold),
        titleMedium = base.titleMedium.copy(
            fontWeight = FontWeight.Normal,
            fontSize = 18.sp,
            letterSpacing = 0.sp,
        ),
        titleSmall = base.titleSmall.copy(fontWeight = FontWeight.SemiBold, fontSize = 14.sp),
    )
}.withEvenLines()
