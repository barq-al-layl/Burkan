package io.github.barqallayl.burkan.feature.connection.data

import arrow.core.left
import arrow.core.right
import io.github.barqallayl.burkan.core.model.ShellBackend
import io.github.barqallayl.burkan.core.shell.ShellCommands
import io.github.barqallayl.burkan.core.shell.ShellError
import io.github.barqallayl.burkan.core.shell.ShellResult
import io.github.barqallayl.burkan.core.storage.FakeDeviceStateStorage
import io.github.barqallayl.burkan.core.storage.FakeSettingsStorage
import io.github.barqallayl.burkan.feature.connection.model.ConnectionError
import io.github.barqallayl.burkan.feature.connection.model.ConnectionRoute
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

class AdbShellAccessTest {

    private val client = FakeAdbClient()
    private val discovery = FakeAdbDiscovery().apply {
        endpoints[AdbService.Connect] = AdbEndpoint("192.168.1.20", 37_215)
    }
    private val wirelessDebugging = FakeWirelessDebugging()
    private val deviceState = FakeDeviceStateStorage(paired = true)
    private val settings = FakeSettingsStorage()

    private fun TestScope.access() =
        AdbShellAccess(client, discovery, wirelessDebugging, deviceState, settings, backgroundScope)

    /** Lets the connection kept after a block close. */
    private fun TestScope.afterLinger() {
        advanceTimeBy(AdbShellAccess.LINGER + 1.seconds)
        runCurrent()
    }

    @Test
    fun `with wireless debugging already on, it is left on`() = runTest {
        wirelessDebugging.on = true

        val result = access().withShell { "ran" }
        afterLinger()

        assertEquals("ran".right(), result)
        assertEquals(listOf("connect 127.0.0.1:37215", "disconnect"), client.calls)
        assertEquals(emptyList(), wirelessDebugging.writes)
        assertTrue(wirelessDebugging.on)
    }

    @Test
    fun `wireless debugging switched on by the app is switched off again`() = runTest {
        val result = access().withShell { currentTime }
        afterLinger()

        assertEquals(2_000L.right(), result, "connects only after the switch has settled")
        assertEquals(listOf(true, false), wirelessDebugging.writes)
        assertFalse(wirelessDebugging.on)
    }

    @Test
    fun `switching wireless debugging on is written down until it is off again`() = runTest {
        val access = access()

        access.withShell { assertTrue(deviceState.switchedOnWirelessDebugging.value, "kept while it is on") }
        afterLinger()

        assertFalse(deviceState.switchedOnWirelessDebugging.value)
    }

    @Test
    fun `wireless debugging left on by a process that died is switched off by the next connection`() = runTest {
        // The process switched it on, and died before it could switch it off.
        wirelessDebugging.on = true
        deviceState.switchedOnWirelessDebugging.value = true

        access().withShell { "ran" }
        afterLinger()

        assertEquals(listOf(false), wirelessDebugging.writes)
        assertFalse(wirelessDebugging.on)
        assertFalse(deviceState.switchedOnWirelessDebugging.value)
    }

    @Test
    fun `a switch the system puts back is not written down as on`() = runTest {
        wirelessDebugging.systemRefuses = true

        access().withShell { "ran" }

        assertFalse(deviceState.switchedOnWirelessDebugging.value)
    }

    @Test
    fun `waiting for adbd to settle overlaps the wait for the switch`() = runTest {
        val result = access().withShell(settle = 3.seconds) { currentTime }

        assertEquals(3_000L.right(), result, "3 seconds after the lock, not 2 + 3")
        assertEquals(listOf(true), wirelessDebugging.writes, "switched on at once")
    }

    @Test
    fun `with wireless debugging already on, the settle alone is waited`() = runTest {
        wirelessDebugging.on = true

        assertEquals(3_000L.right(), access().withShell(settle = 3.seconds) { currentTime })
    }

    @Test
    fun `a user who keeps wireless debugging on finds it on after the run`() = runTest {
        settings.turnOffWirelessDebugging.value = false

        assertEquals(Unit.right(), access().withShell { })
        afterLinger()

        assertEquals(listOf(true), wirelessDebugging.writes)
        assertTrue(wirelessDebugging.on)
    }

    @Test
    fun `a connection is kept for a moment, and a block in that time reuses it`() = runTest {
        val access = access()

        access.withShell { }
        advanceTimeBy(5.seconds)
        access.withShell { }
        assertEquals(listOf("connect 127.0.0.1:37215"), client.calls, "one connection, one system notification")
        assertEquals(listOf(true), wirelessDebugging.writes)

        afterLinger()
        assertEquals(listOf("connect 127.0.0.1:37215", "disconnect"), client.calls)
        assertEquals(listOf(true, false), wirelessDebugging.writes)
    }

