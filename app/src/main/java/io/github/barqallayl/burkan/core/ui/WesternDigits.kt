package io.github.barqallayl.burkan.core.ui

import android.content.Context
import android.content.res.Configuration
import android.os.LocaleList
import java.util.IllformedLocaleException
import java.util.Locale

/**
 * What to lay over this context's configuration so that numbers are written 0 to 9 whatever the phone's language is.
 * The app's words are English on every phone, and Android writes a number inside them in the digits of the phone's
 * language: "Restart ١٢ apps" on an Egyptian one. The languages stay the phone's, with their direction and their dates.
 */
fun Context.westernDigits(): Configuration = Configuration().apply {
    val phone = this@westernDigits.resources.configuration.locales
    setLocales(LocaleList(*Array(phone.size()) { index -> phone[index].withWesternDigits() }))
}

private fun Locale.withWesternDigits(): Locale = try {
    Locale.Builder().setLocale(this).setUnicodeLocaleKeyword("nu", "latn").build()
} catch (_: IllformedLocaleException) {
    // A language no tag can be written for: better its own digits than no language.
    this
}
