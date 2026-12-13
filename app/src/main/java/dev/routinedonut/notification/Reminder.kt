package dev.routinedonut.notification

import dev.routinedonut.R
import dev.routinedonut.domain.model.*
import dev.routinedonut.presentation.ScheduleText
import java.time.LocalDateTime

// Midnight splits the drawing only. A time edit invalidates outstanding actions.
internal val Piece.reminderId: String
    get() = "plan/$key/${plan.start}/${plan.end}"

internal fun Piece.timeSummary(labels: ScheduleText): String =
    labels(
        if (plan.end < plan.start) R.string.notification_overnight else R.string.notification_time,
        labels.time(plan.start),
        labels.time(plan.end),
        labels.durationText(plan.start, plan.end),
    )

@androidx.annotation.StringRes
internal fun Piece.prompt(plans: List<Plan>, snoozed: Boolean): Int {
    if (snoozed) return R.string.prompt_snoozed
    val today = plans.filter { it.occurs(origin) }
    val previous = today.filter { it.start < plan.start }.maxByOrNull { it.start }
    val later = today.any { it.start > plan.start }
    return when {
        previous == null && later -> R.string.prompt_first
        previous != null && !later -> R.string.prompt_last
        previous != null && origin in previous.completed -> R.string.prompt_previous
        else -> listOf(R.string.prompt_start, R.string.prompt_ready, R.string.prompt_go).random()
    }
}

internal fun Piece.canSnooze(now: LocalDateTime, minutes: Int = 5) =
    !done && active(now) && now.plusMinutes(minutes.toLong()) < finish

internal fun List<Plan>.activeReminder(id: String, now: LocalDateTime) =
    pieces(this, now.toLocalDate()).find { it.reminderId == id && !it.done && it.active(now) }

internal fun completeReminder(plans: List<Plan>, id: String, now: LocalDateTime): List<Plan> {
    val piece = plans.activeReminder(id, now) ?: return plans
    return plans.map { if (it.id == piece.plan.id) it.toggle(piece.origin, now) else it }
}
