package io.github.barqallayl.burkan

import androidx.compose.animation.ContentTransform
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import dev.zacsweers.metrox.viewmodel.LocalMetroViewModelFactory
import dev.zacsweers.metrox.viewmodel.MetroViewModelFactory
import dev.zacsweers.metrox.viewmodel.metroViewModel
import io.github.barqallayl.burkan.core.navigation.LocalNavigator
import io.github.barqallayl.burkan.core.navigation.appEntryProvider
import io.github.barqallayl.burkan.core.navigation.rememberNavigator
import io.github.barqallayl.burkan.core.navigation.oneUiTransition
import io.github.barqallayl.burkan.core.navigation.pullAwayTransition
import io.github.barqallayl.burkan.core.navigation.rememberBackPullShadeDecorator
import io.github.barqallayl.burkan.core.navigation.slideTransition
import io.github.barqallayl.burkan.designsystem.AppStyle
import io.github.barqallayl.burkan.designsystem.PaletteStyles
import io.github.barqallayl.burkan.designsystem.SeedColors
import io.github.barqallayl.burkan.designsystem.BurkanMotion
import io.github.barqallayl.burkan.designsystem.BurkanTheme
import io.github.barqallayl.burkan.designsystem.burkanMotion
import io.github.barqallayl.burkan.designsystem.component.GlassBackdrop
import io.github.barqallayl.burkan.designsystem.component.LocalGlassBackdrop
import io.github.barqallayl.burkan.designsystem.component.LocalGlassBlurs
import io.github.barqallayl.burkan.designsystem.component.glassBackdrop
import io.github.barqallayl.burkan.designsystem.LocalAppStyle
import io.github.barqallayl.burkan.designsystem.RevealShape
import io.github.barqallayl.burkan.designsystem.ThemeReveal
import io.github.barqallayl.burkan.designsystem.isDark
import io.github.barqallayl.burkan.designsystem.recordsRevealOrigin
import io.github.barqallayl.burkan.designsystem.rememberGlassBlurs
import org.orbitmvi.orbit.compose.collectAsState

/**
 * The composition root: appearance, text size and navigation, each applied once, here. [onThemeChange] is told
 * whether the app is dark, at the start and whenever that changes.
 */
@Composable
fun App(viewModelFactory: MetroViewModelFactory, onThemeChange: (isDark: Boolean) -> Unit) {
    CompositionLocalProvider(LocalMetroViewModelFactory provides viewModelFactory) {
        val viewModel = metroViewModel<AppViewModel>()
        val state by viewModel.collectAsState()
        val appearance = state.appearance ?: return@CompositionLocalProvider
        val opening = state.opening ?: return@CompositionLocalProvider

        val isDarkTheme = appearance.themeMode.isDark()
        // The system bars' icons are the activity's to colour, and it only knows the system's own theme.
        LaunchedEffect(isDarkTheme) { onThemeChange(isDarkTheme) }
        // The theme changes in a circle spreading from the tap, the style in a wipe down the screen.
        ThemeReveal(
            ThemeColors(
                isDarkTheme,
                appearance.appStyle,
                appearance.pureBlack,
                appearance.seedColor,
                appearance.paletteStyle,
            ),
            shapeOf = ThemeColors::revealShapeTo,
        ) { colors ->
            BurkanTheme(
                isDarkTheme = colors.isDark,
                appStyle = colors.appStyle,
                pureBlack = colors.pureBlack,
                seedColor = colors.seedColor,
                paletteStyle = colors.paletteStyle,
            ) {
                // A sheet or a dialog frosts the screens behind it for as long as it is open. The glass gives up its
                // blur when the phone would have it do without.
                val backdrop = remember { GlassBackdrop() }
                CompositionLocalProvider(
                    LocalGlassBackdrop provides backdrop,
                    LocalGlassBlurs provides rememberGlassBlurs(),
                ) {
                    Surface(
                        modifier = Modifier
                            .recordsRevealOrigin()
                            .glassBackdrop(backdrop),
                    ) {
                        AppNavigation(opening)
                    }
                }
            }
        }
    }
}

/** What the colour scheme is generated from. */
internal data class ThemeColors(
    val isDark: Boolean,
    val appStyle: AppStyle,
    val pureBlack: Boolean,
    val seedColor: SeedColors,
    val paletteStyle: PaletteStyles,
) {
    /**
     * How the look changes from this one to [new]: a new style wipes down the screen, as it rebuilds every screen
     * in another shape; the rest is a change of colour, which spreads from the tap that asked for it.
     */
    fun revealShapeTo(new: ThemeColors): RevealShape =
        if (new.appStyle != appStyle) RevealShape.Wipe else RevealShape.Circle
}

/**
 * The one place that decides between getting started and Home. No screen navigates on finishing or losing setup. While
 * getting started, the back stack is the screens gone through: Welcome, the choice of connection, Setup, until setup
 * is complete; opened part way through, it starts as [startStack] says. Each change of [opening] replaces the stack
 * as [routeToReplace] says.
 */
@Composable
private fun AppNavigation(opening: Opening) {
    // Each style changes screen its own way.
    val style = LocalAppStyle.current
    val motion = burkanMotion
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    // Read once: after that the stack is kept, across process death too, and changed only by replacing it below.
    val navigator = rememberNavigator(start = opening.startStack())
    LaunchedEffect(navigator, opening) {
        opening.routeToReplace(navigator.entries)?.let(navigator::replaceAll)
    }
    CompositionLocalProvider(LocalNavigator provides navigator) {
        NavDisplay(
            backStack = navigator.entries,
            onBack = navigator::pop,
            entryDecorators = listOf(
                rememberSaveableStateHolderNavEntryDecorator(),
                rememberViewModelStoreNavEntryDecorator(),
                rememberBackPullShadeDecorator(shaded = style == AppStyle.Material),
            ),
            transitionSpec = { screenTransition(style, motion, forward = true, rtl) },
            popTransitionSpec = { screenTransition(style, motion, forward = false, rtl) },
            predictivePopTransitionSpec = {
                when (style) {
                    AppStyle.Material -> pullAwayTransition(rtl)
                    AppStyle.OneUi -> oneUiTransition(forward = false, rtl)
                }
            },
            entryProvider = ::appEntryProvider,
        )
    }
}

private fun screenTransition(
    style: AppStyle,
    motion: BurkanMotion,
    forward: Boolean,
    rtl: Boolean,
): ContentTransform = when (style) {
    AppStyle.Material -> slideTransition(forward, motion, rtl)
    AppStyle.OneUi -> oneUiTransition(forward, rtl)
}
