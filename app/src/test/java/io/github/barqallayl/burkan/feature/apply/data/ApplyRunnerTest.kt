package io.github.barqallayl.burkan.feature.apply.data

import arrow.core.getOrElse
import io.github.barqallayl.burkan.core.model.Renderer
import io.github.barqallayl.burkan.core.model.RendererStatus
import io.github.barqallayl.burkan.core.shell.FakeShellExecutor
import io.github.barqallayl.burkan.core.shell.PackageName
import io.github.barqallayl.burkan.core.shell.ReconnectingShellExecutor
import io.github.barqallayl.burkan.core.shell.SettingKey
import io.github.barqallayl.burkan.core.shell.ShellCommands
import io.github.barqallayl.burkan.core.shell.ShellError
import io.github.barqallayl.burkan.core.shell.ShellExecutor
import io.github.barqallayl.burkan.core.shell.Surfaces
import io.github.barqallayl.burkan.core.shell.fixture
import io.github.barqallayl.burkan.feature.apply.FakeCapturedSettingsStorage
import io.github.barqallayl.burkan.feature.apply.FakeDeviceSettings
import io.github.barqallayl.burkan.feature.apply.FakeSystemUiRestarts
import io.github.barqallayl.burkan.feature.apply.data.FixtureDevice.replyLikeFixtureDevice
import io.github.barqallayl.burkan.feature.apply.model.AppProgress
import io.github.barqallayl.burkan.feature.apply.model.ApplyError
import io.github.barqallayl.burkan.feature.apply.model.RestoredSetting
import io.github.barqallayl.burkan.feature.apply.model.StepKind
import io.github.barqallayl.burkan.feature.apply.model.StepRecord
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.test.fail
import kotlin.time.Duration.Companion.seconds

class ApplyRunnerTest {

    private val shell = FakeShellExecutor().apply {
        replyLikeFixtureDevice()
        reply(ShellCommands.gfxInfo(ShellCommands.SystemUi), stdout = fixture("gfxinfo-vulkan.txt"))
    }
    private val clock = TestClock()
    private val cooldown = SystemUiCooldown(FakeSystemUiRestarts(), clock)
    private val deviceSettings = FakeDeviceSettings()
    private val kept = FakeCapturedSettingsStorage()
    private val captured = CapturedSettings(kept, deviceSettings, clock)
    private val runner = runner(shell)
    private val records = mutableListOf<StepRecord>()

    /** What guards a phone whose Vulkan crashes is tried in `ApplyControllerTest`, with the way back it leads to. */
    private fun runner(shell: ShellExecutor, cooldown: SystemUiCooldown = this.cooldown) =
        ApplyRunner(shell, cooldown, captured, vulkanProbe = null, crashWatch = null)

    private val restoreLines = listOf(
        "settings put system accelerometer_rotation '1'",
        "settings get system accelerometer_rotation",
        "settings put secure enabled_accessibility_services '${FixtureDevice.ACCESSIBILITY}'",
        "settings get secure enabled_accessibility_services",
        "settings put secure edge_enable '1'",
        "settings get secure edge_enable",
    )

    @Test
    fun `a failed step stops the run and the settings are still restored`() = runTest {
        val plan = fullPlan()
        plan.steps.forEachIndexed { failing, step ->
            val shell = FakeShellExecutor().apply {
                replyLikeFixtureDevice()
                fail(step.commands.single(), ShellError.ConnectionLost)
            }
            val records = mutableListOf<StepRecord>()

            runner(shell).run(plan) { records += it }

            // Nothing after the restore: System UI is not restarted after a failure. The keyboard's restart reads
            // the default keyboard first.
            val ran = plan.steps.take(failing + 1).flatMap { ran ->
                listOfNotNull(DEFAULT_KEYBOARD.takeIf { ran.kind == StepKind.RestartKeyboard }) +
                    ran.commands.map { it.line }
            }
            assertEquals(ran + restoreLines, shell.lines, "failing at step $failing")
            assertEquals(StepRecord(step.kind, ShellError.ConnectionLost), records[failing])
            assertEquals(plan.restore.map { StepRecord(it.kind) }, records.drop(failing + 1))
        }
    }