    @Test
    fun `release closes the connection and switches back at once`() = runTest {
        val access = access()

        access.withShell { }
        access.release()

        assertEquals(listOf("connect 127.0.0.1:37215", "disconnect"), client.calls)
        assertEquals(listOf(true, false), wirelessDebugging.writes)
        afterLinger()
        assertEquals(2, client.calls.size, "nothing is closed twice")
    }

    @Test
    fun `a switch that is on with no Wi-Fi, as Android 17 can leave it, is no Wi-Fi all the same`() = runTest {
        wirelessDebugging.on = true
        wirelessDebugging.wifi = false

        assertEquals(ConnectionError.NoWifi.left(), access().withShell { })
        assertEquals(emptyList(), wirelessDebugging.writes)
        assertEquals(emptyList(), discovery.searches, "nothing is searched for")
    }

    @Test
    fun `where the switch stays on though refused, a daemon that never comes is not started, not missing`() = runTest {
        wirelessDebugging.staysOnWhereRefused = true
        discovery.endpoints.clear()

        assertEquals(ConnectionError.WirelessDebuggingNotStarted.left(), access().withShell { })
        assertEquals(listOf(true, false), wirelessDebugging.writes)
    }

    @Test
    fun `the block can ask how its shell was reached, and nobody can once it is closed`() = runTest {
        wirelessDebugging.on = true
        val access = access()
        val ask = { access.route(ShellBackend.WirelessDebugging) }

        assertEquals(ConnectionRoute.Loopback.right(), access.withShell { ask() })
        access.release()
        assertEquals(null, ask())

        client.connectResults["127.0.0.1"] = ConnectionError.ConnectFailed.left()
        assertEquals(ConnectionRoute.WifiAddress.right(), access.withShell { ask() })
    }

    @Test
    fun `a connection made again by the Wi-Fi address says so, and goes on saying so`() = runTest {
        wirelessDebugging.on = true
        val access = access()

        val routes = access.withShell { shell ->
            client.dropOpens = 1
            client.connectResults["127.0.0.1"] = ConnectionError.ConnectFailed.left()
            val lostOnce = shell.run(ShellCommands.echoOk()).map { access.route(ShellBackend.WirelessDebugging) }
            client.dropOpens = 1
            client.connectResults.clear()
            val lostTwice = shell.run(ShellCommands.echoOk()).map { access.route(ShellBackend.WirelessDebugging) }
            listOf(lostOnce, lostTwice)
        }

        assertEquals(List(2) { ConnectionRoute.WifiAddress.right() }.right(), routes)
    }

    @Test
    fun `no Wi-Fi is reported before touching the switch`() = runTest {
        wirelessDebugging.wifi = false

        assertEquals(ConnectionError.NoWifi.left(), access().withShell { })
        assertEquals(emptyList(), wirelessDebugging.writes)
        assertEquals(emptyList(), client.calls)
    }

    @Test
    fun `without the permission the switch stays off`() = runTest {
        wirelessDebugging.permitted = false
        discovery.endpoints.clear()

        assertEquals(ConnectionError.WirelessDebuggingOff.left(), access().withShell { })
        assertEquals(emptyList(), client.calls)
    }

    @Test
    fun `without the permission, a switch that Android hides but adbd answers behind is used and left on`() = runTest {
        wirelessDebugging.permitted = false

        assertTrue(access().withShell { }.isRight())
        afterLinger()

        assertEquals(listOf("connect 127.0.0.1:37215", "disconnect"), client.calls)
        assertEquals(emptyList(), wirelessDebugging.writes)
        assertFalse(deviceState.switchedOnWirelessDebugging.value)
    }

    @Test
    fun `a switch the system puts back is refused, not retried`() = runTest {
        wirelessDebugging.systemRefuses = true
        discovery.endpoints.clear()

        assertEquals(ConnectionError.WirelessDebuggingRefused.left(), access().withShell { })
        assertEquals(listOf(true), wirelessDebugging.writes)
        assertEquals(emptyList(), client.calls)
    }

    @Test
    fun `a switch that was on and that Android goes on hiding is used and left on`() = runTest {
        wirelessDebugging.on = true
        wirelessDebugging.hidden = true

        assertTrue(access().withShell { }.isRight())
        afterLinger()

        assertEquals(listOf(true), wirelessDebugging.writes)
        assertEquals(listOf("connect 127.0.0.1:37215", "disconnect"), client.calls)
        assertFalse(deviceState.switchedOnWirelessDebugging.value)
    }

