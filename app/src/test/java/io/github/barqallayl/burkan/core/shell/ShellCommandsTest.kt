package io.github.barqallayl.burkan.core.shell

import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File
import java.util.concurrent.TimeUnit
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

class ShellCommandsTest {

    private val awkwardValues = listOf(
        "com.example/com.example.Outer\$Inner",
        "a;reboot",
        "two words",
        "it's",
        "'",
        "''",
        "\$(id)",
        "`id`",
        "a\\b",
        "x && y | z > /dev/null",
        "com.example/.A:org.example/.B\$C",
    )

    @Test
    fun `a package name has only letters, digits, underscores and dots`() {
        assertEquals("com.example.notes_2", PackageName.parse("com.example.notes_2")?.value)
        listOf("", "com.example;reboot", "com example", "com.example'", "com/example", "\$x", "com.example\n")
            .forEach { assertNull(PackageName.parse(it), it) }
    }

    @Test
    fun `a setting value is single-quoted with embedded quotes escaped`() {
        assertEquals(
            "settings put secure enabled_accessibility_services 'com.example/com.example.Outer\$Inner'",
            ShellCommands.putSetting(SettingKey.AccessibilityServices, "com.example/com.example.Outer\$Inner").line,
        )
        assertEquals(
            "settings put system accelerometer_rotation 'it'\\''s'",
            ShellCommands.putSetting(SettingKey.AutoRotation, "it's").line,
        )
    }

    @Test
    fun `quoted values reach the program unchanged through a POSIX shell`() {
        // The device shell re-parses the line; /bin/sh parses quoting the same way.
        assumeTrue("needs /bin/sh", File("/bin/sh").canExecute())
        awkwardValues.forEach { value ->
            val line = ShellCommands.putSetting(SettingKey.AutoRotation, value).line
            // Replace the command with printf, so the shell prints the single argument it parsed.
            val printed = sh(line.replaceFirst("settings put system accelerometer_rotation ", "printf %s "))

            assertEquals(value, printed, line)
        }
    }

    @Test
    fun `an empty value is never written`() {
        assertFailsWith<IllegalArgumentException> { ShellCommands.putSetting(SettingKey.EdgePanels, "") }
    }

    @Test
    fun `the bulk stop ends with true so its status is the line's, not the last package's`() {
        val packages = listOf("com.example.a", "org.example.b").map(PackageName::known)

        assertEquals(stopLine("com.example.a", "org.example.b"), ShellCommands.stopAll(packages).line)
    }

    @Test
    fun `the bulk stop keeps each app's alarms with stop-app`() {
        val line = ShellCommands.stopAll(listOf("com.example.a", "org.example.b").map(PackageName::known)).line
        val calls = File.createTempFile("am-calls", ".txt").apply { deleteOnExit() }
        // A stand-in for the phone's `am`, which writes down what it was asked.
        val am = "am() { echo \"\$1 \$2\" >> '$calls'; }; "

        sh(am + line)

        assertEquals(listOf("stop-app com.example.a", "stop-app org.example.b"), calls.readLines())
    }

    @Test
    fun `the bulk stop force-stops on a phone whose am has no stop-app`() {
        val line = ShellCommands.stopAll(listOf("com.example.a", "org.example.b").map(PackageName::known)).line
        val calls = File.createTempFile("am-calls", ".txt").apply { deleteOnExit() }
        // As `am` answers a command it does not know: on standard output, with status 255.
        val am = "am() { if [ \"\$1\" = stop-app ]; then echo \"Unknown command: \$1\"; return 255; fi; " +
            "echo \"\$1 \$2\" >> '$calls'; }; "

        assertEquals("", sh(am + line), "the unknown command is not passed on")
        assertEquals(listOf("force-stop com.example.a", "force-stop org.example.b"), calls.readLines())
    }

    @Test
    fun `a crash names the main process by its id, and falls back to the package when it is not running`() {
        val line = ShellCommands.crash(ShellCommands.SystemUi).line
        // Stand-ins for the phone's two commands: `am` prints what it was asked to crash.
        val am = "am() { printf %s \"\$2\"; }; "

        assertEquals("4394", sh("pidof() { echo 4394; }; $am$line"), "System UI itself, not a helper process")
        assertEquals("com.android.systemui", sh("pidof() { return 1; }; $am$line"))
    }