    @Test
    fun `a non-zero exit fails the step`() = runTest {
        shell.reply(ShellCommands.crash(FixtureDevice.Keyboard), stderr = "Unknown package\n", exitCode = 1)

        runner.run(LightApplyPlan.create(openGlEverywhere)) { records += it }

        assertEquals(
            listOf(
                StepRecord(StepKind.SetRenderer),
                StepRecord(StepKind.RestartLauncher),
                StepRecord(StepKind.RestartKeyboard, ApplyError.CommandFailed(1, "Unknown package\n")),
            ),
            records,
        )
        assertTrue("am crash \"\$(pidof -s com.android.systemui || echo com.android.systemui)\"" !in shell.lines)
    }

    @Test
    fun `System UI is restarted after the restore, then asked until it answers on Vulkan`() = runTest {
        val systemUi = ShellCommands.gfxInfo(ShellCommands.SystemUi)
        shell.reply(systemUi, stdout = fixture("gfxinfo-opengl.txt"))
        shell.thenReply(systemUi, stdout = "")
        shell.thenReply(systemUi, stdout = fixture("gfxinfo-vulkan.txt"))

        runner.run(fullPlan()) { records += it }

        assertEquals(
            restoreLines + listOf(
                "am crash \"\$(pidof -s com.android.systemui || echo com.android.systemui)\"",
                "dumpsys gfxinfo com.android.systemui",
                "dumpsys gfxinfo com.android.systemui",
                "dumpsys gfxinfo com.android.systemui",
            ),
            shell.lines.takeLast(restoreLines.size + 4),
        )
        assertEquals(StepRecord(StepKind.RestartSystemUi), records.last())
        // A second for the keyboard to settle, and a second before each check of System UI.
        assertEquals(4_000, currentTime)
    }

    @Test
    fun `a keyboard restart that changes the default keyboard puts it back`() = runTest {
        val default = ShellCommands.getSetting(SettingKey.DefaultInputMethod)
        shell.reply(default, stdout = "$HONEYBOARD\n")
        shell.thenReply(default, stdout = "$OTHER_KEYBOARD\n")
        shell.thenReply(default, stdout = "$HONEYBOARD\n")

        runner.run(keyboardOnly) { records += it }

        assertEquals(listOf(StepRecord(StepKind.RestartKeyboard)), records)
        assertEquals("ime set '$HONEYBOARD'", shell.lines[3])
        assertTrue(shell.lines.none { it.startsWith("settings put") })
    }

    @Test
    fun `when ime set does not take, the setting is written instead`() = runTest {
        val default = ShellCommands.getSetting(SettingKey.DefaultInputMethod)
        shell.reply(default, stdout = "$HONEYBOARD\n")
        shell.thenReply(default, stdout = "$OTHER_KEYBOARD\n")
        shell.thenReply(default, stdout = "$OTHER_KEYBOARD\n")
        shell.thenReply(default, stdout = "$HONEYBOARD\n")

        runner.run(keyboardOnly) { records += it }

        assertEquals(listOf(StepRecord(StepKind.RestartKeyboard)), records)
        assertEquals("settings put secure default_input_method '$HONEYBOARD'", shell.lines[5])
    }

    @Test
    fun `a default keyboard that cannot be put back fails the step`() = runTest {
        val default = ShellCommands.getSetting(SettingKey.DefaultInputMethod)
        shell.reply(default, stdout = "$HONEYBOARD\n")
        shell.thenReply(default, stdout = "$OTHER_KEYBOARD\n")

        runner.run(keyboardOnly) { records += it }

        assertEquals(listOf(StepRecord(StepKind.RestartKeyboard, ApplyError.KeyboardNotRestored)), records)
    }

    @Test
    fun `System UI that never comes back on Vulkan fails the step`() = runTest {
        shell.reply(ShellCommands.gfxInfo(ShellCommands.SystemUi), stdout = fixture("gfxinfo-opengl.txt"))

        runner.run(systemUiOnly) { records += it }

        assertEquals(listOf(StepRecord(StepKind.RestartSystemUi, ApplyError.SystemUiNotOnVulkan)), records)
        assertEquals(15, shell.lines.count { it == "dumpsys gfxinfo com.android.systemui" })
    }

    @Test
    fun `System UI is never restarted twice within a minute`() = runTest {
        runner.run(systemUiOnly) { records += it }
        clock.advance(59.seconds)
        runner.run(systemUiOnly) { records += it }
        clock.advance(2.seconds)
        runner.run(systemUiOnly) { records += it }

        assertEquals(
            listOf(
                StepRecord(StepKind.RestartSystemUi),
                StepRecord(StepKind.RestartSystemUi, ApplyError.SystemUiRestartedRecently),
                StepRecord(StepKind.RestartSystemUi),
            ),
            records,
        )
        assertEquals(
            2,
            shell.lines.count { it == "am crash \"\$(pidof -s com.android.systemui || echo com.android.systemui)\"" },
        )
    }

