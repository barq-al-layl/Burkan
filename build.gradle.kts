import nl.littlerobots.vcu.plugin.resolver.VersionSelectors

// Top-level build file where you can add configuration options common to all sub-projects/modules.
plugins {
    alias(libs.plugins.aboutLibraries.android) apply false
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.kotlin.powerAssert) apply false
    alias(libs.plugins.metro) apply false
    alias(libs.plugins.roborazzi) apply false
    alias(libs.plugins.spotless)
    alias(libs.plugins.versionCatalogUpdate)
}

// One formatter for every Kotlin file, run from the command line, so that the formatting does not depend on whose editor
// wrote a file. ktlint reads its rules from .editorconfig, which says why each rule that is off is off.
spotless {
    kotlin {
        target("app/src/**/*.kt")
        ktlint(libs.versions.ktlint.get())
    }
    kotlinGradle {
        target("*.gradle.kts", "app/*.gradle.kts")
        ktlint(libs.versions.ktlint.get())
    }
}

versionCatalogUpdate {

    versionSelector(VersionSelectors.PREFER_STABLE)

    keep {
        keepUnusedVersions.set(true)
    }
}
