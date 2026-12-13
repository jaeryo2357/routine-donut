package dev.routinedonut.domain.model

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import kotlin.math.roundToInt

data class DayRecord(val date: LocalDate, val due: Int, val done: Int, val upcoming: Int) {
    val fraction
        get() = if (due == 0) 0f else done.toFloat() / due
}

class MonthRecord(month: YearMonth, now: LocalDateTime, plans: List<Plan>) {
    // Count an occurrence once on its start date, even if it runs past midnight.
    val days =
        (1..month.lengthOfMonth()).map { number ->
            val date = month.atDay(number)
            var due = 0
            var done = 0
            var upcoming = 0
            for (plan in plans) {
                if (!plan.occurs(date)) continue
                if (plan.at(date) > now) {
                    upcoming++
                    continue
                }
                due++
                if (date in plan.completed) done++
            }
            DayRecord(date, due, done, upcoming)
        }
    val offset = days.first().date.dayOfWeek.value % 7
    val upcoming = days.sumOf { it.upcoming }
    val due = days.sumOf { it.due }
    val done = days.sumOf { it.done }
    val percent = if (due == 0) null else (done * 100.0 / due).roundToInt()
}
