package io.github.barqallayl.burkan.feature.settings.ui

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.vector.ImageVector
import com.composables.icons.materialsymbols.MaterialSymbols
import com.composables.icons.materialsymbols.outlined.Dark_mode
import com.composables.icons.materialsymbols.outlined.Light_mode
import com.composables.icons.materialsymbols.outlined.Palette
import io.github.barqallayl.burkan.R
import io.github.barqallayl.burkan.designsystem.AppStyle
import io.github.barqallayl.burkan.designsystem.PaletteStyles
import io.github.barqallayl.burkan.designsystem.ThemeMode

@get:StringRes
val AppStyle.label: Int
    get() = when (this) {
        AppStyle.Material -> R.string.style_material
        AppStyle.OneUi -> R.string.style_one_ui
    }

@get:StringRes
val ThemeMode.label: Int
    get() = when (this) {
        ThemeMode.FollowSystem -> R.string.theme_follow_system
        ThemeMode.Light -> R.string.theme_light
        ThemeMode.Dark -> R.string.theme_dark
    }

val ThemeMode.icon: ImageVector
    get() = when (this) {
        ThemeMode.FollowSystem -> MaterialSymbols.Outlined.Palette
        ThemeMode.Light -> MaterialSymbols.Outlined.Light_mode
        ThemeMode.Dark -> MaterialSymbols.Outlined.Dark_mode
    }

@get:StringRes
val PaletteStyles.label: Int
    get() = when (this) {
        PaletteStyles.TonalSpot -> R.string.palette_tonal_spot
        PaletteStyles.Neutral -> R.string.palette_neutral
        PaletteStyles.Vibrant -> R.string.palette_vibrant
        PaletteStyles.Expressive -> R.string.palette_expressive
        PaletteStyles.Rainbow -> R.string.palette_rainbow
        PaletteStyles.FruitSalad -> R.string.palette_fruit_salad
        PaletteStyles.Monochrome -> R.string.palette_monochrome
        PaletteStyles.Fidelity -> R.string.palette_fidelity
        PaletteStyles.Content -> R.string.palette_content
        PaletteStyles.Cmf -> R.string.palette_cmf
    }