    @Test
    fun `launching looks the launcher activity up and starts it by name`() {
        assertEquals(
            "c=\$(cmd package resolve-activity --brief -a android.intent.action.MAIN " +
                "-c android.intent.category.LAUNCHER com.example.a | tail -n 1); " +
                "case \"\$c\" in android/*) ;; */*) am start -n \"\$c\" -a android.intent.action.MAIN " +
                "-c android.intent.category.LAUNCHER >/dev/null 2>&1;; esac; true",
            ShellCommands.launchAll(listOf(PackageName.known("com.example.a"))).line,
        )
    }

    @Test
    fun `an app with two icons is passed over, as Android would ask which of them to open`() {
        val line = ShellCommands.launchAll(listOf(PackageName.known("com.example.a"))).line

        // Stand-ins for the phone's commands: `am` says that it was asked to start something. The line discards what it
        // prints, so it is told on a file of its own.
        fun started(answer: String): String {
            val calls = File.createTempFile("started", null).apply { deleteOnExit() }
            sh("cmd() { echo '$answer'; }; am() { echo \"\$3\" >> ${calls.path}; }; $line")
            return calls.readText().trim()
        }

        assertEquals("com.example.a/.Main", started("com.example.a/.Main"))
        assertEquals("", started("android/com.android.internal.app.ResolverActivity"))
        assertEquals("", started("No activity found"))
    }

    @Test
    fun `the home screen comes to the front only if it was there, or nothing was`() {
        val line = ShellCommands.restartLauncher(PackageName.known("org.example.home")).line
        fun commands(front: String): String =
            sh("dumpsys() { echo '$front'; }; am() { echo \"\$1\"; }; sleep() { :; }; $line").trim()

        assertEquals(
            "force-stop\nstart",
            commands("  mFocusedApp=ActivityRecord{7da95cd u0 org.example.home/.Home t49}"),
        )
        assertEquals("force-stop\nstart", commands("  mFocusedApp=null"))
        assertEquals("force-stop\nstart", commands("no such service"))
        assertEquals("force-stop", commands("  mFocusedApp=ActivityRecord{a75047f u0 com.example.game/.Play t50}"))
        assertEquals(
            "force-stop",
            commands("  mFocusedApp=ActivityRecord{a75047f u0 org.example.home.extra/.Play t50}"),
        )
    }

    @Test
    fun `launching never uses monkey, which switches auto-rotate on`() {
        val line = ShellCommands.launchAll(listOf(PackageName.known("com.example.a"))).line

        assertFalse("monkey" in line)
    }

    @Test
    fun `dumps get 20 seconds and bulk commands three minutes`() {
        listOf(ShellCommands.dumpWallpaper(), ShellCommands.dumpProcesses(), ShellCommands.dumpAppWidgets())
            .forEach { assertEquals(20.seconds, it.timeout, it.line) }
        val packages = listOf(PackageName.known("com.example.a"))
        assertEquals(3.minutes, ShellCommands.stopAll(packages).timeout)
        assertEquals(3.minutes, ShellCommands.launchAll(packages).timeout)
    }

    private fun sh(line: String): String {
        val process = ProcessBuilder("/bin/sh", "-c", line).redirectErrorStream(true).start()
        check(process.waitFor(10, TimeUnit.SECONDS)) { "sh did not finish: $line" }
        return process.inputStream.bufferedReader().readText()
    }

    @Test
    fun `going back clears the property, as a restart leaves it, and every process is asked in one dump`() {
        assertEquals("setprop debug.hwui.renderer ''", ShellCommands.clearRenderer().line)
        assertEquals("dumpsys gfxinfo", ShellCommands.gfxInfoAll().line)
    }
}

/** How the bulk stop's line begins: the shell function it calls once a package. */
const val STOP_ALL_PREFIX = "stop_app() { am stop-app \"\$1\" >/dev/null 2>&1 || am force-stop \"\$1\"; }; "

/** The bulk stop's line for [packages], in that order, as the phone receives it. */
fun stopLine(vararg packages: String): String =
    STOP_ALL_PREFIX + packages.joinToString(separator = "") { "stop_app $it; " } + "true"
