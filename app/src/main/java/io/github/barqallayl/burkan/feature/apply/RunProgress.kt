package io.github.barqallayl.burkan.feature.apply

import androidx.core.app.NotificationCompat
import io.github.barqallayl.burkan.feature.apply.data.ApplyRunState
import io.github.barqallayl.burkan.feature.apply.data.RunPhase

/**
 * The run's progress for its notification: a segment for each planned step and one for the check at the end, filled
 * to the steps finished and the share of the one under way that is done. Android 16 and newer draw the segments; older
 * versions draw one bar over the same units. Until the plan is made, while connecting and reading the phone, how
 * long the run will be is not known, and the bar only says that work is under way. The colours are the system's.
 */
internal fun runProgress(run: ApplyRunState.Running): NotificationCompat.ProgressStyle {
    val style = NotificationCompat.ProgressStyle()
    if (run.planned.isEmpty()) return style.setProgressIndeterminate(true)
    repeat(run.planned.size + 1) { style.addProgressSegment(NotificationCompat.ProgressStyle.Segment(SEGMENT)) }
    val finished = when (val phase = run.phase) {
        is RunPhase.Step -> {
            val index = run.planned.indexOf(phase.kind).coerceAtLeast(0)
            index * SEGMENT + ((phase.progress?.fraction ?: 0f) * SEGMENT).toInt()
        }
        RunPhase.Checking -> run.planned.size * SEGMENT
        RunPhase.Connecting, RunPhase.ConnectingToShizuku, RunPhase.Reading -> 0
    }
    return style.setProgress(finished)
}

/** The length of each step's segment: fine enough for the share of a step over many apps. */
internal const val SEGMENT = 100