    @Test
    fun `a connection dropped at any step is picked up again, and only harmless commands are sent twice`() =
        runTest {
            val plan = LightApplyPlan.create(openGlEverywhere)
            val commands = plan.steps.map { it.commands.single() } + ShellCommands.crash(ShellCommands.SystemUi) +
                ShellCommands.gfxInfo(ShellCommands.SystemUi)
            commands.forEach { dropped ->
                val shell = FakeShellExecutor().apply {
                    reply(ShellCommands.gfxInfo(ShellCommands.SystemUi), stdout = fixture("gfxinfo-vulkan.txt"))
                    failOnce(dropped, ShellError.ConnectionLost)
                }
                var reconnects = 0
                val reconnecting = ReconnectingShellExecutor(shell) {
                    reconnects++
                    true
                }
                val records = mutableListOf<StepRecord>()

                runner(reconnecting, SystemUiCooldown(FakeSystemUiRestarts(), clock)).run(plan) {
                    records += it
                }

                val keyboard = ShellCommands.crash(FixtureDevice.Keyboard)
                if (dropped == keyboard) {
                    // Whether the keyboard restarted is unknown, and crashing it again is not harmless: the run stops.
                    assertEquals(StepRecord(StepKind.RestartKeyboard, ShellError.ConnectionLost), records.last())
                    assertEquals(0, reconnects, "nothing was sent after it")
                } else {
                    assertEquals(1, reconnects, "dropped at ${dropped.line}")
                    assertTrue(records.all { it.failure == null }, "dropped at ${dropped.line}: $records")
                    assertEquals(
                        if (dropped.repeatable) 2 else 1,
                        shell.lines.count { it == dropped.line },
                        "dropped at ${dropped.line}",
                    )
                }
            }
        }

    @Test
    fun `a step sent in batches says how far it has got after each`() = runTest {
        val progress = mutableListOf<AppProgress>()

        runner.run(
            batchedStop,
            onProgress = { kind, done ->
                assertEquals(StepKind.StopApps(60), kind)
                progress += done
            },
        ) { records += it }

        assertEquals(listOf(0, 25, 50, 60).map { AppProgress(it, 60) }, progress)
        assertEquals(batchedStop.steps.single().commands.map { it.line }, shell.lines)
        assertEquals(listOf(StepRecord(StepKind.StopApps(60))), records)
    }

    @Test
    fun `a failing batch fails its step and sends none after it`() = runTest {
        val second = batchedStop.steps.single().commands[1]
        shell.reply(second, exitCode = 1, stderr = "broken")

        runner.run(batchedStop) { records += it }

        assertEquals(batchedStop.steps.single().commands.take(2).map { it.line }, shell.lines)
        assertEquals(listOf(StepRecord(StepKind.StopApps(60), ApplyError.CommandFailed(1, "broken"))), records)
    }

    @Test
    fun `a run cancelled during a batch sends no further batch`() = runTest {
        val first = batchedStop.steps.single().commands.first()
        shell.beforeEach = { if (it == first) awaitCancellation() }

        val run = launch { runner.run(batchedStop) { records += it } }
        runCurrent()
        run.cancel()
        run.join()

        assertEquals(listOf(first.line), shell.lines)
    }

    @Test
    fun `a step of one batch says nothing of how far it has got`() = runTest {
        val few = List(3) { PackageName.known("org.example.app$it") }
        val step = appsStep(StepKind.StopApps(3), few) { batch, _ -> ShellCommands.stopAll(batch) }
        val plan = ApplyPlan(steps = listOf(step))
        var reported = false

        runner.run(plan, onProgress = { _, _ -> reported = true }) { records += it }

        assertEquals(false, reported, "one command has nothing to show between start and end")
    }

    @Test
    fun `cancelling a run still restores the settings, then cancels`() = runTest {
        val plan = fullPlan()
        val stopAll = plan.steps.single { it.kind is StepKind.StopApps }.commands.single()
        shell.beforeEach = { if (it == stopAll) awaitCancellation() }

        val run = launch { runner.run(plan) { records += it } }
        runCurrent()
        run.cancel()
        run.join()

        assertTrue(run.isCancelled)
        assertEquals(restoreLines, shell.lines.takeLast(restoreLines.size))
        assertEquals(plan.restore.map { StepRecord(it.kind) }, records.drop(1))
    }

