package io.github.barqallayl.burkan.feature.connection.data

import arrow.core.Either
import arrow.core.raise.Raise
import arrow.core.raise.either
import arrow.core.raise.ensure
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.Named
import dev.zacsweers.metro.SingleIn
import io.github.barqallayl.burkan.core.di.AppBindings
import io.github.barqallayl.burkan.core.model.AppError
import io.github.barqallayl.burkan.core.model.ShellBackend
import io.github.barqallayl.burkan.core.shell.AdbShellExecutor
import io.github.barqallayl.burkan.core.shell.ReconnectingShellExecutor
import io.github.barqallayl.burkan.core.shell.ShellExecutor
import io.github.barqallayl.burkan.core.storage.DeviceStateStorage
import io.github.barqallayl.burkan.core.storage.SettingsStorage
import io.github.barqallayl.burkan.feature.connection.model.ConnectionError
import io.github.barqallayl.burkan.feature.connection.model.ConnectionRoute
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/** The one way to a shell on the phone. */
interface ShellAccess {
    /**
     * Connects, or reuses a connection still open from just before, and runs [block] with a shell. Only one block runs
     * at a time: a run holds the connection from start to finish. The shell reconnects by itself when adbd restarts
     * part way through.
     *
     * [settle] is how long adbd may still be restarting from now, as it does when the phone has just locked: a new
     * connection is not tried before it has passed. Switching wireless debugging on, which has its own wait, starts at
     * once, so the two waits overlap.
     *
     * [patience] is how long a shell that is still coming up may be waited for, as Shizuku is after a restart, when
     * it has to start itself first. Wireless debugging has its waits of its own and takes none of this.
     *
     * [backend] is the way to the shell, for a caller that has already read the choice and must not see it change
     * part way through its run; null is the one chosen in Settings now. Only [BackendShellAccess] reads it: each of
     * the two ways to a shell is the way it is.
     */
    suspend fun <T> withShell(
        settle: Duration = Duration.ZERO,
        patience: Duration = Duration.ZERO,
        backend: ShellBackend? = null,
        block: suspend (ShellExecutor) -> T,
    ): Either<AppError, T>

    /**
     * How the shell of [backend] now open was reached, for the block running with it to ask; null while none is open.
     * As with [withShell], only [BackendShellAccess] reads [backend].
     */
    fun route(backend: ShellBackend): ConnectionRoute?

    /** Closes the connection now instead of keeping it for the next block, and switches wireless debugging back. */
    suspend fun release()
}

/**
 * Gets a shell through the phone's own wireless debugging: switches it on if the app may and must, finds the port,
 * connects on loopback with the Wi-Fi address as fallback, and switches wireless debugging off again afterwards if
 * it was the one that switched it on and the user has not asked to keep it on.
 *
 * Every new connection raises the system's "Wireless debugging connected" notification, so a connection is kept for
 * [LINGER] after a block ends, and a block that starts in that time reuses it.
 *
 * Not bound as the [ShellAccess] itself: [BackendShellAccess] chooses between this and Shizuku.
 */
