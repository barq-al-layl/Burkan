package io.github.barqallayl.burkan.feature.apply.data

import io.github.barqallayl.burkan.core.shell.FakeShellExecutor
import io.github.barqallayl.burkan.core.shell.ShellCommands
import io.github.barqallayl.burkan.core.shell.ShellError
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import org.junit.Test
import kotlin.test.assertEquals

class CrashWatchTest {

    private val launcher = FixtureDevice.Launcher
    private val parts = listOf(ShellCommands.SystemUi, launcher)
    private val shell = FakeShellExecutor()
    private val watch = CrashWatch(shell, parts)

    /** The launcher's crashes each time the phone is asked, the first before the run began. */
    private fun launcherCrashes(vararg counts: Int) = counts.forEach {
        shell.thenReply(ShellCommands.exitInfo(parts), stdout = exitInfo(ShellCommands.SystemUi to 0, launcher to it))
    }

    @Test
    fun `a phone where nothing crashes is asked once and not waited for`() = runTest {
        launcherCrashes(0)
        watch.begin()

        assertEquals(emptySet(), watch.crashing())
        assertEquals(0, currentTime)
    }

    @Test
    fun `a part that has crashed twice keeps crashing`() = runTest {
        launcherCrashes(0, 2)
        watch.begin()

        assertEquals(setOf(launcher), watch.crashing())
    }

    @Test
    fun `after one crash it goes on looking, and says so when there is a second`() = runTest {
        launcherCrashes(0, 1, 1, 2)
        watch.begin()

        assertEquals(setOf(launcher), watch.crashing())
        assertEquals(2_000, currentTime)
    }

    @Test
    fun `one crash and no more is let be`() = runTest {
        launcherCrashes(0, 1)
        watch.begin()

        assertEquals(emptySet(), watch.crashing())
        assertEquals(4_000, currentTime)
    }

    @Test
    fun `crashes from before the run are not the run's`() = runTest {
        launcherCrashes(3)
        watch.begin()

        assertEquals(emptySet(), watch.crashing())
    }

    @Test
    fun `where a part has not come up, it looks for longer though nothing has crashed yet`() = runTest {
        launcherCrashes(0, 0, 0, 2)
        watch.begin()

        assertEquals(setOf(launcher), watch.crashing(suspicious = true))
    }

    @Test
    fun `a phone that cannot be asked, before the run or after, is not said to crash`() = runTest {
        assertEquals(emptySet(), watch.crashing(), "never begun")

        shell.fail(ShellCommands.exitInfo(parts), ShellError.TimedOut)
        watch.begin()
        launcherCrashes(2)
        assertEquals(emptySet(), watch.crashing(suspicious = true))
    }
}
