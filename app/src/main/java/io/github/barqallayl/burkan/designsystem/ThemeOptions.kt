package io.github.barqallayl.burkan.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.materialkolor.PaletteStyle

/**
 * The choices behind the appearance preferences. Each is stored by its entry name, so renaming an entry resets
 * what users chose.
 */
enum class ThemeMode {
    FollowSystem,
    Light,
    Dark,
}

@Composable
fun ThemeMode.isDark(): Boolean = when (this) {
    ThemeMode.FollowSystem -> isSystemInDarkTheme()
    ThemeMode.Light -> false
    ThemeMode.Dark -> true
}

/**
 * The look the whole app is drawn in. [Material] is Material 3 Expressive, as the app was built. [OneUi] follows
 * Samsung's One UI, so the app sits beside the phone's own: a grey screen with white cards, rows parted by hairlines,
 * and the system's font.
 */
enum class AppStyle {
    Material,
    OneUi,
    ;

    companion object {
        /**
         * The style an install from before Material was every phone's first look has been showing, if its user
         * never chose one: One UI on a Samsung, and Material anywhere else. [manufacturer] is the phone's own name
         * for its maker. A new install starts in Material on every phone.
         */
        fun earlierDefaultFor(manufacturer: String?): AppStyle =
            if (manufacturer.equals(SAMSUNG, ignoreCase = true)) OneUi else Material

        private const val SAMSUNG = "samsung"
    }
}

/** The style the shared components draw themselves in. The theme provides it. */
val LocalAppStyle = staticCompositionLocalOf { AppStyle.Material }

/**
 * The app's own blue: what the Material style starts in, and the One UI style's one accent, whatever the wallpaper
 * is, as Samsung's own apps keep theirs.
 */
val BurkanBlue = Color(0xFF1E88E5)

/**
 * The colours the Material style's scheme can be generated from. [Wallpaper] has none of its own: with it the scheme
 * is the phone's, made from the wallpaper as Android's own apps are drawn in it. Stored by entry name, so renaming an
 * entry puts whoever chose it back on [Default].
 */
enum class SeedColors(val color: Color?) {
    Wallpaper(null),
    Blue(BurkanBlue),
    Indigo(Color(0xFF3949AB)),
    Purple(Color(0xFF8E24AA)),
    Pink(Color(0xFFD81B60)),
    Red(Color(0xFFE53935)),
    Orange(Color(0xFFFB8C00)),
    Green(Color(0xFF43A047)),
    Teal(Color(0xFF00897B)),
    ;

    companion object {
        /** The app's own blue, until the user chooses otherwise. */
        val Default: SeedColors = Blue
    }
}

/**
 * Every palette style MaterialKolor generates a scheme in, under names the app owns, so that a renaming in the library
 * cannot reset what the user chose. Stored by entry name. They apply to the colours of the app's own: with
 * [SeedColors.Wallpaper] the phone's scheme is in the style chosen for the phone.
 */
enum class PaletteStyles(val style: PaletteStyle) {
    TonalSpot(PaletteStyle.TonalSpot),
    Neutral(PaletteStyle.Neutral),
    Vibrant(PaletteStyle.Vibrant),
    Expressive(PaletteStyle.Expressive),
    Rainbow(PaletteStyle.Rainbow),
    FruitSalad(PaletteStyle.FruitSalad),
    Monochrome(PaletteStyle.Monochrome),
    Fidelity(PaletteStyle.Fidelity),
    Content(PaletteStyle.Content),

    /** The style Material's 2026 colour spec added. */
    Cmf(PaletteStyle.Cmf()),
    ;

    companion object {
        /** Material's own default, and the one Android's dynamic colour uses. */
        val Default: PaletteStyles = TonalSpot
    }
}