@Inject
@SingleIn(AppScope::class)
class AdbShellAccess(
    private val client: AdbClient,
    private val discovery: AdbDiscovery,
    private val wirelessDebugging: WirelessDebugging,
    private val deviceState: DeviceStateStorage,
    private val settings: SettingsStorage,
    @Named(AppBindings.APP_SCOPE) private val scope: CoroutineScope,
) : ShellAccess {

    private val mutex = Mutex()

    /** The open connection, also while it lingers between blocks. Guarded by [mutex]. */
    private var connection: OpenConnection? = null
    private var closing: Job? = null

    /** The open connection was made while the switch read as off: Android hides it, and it says nothing. */
    private var switchHidden = false

    override fun route(backend: ShellBackend): ConnectionRoute? = connection?.route

    init {
        // What the app switched on is the app's to switch off, and the flag that says so outlives the process. But
        // wireless debugging found off was switched off by someone since, and if it is on the next time, that was
        // not the app: the flag is dropped, so the user's own switch is left alone.
        scope.launch {
            mutex.withLock {
                if (connection == null && !wirelessDebugging.isOn()) deviceState.setSwitchedOnWirelessDebugging(false)
            }
        }
    }

    override suspend fun <T> withShell(
        settle: Duration,
        patience: Duration,
        backend: ShellBackend?,
        block: suspend (ShellExecutor) -> T,
    ): Either<AppError, T> = mutex.withLock {
        closing?.cancel()
        closing = null
        either {
            if (connection == null) connection = open(settle)
            val result = try {
                block(ReconnectingShellExecutor(AdbShellExecutor(client), ::reconnect))
            } catch (e: Throwable) {
                // A failed or cancelled block leaves nothing worth keeping open.
                withContext(NonCancellable) { close() }
                throw e
            }
            closing = scope.launch {
                delay(LINGER)
                mutex.withLock { withContext(NonCancellable) { close() } }
            }
            result
        }
    }

    override suspend fun release() {
        mutex.withLock {
            closing?.cancel()
            closing = null
            withContext(NonCancellable) { close() }
        }
    }

    /**
     * Switches wireless debugging on if needed and connects, not before [settle] has passed. On failure, puts the
     * switch back first.
     */
    private suspend fun Raise<ConnectionError>.open(settle: Duration): OpenConnection = coroutineScope {
        ensure(discovery.isAllowed()) { ConnectionError.LocalNetworkDenied }
        val settling = launch { delay(settle) }
        val alreadyOn = wirelessDebugging.isOn()
        // Reading as off with no permission to write it: Android may be hiding a switch that is on, as it does during
        // setup on some builds of Android 17 (device notes, section 15). adbd answering is what tells.
        val unsure = !alreadyOn && wirelessDebugging.isWifiConnected() && !wirelessDebugging.canSwitch()
        val switchedOn = if (unsure) false else switchOn()
        try {
            settling.join()
            val endpoint = if (unsure) {
                discovery.find(AdbService.Connect, RECONNECT_DISCOVERY_TIMEOUT)
                    ?: raise(ConnectionError.WirelessDebuggingOff)
            } else {
                findDaemon(alreadyOn) ?: raise(notFound())
            }
            val route = connectFirst(endpoint).bind()
            switchHidden = !wirelessDebugging.isOn()
            OpenConnection(switchedOn, route)
        } catch (e: Throwable) {
            if (switchedOn) withContext(NonCancellable) { switchOff() }
            throw e
        }
    }

    /**
     * Finds adbd for a new connection. A switch found on may have no adbd behind it: with USB debugging off, adbd
     * stops when USB debugging is switched off and at every lock and unlock, and only writing the switch starts it
     * again. So a switch that was already on and has nothing behind it after a short search is turned off and on,
     * once, as [reconnect] does. A switch the app has just turned on has started adbd already.
     */
    private suspend fun findDaemon(alreadyOn: Boolean): AdbEndpoint? {
        if (!alreadyOn || !wirelessDebugging.canSwitch()) return discovery.find(AdbService.Connect, DISCOVERY_TIMEOUT)
        discovery.find(AdbService.Connect, RECONNECT_DISCOVERY_TIMEOUT)?.let { return it }
        restartWirelessDebugging()
        return discovery.find(AdbService.Connect, DISCOVERY_TIMEOUT)
    }

    /** What it means that the switch is on and no adbd was found. */
    private fun notFound(): ConnectionError = if (wirelessDebugging.staysOnWhereRefused) {
        ConnectionError.WirelessDebuggingNotStarted
    } else {
        ConnectionError.DaemonNotFound
    }

    /**
     * The first [connect]. For some seconds after wireless debugging went off and on again, as when the status is read
     * right after a cancelled run, Android can still answer with the old port, where nothing listens. So a port that
     * refuses is looked up again every [RECONNECT_PAUSE], up to [CONNECT_RETRIES] times.
     */
    private suspend fun connectFirst(endpoint: AdbEndpoint): Either<ConnectionError, ConnectionRoute> {
        var result = connect(endpoint)
        var retries = CONNECT_RETRIES
        while (result == Either.Left(ConnectionError.ConnectFailed) && retries-- > 0) {
            delay(RECONNECT_PAUSE)
            val again = discovery.find(AdbService.Connect, RECONNECT_DISCOVERY_TIMEOUT) ?: break
            result = connect(again)
        }
        return result
    }

    private suspend fun close() {
        val open = connection ?: return
        connection = null
        client.disconnect()
        if (open.switchedOn) switchOff()
    }

    /**
     * True when this app switched wireless debugging on, and so must switch it off. That includes a switch left on by
     * an earlier process that died before it could switch it off: what it switched on is still the app's.
     */
    private suspend fun Raise<ConnectionError>.switchOn(): Boolean {
        // Asked first, also of a switch that is on: from Android 17 it can be on with no Wi-Fi, and nothing behind it.
        ensure(wirelessDebugging.isWifiConnected()) { ConnectionError.NoWifi }
        if (wirelessDebugging.isOn()) return deviceState.switchedOnWirelessDebugging.first()
        // Written down first, so that a process dying from here on still leaves the switch to be put back.
        deviceState.setSwitchedOnWirelessDebugging(true)
        if (!wirelessDebugging.set(true)) {
            deviceState.setSwitchedOnWirelessDebugging(false)
            raise(ConnectionError.WirelessDebuggingOff)
        }
        try {
            // The system may refuse (an untrusted network, or Wi-Fi lost) and put the switch back by itself.
            delay(SETTLE_TIME)
        } catch (e: CancellationException) {
            // The switch is on by now, and a run cancelled here leaves nothing behind that would switch it off.
            withContext(NonCancellable) { switchOff() }
            throw e
        }
        if (!wirelessDebugging.isOn()) {
            deviceState.setSwitchedOnWirelessDebugging(false)
            // Or it was on all along and Android hides that: writing what is already there changes nothing, so it goes
            // on reading as off. With adbd behind it, it is the user's own switch, and stays on.
            ensure(discovery.find(AdbService.Connect, RECONNECT_DISCOVERY_TIMEOUT) != null) {
                ConnectionError.WirelessDebuggingRefused
            }
            return false
        }
        return true
    }

    private suspend fun switchOff() {
        if (settings.turnOffWirelessDebugging.first()) wirelessDebugging.set(false)
        deviceState.setSwitchedOnWirelessDebugging(false)
    }

    /**
     * Connects again after adbd restarted: it comes back on a new port about a second later, so wait, find the port
     * again and connect, until [RECONNECT_BUDGET] runs out. Runs inside a block, which holds [mutex].
     *
     * With USB debugging off, the USB reset at every lock and unlock leaves no `adb` function, so adbd exits and stays
     * down until wireless debugging is written again, while the switch still reads as on. So when one search finds
     * nothing, the switch is turned off and on again, once per reconnection, if the app may write it. It is left as it
     * was found, on, and so stays whoever's it was.
     */
    private suspend fun reconnect(): Boolean = withTimeoutOrNull(RECONNECT_BUDGET) { reconnectUntilDone() } ?: false

    private suspend fun reconnectUntilDone(): Boolean {
        var restarted = false
        while (true) {
            delay(RECONNECT_PAUSE)
            if (!switchHidden && !wirelessDebugging.isOn()) return false
            val endpoint = discovery.find(AdbService.Connect, RECONNECT_DISCOVERY_TIMEOUT)
            if (endpoint == null) {
                if (!restarted && wirelessDebugging.canSwitch()) {
                    restarted = true
                    restartWirelessDebugging()
                }
                continue
            }
            when (val result = connect(endpoint)) {
                is Either.Right -> {
                    if (result.value == ConnectionRoute.WifiAddress) connection?.route = ConnectionRoute.WifiAddress
                    return true
                }

                is Either.Left -> if (result.value == ConnectionError.NotAuthorised) return false
            }
        }
    }

    /**
     * Turns wireless debugging off and on again, which starts adbd when it has exited. Not cancellable part way: a
     * switch left off by a run that ran out of time there would be the user's switch turned off.
     */
    private suspend fun restartWirelessDebugging() = withContext(NonCancellable) {
        wirelessDebugging.set(false)
        // Two writes close together can reach the system's observer as one, which then sees no change.
        delay(RESTART_GAP)
        wirelessDebugging.set(true)
    }

    private suspend fun connect(endpoint: AdbEndpoint): Either<ConnectionError, ConnectionRoute> {
        val loopback = client.connect(LOOPBACK, endpoint.port).map { ConnectionRoute.Loopback }
        val result = if (loopback == Either.Left(ConnectionError.ConnectFailed)) {
            client.connect(endpoint.host, endpoint.port).map { ConnectionRoute.WifiAddress }
        } else {
            loopback
        }
        // The daemon no longer accepts the key, so setup has to pair again: it is no longer complete, and `App`
        // goes back to it.
        if (result == Either.Left(ConnectionError.NotAuthorised)) {
            deviceState.setPaired(false)
            deviceState.setSetupComplete(false)
        }
        return result
    }

    /**
     * [switchedOn]: this app switched wireless debugging on for the connection, so it switches it off after. [route] is
     * how it was made, or made again when it was lost: once loopback has not answered, it stays the Wi-Fi address.
     */
    private class OpenConnection(val switchedOn: Boolean, var route: ConnectionRoute)

    companion object {
        const val LOOPBACK = "127.0.0.1"
        val SETTLE_TIME = 2.seconds
        val DISCOVERY_TIMEOUT = 30.seconds

        /** How often a port that refused the first connection is looked up again: about as long as an old one stays. */
        const val CONNECT_RETRIES = 12

        /** How long a connection is kept after a block, for the next one to reuse. */
        val LINGER = 10.seconds

        /** How long a lost connection is tried again before the command fails. */
        val RECONNECT_BUDGET = 30.seconds

        /** adbd accepts connections again about a second after it restarts. */
        val RECONNECT_PAUSE = 1.seconds
        val RECONNECT_DISCOVERY_TIMEOUT = 5.seconds

        /** Between switching wireless debugging off and on again when adbd does not come back by itself. */
        val RESTART_GAP = 1.seconds
    }
}
