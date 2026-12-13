package dev.routinedonut.notification

import dev.routinedonut.domain.model.*
import java.time.LocalDateTime

// Midnight splits the drawing only. A time edit invalidates outstanding actions.
internal val Piece.reminderId: String
    get() = "plan/$key/${plan.start}/${plan.end}"

internal fun Piece.timeSummary(): String {
    val endDay = if (plan.end < plan.start) "다음 날 " else ""
    return "${clock(plan.start)} – $endDay${clock(plan.end)} · ${durationText(plan.start, plan.end)}"
}

internal fun Piece.prompt(plans: List<Plan>, snoozed: Boolean): String {
    if (snoozed) return "다시 알려드려요. 지금 시작해 볼까요?"
    val today = plans.filter { it.occurs(origin) }
    val previous = today.filter { it.start < plan.start }.maxByOrNull { it.start }
    val later = today.any { it.start > plan.start }
    return when {
        previous == null && later -> "오늘의 첫 일정이에요. 가볍게 시작해 볼까요?"
        previous != null && !later -> "오늘의 마지막 일정이에요. 조금만 더 힘내요!"
        previous != null && origin in previous.completed -> "앞 일정도 마쳤네요. 이어서 시작해 볼까요?"
        else -> listOf("이제 시작할 시간이에요!", "슬슬 시작해 볼까요?", "준비되셨나요? 시작해 봐요!")
            .random()
    }
}

internal fun Piece.canSnooze(now: LocalDateTime) =
    !done && active(now) && now.plusMinutes(5) < finish

internal fun List<Plan>.activeReminder(id: String, now: LocalDateTime) =
    pieces(this, now.toLocalDate()).find { it.reminderId == id && !it.done && it.active(now) }

internal fun completeReminder(plans: List<Plan>, id: String, now: LocalDateTime): List<Plan> {
    val piece = plans.activeReminder(id, now) ?: return plans
    return plans.map { if (it.id == piece.plan.id) it.toggle(piece.origin, now) else it }
}