    @Test
    fun `a port left over from before the switch went off and on is looked up again`() = runTest {
        client.refusedPorts += 37_215
        // The new port is found only once the old one has been tried a few times.
        discovery.onSearch = {
            if (discovery.searches.size == 4) {
                discovery.endpoints[AdbService.Connect] = AdbEndpoint("192.168.1.20", 40_001)
            }
        }

        assertTrue(access().withShell { }.isRight())

        assertEquals("connect 127.0.0.1:40001", client.calls.last())
        assertEquals(listOf(true), wirelessDebugging.writes)
    }

    @Test
    fun `a port that goes on refusing fails, and the switch goes back off`() = runTest {
        client.refusedPorts += 37_215

        assertEquals(ConnectionError.ConnectFailed.left(), access().withShell { })
        assertEquals(1 + AdbShellAccess.CONNECT_RETRIES, discovery.searches.size)
        assertEquals(listOf(true, false), wirelessDebugging.writes)
    }

    @Test
    fun `a connection lost part way is found again while Android hides the switch`() = runTest {
        wirelessDebugging.on = true
        wirelessDebugging.hidden = true
        client.dropOpens = 1

        val result = access().withShell { it.run(ShellCommands.echoOk()) }

        assertEquals(ShellResult(0, "ok\n", "").right().right(), result)
    }

    @Test
    fun `without the local network permission nothing is switched on or looked for`() = runTest {
        discovery.allowed = false

        assertEquals(ConnectionError.LocalNetworkDenied.left(), access().withShell { })
        assertEquals(emptyList(), wirelessDebugging.writes)
        assertEquals(emptyList(), discovery.searches)
    }

    @Test
    fun `no advertised daemon fails and still switches off`() = runTest {
        discovery.endpoints.clear()

        assertEquals(ConnectionError.DaemonNotFound.left(), access().withShell { })
        assertEquals(listOf(true, false), wirelessDebugging.writes)
    }

    @Test
    fun `a switch found on with no adbd behind it is turned off and on before connecting`() = runTest {
        // USB debugging was switched off, which stopped adbd; the user's wireless debugging still reads as on.
        wirelessDebugging.on = true
        discovery.endpoints.clear()
        wirelessDebugging.onSwitchedOn = {
            discovery.endpoints[AdbService.Connect] = AdbEndpoint("192.168.1.20", 40_001)
        }

        assertEquals("ran".right(), access().withShell { "ran" })
        assertEquals(listOf("connect 127.0.0.1:40001"), client.calls)
        assertEquals(listOf(false, true), wirelessDebugging.writes)
        assertTrue(wirelessDebugging.on)
    }

    @Test
    fun `a switch found on with no adbd behind it fails once turning it off and on finds none either`() = runTest {
        wirelessDebugging.on = true
        discovery.endpoints.clear()

        assertEquals(ConnectionError.DaemonNotFound.left(), access().withShell { })
        assertEquals(listOf(false, true), wirelessDebugging.writes, "turned off and on once, then left on")
        assertTrue(wirelessDebugging.on)
    }

    @Test
    fun `loopback refused falls back to the Wi-Fi address`() = runTest {
        wirelessDebugging.on = true
        client.connectResults["127.0.0.1"] = ConnectionError.ConnectFailed.left()

        assertEquals(Unit.right(), access().withShell { })
        assertEquals(listOf("connect 127.0.0.1:37215", "connect 192.168.1.20:37215"), client.calls)
    }

    @Test
    fun `an unauthorised key sends setup back to pairing, also once setup was complete`() = runTest {
        wirelessDebugging.on = true
        deviceState.isSetupComplete.value = true
        client.connectResults["127.0.0.1"] = ConnectionError.NotAuthorised.left()

        assertEquals(ConnectionError.NotAuthorised.left(), access().withShell { })
        assertFalse(deviceState.isPaired.value)
        assertFalse(deviceState.isSetupComplete.value, "so that App shows Setup again, at the Pair step")
        assertEquals(listOf("connect 127.0.0.1:37215"), client.calls)
    }

    @Test
    fun `a failing block disconnects and switches off at once`() = runTest {
        assertFailsWith<IllegalStateException> { access().withShell { error("boom") } }

        assertEquals("disconnect", client.calls.last())
        assertEquals(listOf(true, false), wirelessDebugging.writes)
    }

    @Test
    fun `a cancelled run disconnects and switches off at once`() = runTest {
        val access = access()
        val run = launch { access.withShell { awaitCancellation() } }
        runCurrent()
        advanceTimeBy(5.seconds)

        run.cancel()
        run.join()

        assertEquals("disconnect", client.calls.last())
        assertEquals(listOf(true, false), wirelessDebugging.writes)
    }

