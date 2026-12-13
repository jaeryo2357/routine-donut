package dev.routinedonut.widget

import dev.routinedonut.domain.model.*
import java.time.LocalDateTime

class WidgetState(val day: List<Piece>, val now: LocalDateTime) {
    val doneCount = day.count { it.done }
    val active = day.filter { it.active(now) && !it.done }
    val next = day.firstOrNull { it.plan.at(it.origin) > now && !it.done }
    val title =
        when {
            active.isNotEmpty() -> active.first().plan.title
            next != null -> next.plan.title
            day.isEmpty() -> "일정 추가"
            doneCount == day.size -> "모두 완료"
            else -> "자유 시간"
        }
    val caption =
        when {
            next != null -> "다음 " + clock(next.from)
            day.isEmpty() -> "오늘 하루"
            doneCount == day.size -> "${day.size}개 완료"
            else -> "미완료 ${day.size-doneCount}개"
        }

    fun rows(limit: Int): List<Piece> {
        val live = day.filter { it.active(now) }.sortedBy { it.done }
        val future = day.filter { it.plan.at(it.origin) > now }
        val past = day.filter { it.finish <= now }.asReversed().sortedBy { it.done }
        return (live + future + past).take(limit).sortedBy { it.from }
    }
}

fun applyWidgetCheck(
    plans: List<Plan>,
    key: String,
    desired: Boolean,
    now: LocalDateTime,
): List<Plan> {
    val item = pieces(plans, now.toLocalDate()).find { it.key == key } ?: return plans
    if (item.done == desired || now < item.plan.at(item.origin)) return plans
    return plans.map { if (it.id == item.plan.id) it.toggle(item.origin, now) else it }
}
