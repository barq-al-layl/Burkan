package io.github.barqallayl.burkan.feature.apply.data

import io.github.barqallayl.burkan.core.shell.PackageName
import io.github.barqallayl.burkan.core.shell.ShellCommands
import io.github.barqallayl.burkan.core.shell.fixture
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class OutputParsersTest {

    @Test
    fun `package list strips the prefix and keeps the order`() {
        val packages = parsePackageList(fixture("pm-list-packages.txt"))

        assertEquals(20, packages.size)
        assertEquals(names("com.android.systemui", "com.sec.android.app.launcher"), packages.take(2))
        assertEquals(PackageName.known("org.example.chat"), packages.last())
    }

    @Test
    fun `package list skips anything that is not a package line`() {
        val stdout = "package:com.example.a\nError: something\npackage:bad name\n\npackage:org.example.b\n"

        assertEquals(names("com.example.a", "org.example.b"), parsePackageList(stdout))
    }

    @Test
    fun `input methods are the part before the slash`() {
        assertEquals(
            names("com.samsung.android.honeyboard", "com.google.android.tts").toSet(),
            parseInputMethodPackages(fixture("ime-list.txt")),
        )
    }

    @Test
    fun `the wallpaper is the current component, not the default one listed first`() {
        assertEquals(
            PackageName.known("com.samsung.android.wallpaper.live"),
            parseWallpaperPackage(fixture("dumpsys-wallpaper.txt")),
        )
    }

    @Test
    fun `no wallpaper component means no wallpaper package`() {
        assertNull(parseWallpaperPackage("mDefaultWallpaperComponent=ComponentInfo{com.android.systemui/.Image}\n"))
    }

    @Test
    fun `running packages are matched as whole tokens`() {
        val installed = parsePackageList(fixture("pm-list-packages.txt")).toSet()

        val running = parseRunningPackages(fixture("dumpsys-activity-processes.txt"), installed)

        assertEquals(
            names(
                "com.android.systemui",
                "com.sec.android.app.launcher",
                "com.samsung.android.honeyboard",
                "com.android.settings",
                "com.example.notes",
                "org.example.weather",
                "org.example.chat",
                "com.sec.imsservice",
            ).toSet(),
            running,
        )
    }

    @Test
    fun `a package whose name extends a running one is not running`() {
        val candidates = names("com.android.settings", "com.android.settings.intelligence").toSet()

        val running = parseRunningPackages("ProcessRecord{1 2:com.android.settings.intelligence/u0a1}", candidates)

        assertEquals(names("com.android.settings.intelligence").toSet(), running)
    }

    @Test
    fun `recent apps are the tasks the user can go back to, without the home app`() {
        assertEquals(
            names("com.example.notes", "org.example.chat", "net.example.reader").toSet(),
            parseRecentPackages(fixture("dumpsys-activity-recents.txt")),
        )
        assertEquals(emptySet(), parseRecentPackages("Can't find service: activity\n"))
    }

    @Test
    fun `foreground services are told from processes that are only bound to or kept`() {
        assertEquals(
            names("com.example.tunnel", "org.example.music", "net.example.recorder").toSet(),
            parseForegroundServicePackages(fixture("dumpsys-activity-processes-states.txt")),
        )
    }

    @Test
    fun `widget providers come from Widgets and hosts from Hosts`() {
        val widgets = parseWidgetPackages(fixture("dumpsys-appwidget.txt"))

        // net.example.reader offers a widget in Providers: but none is placed, so it is not in use.
        assertEquals(
            names("com.google.android.googlequicksearchbox", "com.example.notes.widget").toSet(),
            widgets.providers,
        )
        assertEquals(
            names("com.samsung.android.app.dressroom", "com.sec.android.app.launcher").toSet(),
            widgets.hosts,
        )
    }

    private fun names(vararg names: String): List<PackageName> = names.map(PackageName::known)

    @Test
    fun `crashes in native code are told apart from a restart by Burkan`() {
        val launcher = PackageName.known("com.google.android.apps.nexuslauncher")

        // Four ends: two crashes, a force-stop and an `am crash`.
        val crashes = parseNativeCrashes(fixture("exit-info-android-14.txt")).getValue(launcher)
        assertEquals(listOf("4567", "4923"), crashes.map { it.substringAfter("pid=").substringBefore(' ') }.sorted())
    }

    @Test
    fun `a crash Android hears of as a signal counts too, and each package has its own`() {
        val crashes = parseNativeCrashes(fixture("exit-info-android-17.txt"))

        assertEquals(1, crashes.getValue(ShellCommands.SystemUi).size)
        assertEquals(1, crashes.getValue(PackageName.known("com.google.android.apps.nexuslauncher")).size)
    }

    @Test
    fun `a process killed from outside has not crashed, and a phone that says nothing has no crashes`() {
        val killed = fixture("exit-info-android-17.txt").replace("status=6", "status=9").replace("reason=5", "reason=2")

        assertTrue(parseNativeCrashes(killed).values.all { it.isEmpty() })
        assertTrue(parseNativeCrashes("Bad activity command: exit-info").isEmpty())
    }
}
