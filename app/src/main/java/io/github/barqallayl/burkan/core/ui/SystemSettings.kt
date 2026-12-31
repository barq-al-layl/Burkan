package io.github.barqallayl.burkan.core.ui

import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.core.net.toUri

/**
 * Opens a Settings screen, or Settings itself if this phone does not have that one.
 *
 * It opens as Settings' own window, not as a screen of this app: started plainly it would sit on top of the app in
 * the app's own entry under recent apps, and coming back to the app would mean backing out of Settings.
 */
fun Context.openSettings(intent: Intent) {
    try {
        startActivity(Intent(intent).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: ActivityNotFoundException) {
        startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}

/**
 * The Settings screen [action] names, asked to scroll to the row called [key] and mark it out, so that the one
 * switch the user was sent for does not have to be looked for among a hundred others.
 *
 * Settings has done this for its own search results since Android 8, by an extra it never published. A phone whose
 * Settings does not know the extra, or has no row of that name, opens the screen as it always did.
 */
fun settingsIntent(action: String, key: String): Intent = Intent(action)
    .putExtra(EXTRA_FRAGMENT_ARG_KEY, key)
    // Where Settings reads it up to Android 14.
    .putExtra(EXTRA_FRAGMENT_ARGS, Bundle().apply { putString(EXTRA_FRAGMENT_ARG_KEY, key) })

/** Developer options, at the Wireless debugging row. */
fun wirelessDebuggingIntent(): Intent =
    settingsIntent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS, KEY_WIRELESS_DEBUGGING)

internal val hasSoftwareInformation: Boolean get() = Build.MANUFACTURER.equals(SAMSUNG, ignoreCase = true)

/**
 * About phone, at the way to the build number, which is tapped seven times to bring Developer options out. Android's
 * own Settings has the build number on that screen; Samsung's keeps it one screen further in, under Software
 * information, so there it is that row which is marked.
 */
fun buildNumberIntent(): Intent = settingsIntent(
    Settings.ACTION_DEVICE_INFO_SETTINGS,
    if (hasSoftwareInformation) KEY_SOFTWARE_INFORMATION else KEY_BUILD_NUMBER,
)

/**
 * Burkan's own page of notification settings: where notifications are allowed once Android stops asking, and where
 * each kind of them is turned on or off.
 */
fun notificationSettingsIntent(context: Context): Intent =
    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)

/**
 * Android's request to lift Burkan's battery restriction. The exemption is the point of Setup's battery step, and
 * what keeps a run started from the background from being stopped: neither must be held back.
 */
@SuppressLint("BatteryLife")
fun batteryExemptionIntent(context: Context): Intent =
    Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, "package:${context.packageName}".toUri())

private const val EXTRA_FRAGMENT_ARG_KEY = ":settings:fragment_args_key"
private const val EXTRA_FRAGMENT_ARGS = ":settings:show_fragment_args"

/** The rows' names in Android's own Settings, and in Samsung's. */
private const val KEY_WIRELESS_DEBUGGING = "toggle_adb_wireless"
private const val KEY_BUILD_NUMBER = "build_number"
private const val KEY_SOFTWARE_INFORMATION = "software_info"
private const val SAMSUNG = "samsung"
