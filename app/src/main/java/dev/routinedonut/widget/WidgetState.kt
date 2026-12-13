package dev.routinedonut.widget

import dev.routinedonut.R
import dev.routinedonut.domain.model.*
import dev.routinedonut.presentation.ScheduleText
import java.time.LocalDateTime

class WidgetState(val day: List<Piece>, val now: LocalDateTime) {
    val doneCount = day.count { it.done }
    val active = day.filter { it.active(now) && !it.done }
    val next = day.firstOrNull { it.plan.at(it.origin) > now && !it.done }

    internal fun title(labels: ScheduleText): String =
        when {
            active.isNotEmpty() -> active.first().plan.title
            next != null -> next.plan.title
            day.isEmpty() -> labels(R.string.add_plan)
            doneCount == day.size -> labels(R.string.widget_finished)
            else -> labels(R.string.free_time)
        }

    internal fun caption(labels: ScheduleText): String =
        when {
            next != null -> labels(R.string.next_at, labels.time(next.from))
            day.isEmpty() -> labels(R.string.widget_day)
            doneCount == day.size -> labels(R.string.done_count, day.size)
            else -> labels(R.string.widget_unfinished, day.size - doneCount)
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