    @Test
    fun `a restore that does not read back is retried after a pause`() = runTest {
        val get = ShellCommands.getSetting(SettingKey.AutoRotation)
        shell.reply(get, stdout = "0\n")
        shell.beforeEach = { command ->
            // The second read-back sees the value.
            if (command == get && shell.commands.count { it == get } == 2) shell.reply(get, stdout = "1\n")
        }

        runner.run(restoreOnly(RestoredSetting.AutoRotation to "1")) { records += it }

        assertEquals(listOf(StepRecord(StepKind.RestoreSetting(RestoredSetting.AutoRotation))), records)
        assertEquals(2, shell.lines.count { it == "settings put system accelerometer_rotation '1'" })
        assertEquals(1_000, currentTime)
    }

    @Test
    fun `a restore that never reads back fails after three attempts`() = runTest {
        shell.reply(ShellCommands.getSetting(SettingKey.AutoRotation), stdout = "0\n")

        runner.run(restoreOnly(RestoredSetting.AutoRotation to "1")) { records += it }

        val failure = ApplyError.SettingNotRestored(RestoredSetting.AutoRotation)
        assertEquals(listOf(StepRecord(StepKind.RestoreSetting(RestoredSetting.AutoRotation), failure)), records)
        assertEquals(3, shell.lines.count { it.startsWith("settings put") })
        assertEquals(2_000, currentTime)
    }

    @Test
    fun `a setting the shell cannot write is written by the app itself, and the other restores go on`() = runTest {
        shell.fail(ShellCommands.putSetting(SettingKey.AutoRotation, "1"), ShellError.NotConnected)

        runner.run(restoreOnly(RestoredSetting.AutoRotation to "1", RestoredSetting.EdgeEnabled to "1")) {
            records += it
        }

        assertEquals(listOf(SettingKey.AutoRotation to "1"), deviceSettings.written)
        assertEquals(
            listOf(
                StepRecord(StepKind.RestoreSetting(RestoredSetting.AutoRotation)),
                StepRecord(StepKind.RestoreSetting(RestoredSetting.EdgeEnabled)),
            ),
            records,
        )
        assertEquals("settings put secure edge_enable '1'", shell.lines[1], "the next one tries the shell again")
        assertEquals(emptyMap(), kept.kept)
    }

    @Test
    fun `a read-back the shell cannot make is settled by the app writing the value`() = runTest {
        shell.fail(ShellCommands.getSetting(SettingKey.AutoRotation), ShellError.ConnectionLost)

        runner.run(restoreOnly(RestoredSetting.AutoRotation to "1")) { records += it }

        assertEquals(listOf(SettingKey.AutoRotation to "1"), deviceSettings.written)
        assertEquals(listOf(StepRecord(StepKind.RestoreSetting(RestoredSetting.AutoRotation))), records)
    }

    @Test
    fun `a setting neither the shell nor the app can write fails its step, and stays kept for later`() = runTest {
        shell.fail(ShellCommands.putSetting(SettingKey.AutoRotation, "1"), ShellError.TimedOut)
        deviceSettings.refuses = true

        runner.run(restoreOnly(RestoredSetting.AutoRotation to "1", RestoredSetting.EdgeEnabled to "1")) {
            records += it
        }

        assertEquals(
            listOf(
                StepRecord(StepKind.RestoreSetting(RestoredSetting.AutoRotation), ShellError.TimedOut),
                StepRecord(StepKind.RestoreSetting(RestoredSetting.EdgeEnabled)),
            ),
            records,
        )
        assertEquals(mapOf(RestoredSetting.AutoRotation to "1", RestoredSetting.EdgeEnabled to "1"), kept.kept)
    }

    @Test
    fun `what a full apply has to put back is kept from before its first step until it is back`() = runTest {
        val plan = fullPlan()
        var keptAtFirstCommand: Map<RestoredSetting, String>? = null
        shell.beforeEach = { if (keptAtFirstCommand == null) keptAtFirstCommand = kept.kept }

        runner.run(plan) { records += it }

        assertEquals(
            mapOf(
                RestoredSetting.AutoRotation to "1",
                RestoredSetting.AccessibilityServices to FixtureDevice.ACCESSIBILITY,
                RestoredSetting.EdgeEnabled to "1",
            ),
            keptAtFirstCommand,
        )
        assertEquals(emptyMap(), kept.kept)
    }

