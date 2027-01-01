package io.github.barqallayl.burkan.feature.crash

import org.junit.Test
import kotlin.test.assertEquals

class PrivatePartsTest {

    private fun assertHidden(expected: String, text: String) = assertEquals(expected, text.withoutPrivateParts())

    private fun assertKept(text: String) = assertEquals(text, text.withoutPrivateParts())

    @Test
    fun `the phone's addresses on its network are hidden and the port kept`() {
        assertHidden("Connecting to <address>:41003 failed", "Connecting to 192.168.1.20:41003 failed")
        assertHidden("failed to connect to /<address> (port 41003)", "failed to connect to /10.0.0.7 (port 41003)")
        assertHidden("Connecting to <address>:41003", "Connecting to fe80::1ff:fe23:4567:890a%wlan0:41003")
        assertHidden("to <address>:41003.", "to 2001:db8::8a2e:41003.")
        assertHidden("to /<address>", "to /2001:0db8:85a3:0000:0000:8a2e:0370:7334")
    }

    @Test
    fun `the loopback address says which way was tried`() {
        assertKept("Connecting to 127.0.0.1:37129 failed")
        assertKept("Connecting to ::1 failed")
    }

    @Test
    fun `what has the look of a key is hidden`() {
        assertHidden("key <hidden> refused", "key MIIEvQIBADANBgkqhkiG9w0BAQEFAASCBKcwggSj refused")
        assertHidden("<hidden>", "9f86d081884c7d659a2feaa0c55ad015a3bf4f1b2b0b822c")
    }

    @Test
    fun `a trace keeps what it is read for`() {
        listOf(
            "at io.github.barqallayl.burkan.feature.apply.data.ApplyRunner.run(ApplyRunner.kt:88)",
            "at a.b.c(r8-map-id-9f86d081884c7d659a2feaa0c55ad015a3bf4f1b2b0b822cd15d6c15b0f00a08:12)",
            "at androidx.navigation3.runtime.NavEntryKt.rememberSaveableStateHolderNavEntryDecorator(NavEntry.kt:41)",
            "Shizuku 13.6.0.r1086, Android 16, 12:30:45, Interface::add",
        ).forEach(::assertKept)
    }
}
