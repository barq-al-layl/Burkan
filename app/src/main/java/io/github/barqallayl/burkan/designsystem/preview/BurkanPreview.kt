package io.github.barqallayl.burkan.designsystem.preview

import io.github.barqallayl.burkan.core.ui.LocalToday
import io.github.barqallayl.burkan.designsystem.component.LocalStillDrawings
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewWrapperProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import io.github.barqallayl.burkan.core.storage.SettingsStorage
import io.github.barqallayl.burkan.core.ui.LocalCurrentYear
import io.github.barqallayl.burkan.designsystem.AppStyle
import io.github.barqallayl.burkan.designsystem.BurkanTheme
import io.github.barqallayl.burkan.designsystem.PaletteStyles
import io.github.barqallayl.burkan.designsystem.SeedColors
import io.github.barqallayl.burkan.designsystem.resolved
import io.github.barqallayl.burkan.designsystem.ThemeMode
import io.github.barqallayl.burkan.designsystem.component.LocalGlassBlurs
import io.github.barqallayl.burkan.designsystem.isDark

/**
 * The app's preview. Every preview is also a screenshot test.
 *
 * Pair it with `@PreviewWrapper(BurkanPreviewWrapper::class)` to render in the app's theme with the default
 * preferences. A preview that needs dark, large text or another seed leaves the wrapper off and wraps its body in
 * [BurkanPreviewTheme] instead.
 */
@Preview(showBackground = true)
annotation class BurkanPreview

/** Applies [BurkanPreviewTheme] with the default preferences, in Android Studio and in screenshot tests. */
class BurkanPreviewWrapper : PreviewWrapperProvider {
    @Composable
    override fun Wrap(content: @Composable () -> Unit) {
        BurkanPreviewTheme(content = content)
    }
}

/** The app's theme for a preview, applied the way `App.kt` applies it. Defaults are those of a fresh install. */
@Composable
fun BurkanPreviewTheme(
    themeMode: ThemeMode = SettingsStorage.Defaults.themeMode,
    // A fixed colour: the wallpaper's accent is whatever the machine drawing the preview has.
    seedColor: SeedColors = SeedColors.Blue,
    paletteStyle: PaletteStyles = SettingsStorage.Defaults.paletteStyle,
    appStyle: AppStyle = SettingsStorage.Defaults.appStyle,
    pureBlack: Boolean = SettingsStorage.Defaults.PURE_BLACK,
    // The phone's own font size, as its user may have set it: a preview at [LargeFontScale] shows what gives way.
    fontScale: Float = 1f,
    content: @Composable () -> Unit,
) {
    val density = LocalDensity.current
    // The sample runs are from this year, and stay written that way whenever the screenshots are recorded.
    CompositionLocalProvider(
        LocalCurrentYear provides PREVIEW_YEAR,
        LocalToday provides PREVIEW_TODAY,
        // A screenshot is of how a drawing ends; one that keeps moving would never let it be taken.
        LocalStillDrawings provides true,
        LocalDensity provides Density(density.density, density.fontScale * fontScale),
        LocalGlassBlurs provides false,
    ) {
        BurkanTheme(
            isDarkTheme = themeMode.isDark(),
            seedColor = seedColor.resolved(),
            paletteStyle = paletteStyle.style,
            appStyle = appStyle,
            pureBlack = pureBlack,
            wallpaper = seedColor == SeedColors.Wallpaper,
        ) {
            Surface(content = content)
        }
    }
}

private const val PREVIEW_YEAR = 2026

/** The day the sample runs' newest is from, so the log's headings read "Today" and "Yesterday". */
private val PREVIEW_TODAY = java.time.LocalDate.of(PREVIEW_YEAR, 10, 1)

/** A large system font size, for previews that check a screen still holds together at one. */
const val LargeFontScale = 1.3f
