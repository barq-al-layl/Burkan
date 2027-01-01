package io.github.barqallayl.burkan.feature.status.ui

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.dp
import io.github.barqallayl.burkan.RoborazziTestApplication
import io.github.barqallayl.burkan.designsystem.component.LocalAnimationsRemoved
import io.github.barqallayl.burkan.designsystem.preview.BurkanPreviewTheme
import io.github.barqallayl.burkan.feature.apply.data.ApplyRunState
import io.github.barqallayl.burkan.feature.apply.data.RunPhase
import io.github.barqallayl.burkan.feature.apply.model.ApplyKind
import io.github.barqallayl.burkan.feature.apply.model.RunTrigger
import io.github.barqallayl.burkan.feature.apply.model.StepKind
import io.github.barqallayl.burkan.feature.log.model.RunLogEntry
import io.github.barqallayl.burkan.feature.log.model.RunResult
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = RoborazziTestApplication::class)
class HomeHeroTest {

    @get:Rule
    val rule = createComposeRule()

    private val plan = listOf(StepKind.SetRenderer, StepKind.RestartLauncher, StepKind.RestartKeyboard)
    private var state by mutableStateOf(HomeState())
    private var still by mutableStateOf(false)

    private fun running(phase: RunPhase) = HomeState(
        run = ApplyRunState.Running(ApplyKind.Light, RunTrigger.Manual, phase, plan),
        runSteps = listOf(phase),
    )

    private fun ended(result: RunResult) = HomeState(
        runSteps = listOf(RunPhase.Checking),
        finishedRun = RunLogEntry(
            startedAt = Instant.parse("2026-12-27T10:00:00Z"),
            trigger = RunTrigger.Manual,
            kind = ApplyKind.Light,
            result = result,
            duration = 6.seconds,
            steps = emptyList(),
        ),
    )

    private fun show(first: HomeState) {
        state = first
        rule.mainClock.autoAdvance = false
        rule.setContent {
            BurkanPreviewTheme {
                CompositionLocalProvider(LocalAnimationsRemoved provides still) {
                    HomeHero(state, size = 184.dp)
                }
            }
        }
        frames(2)
    }

    private fun frames(count: Int) = repeat(count) {
        rule.mainClock.advanceTimeByFrame()
        rule.waitForIdle()
    }

    private fun ring(): Float? = rule
        .onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo))
        .fetchSemanticsNodes()
        .firstOrNull()
        ?.config
        ?.get<ProgressBarRangeInfo>(SemanticsProperties.ProgressBarRangeInfo)
        ?.current

    private fun ringOver(count: Int): List<Float> = buildList {
        repeat(count) {
            frames(1)
            ring()?.let(::add)
        }
    }

    @Test
    fun `with no run there is no ring, and one comes with the run and fills with it`() {
        show(HomeState())
        assertNull(ring())

        state = running(RunPhase.Step(StepKind.SetRenderer))
        frames(60)
        assertEquals(2f / 6, assertNotNull(ring()), absoluteTolerance = 0.01f)

        state = running(RunPhase.Checking)
        frames(60)
        assertEquals(5f / 6, assertNotNull(ring()), absoluteTolerance = 0.01f)
    }

    @Test
    fun `opened during a run, it shows how far the run is at once`() {
        show(running(RunPhase.Step(StepKind.RestartKeyboard)))

        assertEquals(4f / 6, assertNotNull(ring()), absoluteTolerance = 0.01f)
    }

    @Test
    fun `removing motion keeps exact progress and enabling it again never replays success`() {
        show(running(RunPhase.Step(StepKind.SetRenderer)))
        still = true
        state = running(RunPhase.Checking)
        frames(3)
        assertEquals(5f / 6, assertNotNull(ring()), absoluteTolerance = 0.01f)
        state = ended(RunResult.Succeeded)
        frames(4)
        assertNull(ring())
        still = false
        assertTrue(ringOver(30).isEmpty())
    }

    @Test
    fun `a run that went as it should closes the ring, and then it is gone`() {
        show(running(RunPhase.Checking))

        // The run ends a moment before its result is known.
        state = HomeState(runSteps = listOf(RunPhase.Checking))
        frames(3)
        assertEquals(5f / 6, assertNotNull(ring()), absoluteTolerance = 0.01f)
        state = ended(RunResult.Succeeded)
        val path = ringOver(150)

        assertEquals(1f, path.last(), absoluteTolerance = 0.01f)
        assertTrue(path.zipWithNext().all { (a, b) -> b >= a }, "only ever fuller: $path")
        assertNull(ring())
    }

    @Test
    fun `a run that failed or was stopped leaves the ring as it was`() {
        show(running(RunPhase.Step(StepKind.RestartKeyboard)))

        state = ended(RunResult.Failed)
        val path = ringOver(150)

        assertTrue(path.all { it < 0.7f }, "never fuller: $path")
        assertNull(ring())
    }

    @Test
    fun `a postponed run settles without closing the ring`() {
        show(running(RunPhase.Step(StepKind.RestartKeyboard)))
        state = ended(RunResult.Postponed)
        val path = ringOver(150)
        assertTrue(path.all { it < 0.7f })
        assertNull(ring())
    }

    @Test
    fun `a run whose result never comes does not hold the ring for good`() {
        show(running(RunPhase.Checking))

        state = HomeState(runSteps = listOf(RunPhase.Checking))
        ringOver(260)

        assertNull(ring())
    }
}
