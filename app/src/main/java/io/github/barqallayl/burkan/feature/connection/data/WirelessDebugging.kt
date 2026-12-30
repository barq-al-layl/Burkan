package io.github.barqallayl.burkan.feature.connection.data

import android.Manifest
import android.app.Application
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.Build
import android.provider.Settings
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged

/** The phone's wireless-debugging switch and what it depends on. */
interface WirelessDebugging {
    fun isOn(): Boolean

    /** Writes the switch. False when the app does not hold `WRITE_SECURE_SETTINGS`, so nothing was written. */
    fun set(on: Boolean): Boolean

    fun canSwitch(): Boolean

    /**
     * Whether the switch can stay on where Android does not start wireless debugging: without Wi-Fi, or on a network
     * the user has not allowed. Up to Android 16 the system puts it back to off there.
     */
    val staysOnWhereRefused: Boolean

    /** Whether the phone is connected to a Wi-Fi network, which need not be the one it reaches the internet through. */
    fun isWifiConnected(): Boolean

    /**
     * [isWifiConnected], from now on: its answer at once, then again whenever a Wi-Fi network comes up or goes. For a
     * screen that says whether the phone is on Wi-Fi while the user may be changing it from the notification shade,
     * which does not take the app out of the foreground.
     */
    val wifiConnected: Flow<Boolean>

    /**
     * Whether Android ends a pairing some time after it was made: 7 days, unless that limit was switched off, here or
     * by Developer options' "Disable adb authorization timeout". Connecting over Wi-Fi does not start the time again.
     * An app whose pairing has ended has to pair again before it can connect. False when the phone will not say.
     */
    fun forgetsPairings(): Boolean

    /**
     * Switches that limit off, for every computer the phone trusts and not Burkan alone, so only when the user asks.
     * False when the app does not hold `WRITE_SECURE_SETTINGS`, so nothing was written.
     */
    fun keepPairings(): Boolean
}

@Inject
@ContributesBinding(AppScope::class)
class SettingsWirelessDebugging(private val application: Application) : WirelessDebugging {

    override fun isOn(): Boolean = Settings.Global.getInt(application.contentResolver, ADB_WIFI_ENABLED, 0) == 1

    override fun set(on: Boolean): Boolean {
        if (!canSwitch()) return false
        return Settings.Global.putInt(application.contentResolver, ADB_WIFI_ENABLED, if (on) 1 else 0)
    }

    override fun canSwitch(): Boolean =
        application.checkSelfPermission(Manifest.permission.WRITE_SECURE_SETTINGS) == PackageManager.PERMISSION_GRANTED

    override val staysOnWhereRefused: Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.CINNAMON_BUN

    override fun isWifiConnected(): Boolean =
        application.getSystemService(ConnectivityManager::class.java).wifiNetwork() != null

    override val wifiConnected: Flow<Boolean> = callbackFlow {
        val connectivity = application.getSystemService(ConnectivityManager::class.java)
        // Asked again on every change rather than counted from the callbacks: the phone can hold more than one Wi-Fi
        // network for a moment while it moves between them.
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                trySend(isWifiConnected())
            }

            override fun onLost(network: Network) {
                trySend(isWifiConnected())
            }
        }
        trySend(isWifiConnected())
        connectivity.registerNetworkCallback(wifiNetworkRequest(), callback)
        awaitClose { connectivity.unregisterNetworkCallback(callback) }
    }.conflate().distinctUntilChanged()

    override fun forgetsPairings(): Boolean = try {
        Settings.Global.getLong(application.contentResolver, ADB_ALLOWED_CONNECTION_TIME, DEFAULT_CONNECTION_TIME) != 0L
    } catch (_: SecurityException) {
        // A key Android does not let this app read: say nothing rather than warn on a guess.
        false
    }

    override fun keepPairings(): Boolean =
        canSwitch() && Settings.Global.putLong(application.contentResolver, ADB_ALLOWED_CONNECTION_TIME, 0L)

    private companion object {
        /** `Settings.Global.ADB_WIFI_ENABLED`, which is hidden from the SDK. */
        const val ADB_WIFI_ENABLED = "adb_wifi_enabled"

        /**
         * `Settings.Global.ADB_ALLOWED_CONNECTION_TIME`, hidden from the SDK: how long, in milliseconds, a key stays
         * authorised. A connection over USB starts the time again, one over Wi-Fi does not. 0 when there is no limit.
         */
        const val ADB_ALLOWED_CONNECTION_TIME = "adb_allowed_connection_time"

        /** What Android takes when the key is unset: 7 days. */
        const val DEFAULT_CONNECTION_TIME = 7L * 24 * 60 * 60 * 1000
    }
}

/** What counts as a Wi-Fi network, both when asking for the one that is up and when waiting for one to come up. */
fun wifiNetworkRequest(): NetworkRequest =
    NetworkRequest.Builder().addTransportType(NetworkCapabilities.TRANSPORT_WIFI).build()

/**
 * The Wi-Fi network the phone is connected to, or null when it is on none.
 *
 * Not the network the phone reaches the internet through, which is still mobile data for a moment after Wi-Fi has
 * connected, and for as long as the Wi-Fi has no internet behind it. Wireless debugging needs Wi-Fi to be
 * connected, not to be the way out.
 */
// Deprecated for apps that would call it again and again to follow the networks. Asked once, it is the only way to
// hear of a network that is not the default one without waiting on a callback.
@Suppress("DEPRECATION")
fun ConnectivityManager.wifiNetwork(): Network? {
    val wifi = wifiNetworkRequest()
    return allNetworks.firstOrNull { network -> wifi.canBeSatisfiedBy(getNetworkCapabilities(network)) }
}