    @Test
    fun `a run cancelled while the switch settles switches it off again`() = runTest {
        val access = access()
        val run = launch { access.withShell { } }
        advanceTimeBy(1.seconds)

        run.cancel()
        run.join()

        assertEquals(listOf(true, false), wirelessDebugging.writes)
        assertFalse(wirelessDebugging.on)
        assertEquals(emptyList(), client.calls, "it never got as far as connecting")
    }

    @Test
    fun `runs do not overlap`() = runTest {
        wirelessDebugging.on = true
        val access = access()
        val firstMayFinish = CompletableDeferred<Unit>()

        val first = async { access.withShell { firstMayFinish.await() } }
        runCurrent()
        val second = async { access.withShell { "second" } }
        runCurrent()
        assertFalse(second.isCompleted, "the second waits for the first")

        firstMayFinish.complete(Unit)
        first.await()
        assertEquals("second".right(), second.await())
    }

    @Test
    fun `a connection lost part way is found again on its new port, and the command carries on`() = runTest {
        wirelessDebugging.on = true

        val result = access().withShell { shell ->
            // adbd restarts, as it does when the keyguard changes, and comes back on another port.
            client.dropOpens = 1
            discovery.endpoints[AdbService.Connect] = AdbEndpoint("192.168.1.20", 40_001)
            shell.run(ShellCommands.echoOk())
        }

        assertEquals(ShellResult(0, "ok\n", "").right().right(), result)
        assertEquals(listOf("connect 127.0.0.1:37215", "connect 127.0.0.1:40001"), client.calls)
    }

    @Test
    fun `a connection that does not come back within 30 seconds fails the command`() = runTest {
        wirelessDebugging.on = true

        val result = access().withShell { shell ->
            client.dropOpens = Int.MAX_VALUE
            discovery.endpoints.clear()
            shell.run(ShellCommands.echoOk()) to currentTime
        }

        val (command, elapsed) = result.getOrNull()!!
        assertEquals(ShellError.NotConnected.left(), command)
        assertTrue(elapsed in 30_000L..31_000L, "gave up after $elapsed ms")
        assertEquals(listOf(false, true), wirelessDebugging.writes, "the switch is turned off and on once, not again")
    }

    @Test
    fun `adbd that stays down after the lock is started again by turning wireless debugging off and on`() = runTest {
        // The user's own switch: the app did not turn it on, and must leave it on.
        wirelessDebugging.on = true
        val access = access()

        val result = access.withShell { shell ->
            // With USB debugging off, adbd exits at the lock and stays down until the switch is written.
            client.dropOpens = 1
            discovery.endpoints.clear()
            wirelessDebugging.onSwitchedOn = {
                discovery.endpoints[AdbService.Connect] = AdbEndpoint("192.168.1.20", 40_001)
            }
            shell.run(ShellCommands.echoOk())
        }
        afterLinger()

        assertEquals(ShellResult(0, "ok\n", "").right().right(), result)
        assertEquals(listOf("connect 127.0.0.1:37215", "connect 127.0.0.1:40001", "disconnect"), client.calls)
        assertEquals(listOf(false, true), wirelessDebugging.writes)
        assertTrue(wirelessDebugging.on, "the user's switch is left on")
        assertFalse(deviceState.switchedOnWirelessDebugging.value)
    }

    @Test
    fun `adbd that comes back by itself is not restarted`() = runTest {
        wirelessDebugging.on = true

        access().withShell { shell ->
            client.dropOpens = 1
            discovery.endpoints[AdbService.Connect] = AdbEndpoint("192.168.1.20", 40_001)
            shell.run(ShellCommands.echoOk())
        }

        assertEquals(emptyList(), wirelessDebugging.writes)
    }

    @Test
    fun `without the permission to write the switch, adbd is only searched for`() = runTest {
        wirelessDebugging.on = true
        wirelessDebugging.permitted = false

        val result = access().withShell { shell ->
            client.dropOpens = Int.MAX_VALUE
            discovery.endpoints.clear()
            shell.run(ShellCommands.echoOk())
        }

        assertEquals(ShellError.NotConnected.left().right(), result)
        assertEquals(emptyList(), wirelessDebugging.writes)
    }

    @Test
    fun `wireless debugging switched off meanwhile ends the reconnection at once`() = runTest {
        wirelessDebugging.on = true

        val result = access().withShell { shell ->
            client.dropOpens = 1
            wirelessDebugging.on = false
            shell.run(ShellCommands.echoOk()) to currentTime
        }

        assertEquals(ShellError.NotConnected.left() to 1_000L, result.getOrNull())
    }
}