    @Test
    fun `a full apply whose settings cannot be kept sends nothing and fails its first step`() = runTest {
        val plan = fullPlan()
        kept.failWrites = true

        runner.run(plan) { records += it }

        assertEquals(emptyList(), shell.lines, "nothing changed, so nothing to put back either")
        assertEquals(listOf(StepRecord(plan.steps.first().kind, ApplyError.SettingsNotKept)), records)
    }

    @Test
    fun `a run with nothing to keep goes ahead whether or not anything could be kept`() = runTest {
        kept.failWrites = true

        runner.run(keyboardOnly) { records += it }

        assertEquals(listOf(StepRecord(StepKind.RestartKeyboard)), records)
    }

    @Test
    fun `a run cancelled part way lets go of what it kept once the settings are back`() = runTest {
        val plan = fullPlan()
        val stopAll = plan.steps.single { it.kind is StepKind.StopApps }.commands.single()
        shell.beforeEach = { if (it == stopAll) awaitCancellation() }

        val run = launch { runner.run(plan) { records += it } }
        runCurrent()
        assertEquals(3, kept.kept.size, "kept while the apps are being stopped")
        run.cancel()
        run.join()

        assertEquals(emptyMap(), kept.kept)
    }

    private suspend fun fullPlan(): ApplyPlan {
        val inputs = ApplyInputsReader(shell, captured).readFull().getOrElse { fail("read failed: $it") }
        shell.commands.clear()
        return FullApplyPlan.create(
            inputs = inputs,
            userExclusions = setOf(PackageName.known("com.example.notes")),
            self = FixtureDevice.Self,
            before = openGlEverywhere,
        )
    }

    private val openGlEverywhere = Surfaces(
        status = RendererStatus(Renderer.OpenGL, Renderer.OpenGL, Renderer.OpenGL, Renderer.OpenGL),
        launcher = FixtureDevice.Launcher,
        keyboard = FixtureDevice.Keyboard,
    )

    /** Sixty apps to stop: two batches of 25 and one of 10. */
    private val batchedStop = ApplyPlan(
        steps = listOf(
            appsStep(StepKind.StopApps(60), List(60) { PackageName.known("org.example.app$it") }) { batch, _ ->
                ShellCommands.stopAll(batch)
            },
        ),
    )

    private val systemUiOnly = ApplyPlan(steps = emptyList(), restartSystemUi = true)

    private val keyboardOnly = ApplyPlan(
        steps = listOf(ApplyStep.Run(StepKind.RestartKeyboard, ShellCommands.crash(FixtureDevice.Keyboard))),
    )

    private fun restoreOnly(vararg values: Pair<RestoredSetting, String>): ApplyPlan = ApplyPlan(
        steps = emptyList(),
        restore = values.map { (setting, value) -> ApplyStep.RestoreSetting(setting, value) },
    )

    private companion object {
        const val DEFAULT_KEYBOARD = "settings get secure default_input_method"
        const val HONEYBOARD = "com.samsung.android.honeyboard/.service.HoneyBoardService"
        const val OTHER_KEYBOARD = "com.example.keyboard/.Ime"
    }

    @Test
    fun `going back, System UI is asked until it answers on OpenGL`() = runTest {
        shell.reply(ShellCommands.gfxInfo(ShellCommands.SystemUi), stdout = fixture("gfxinfo-vulkan.txt"))
        shell.thenReply(ShellCommands.gfxInfo(ShellCommands.SystemUi), stdout = fixture("gfxinfo-opengl.txt"))

        runner.run(systemUiOnly.copy(target = Renderer.OpenGL)) { records += it }

        assertEquals(listOf(StepRecord(StepKind.RestartSystemUi)), records)
    }

    @Test
    fun `going back, System UI that stays on Vulkan fails the step`() = runTest {
        shell.reply(ShellCommands.gfxInfo(ShellCommands.SystemUi), stdout = fixture("gfxinfo-vulkan.txt"))

        runner.run(systemUiOnly.copy(target = Renderer.OpenGL)) { records += it }

        assertEquals(listOf(StepRecord(StepKind.RestartSystemUi, ApplyError.SystemUiStillOnVulkan)), records)
    }
}
