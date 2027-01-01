package io.github.barqallayl.burkan.feature.apply.data

import io.github.barqallayl.burkan.feature.apply.model.StepKind

/** [step] counts from 1. [total] is null, and [share] 0, until the plan is made. */
data class RunCount(val step: Int, val total: Int?, val share: Float)

val ApplyRunState.Running.count: RunCount
    get() {
        val total = if (planned.isEmpty()) null else BEFORE_THE_PLAN + planned.size + 1
        val step = when (val phase = phase) {
            RunPhase.Connecting, RunPhase.ConnectingToShizuku -> 1
            RunPhase.Reading -> 2
            is RunPhase.Step -> BEFORE_THE_PLAN + placeOf(phase.kind) + 1
            RunPhase.Checking -> total ?: (BEFORE_THE_PLAN + 1)
        }
        val within = (phase as? RunPhase.Step)?.progress?.fraction ?: 0f
        return RunCount(step, total, share = if (total == null) 0f else (step - 1 + within) / total)
    }

internal fun ApplyRunState.Running.placeOf(step: StepKind): Int = planned.indexOf(step).coerceAtLeast(0)

/** Connecting, and reading the phone. */
internal const val BEFORE_THE_PLAN = 2
