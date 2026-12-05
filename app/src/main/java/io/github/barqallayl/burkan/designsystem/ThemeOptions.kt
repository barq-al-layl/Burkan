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
         * The style a phone gets until its user chooses one: One UI on a Samsung, where it sits beside the phone's
         * own apps, and Material anywhere else. [manufacturer] is the phone's own name for its maker.
         */
        fun defaultFor(manufacturer: String?): AppStyle =
            if (manufacturer.equals(SAMSUNG, ignoreCase = true)) OneUi else Material

        private const val SAMSUNG = "samsung"
    }
}

/** The style the shared components draw themselves in. The theme provides it. */
val LocalAppStyle = staticCompositionLocalOf { AppStyle.Material }

/**
 * The one colour the scheme is generated from, in both styles: a blue of the app's own, whatever the wallpaper is,
 * as Samsung's own apps keep theirs.
 */
val BurkanBlue = Color(0xFF1E88E5)

/** Every MaterialKolor palette style, under names this app owns so a library rename cannot reset a choice. */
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

    /** The variant the 2026 spec added. */
    Cmf(PaletteStyle.Cmf()),
}
