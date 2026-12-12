package dev.routinedonut

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import kotlin.math.roundToInt

fun canOpenHistory(target: LocalDate, today: LocalDate): Boolean =
    target <= YearMonth.from(today).atEndOfMonth()

data class DayRecord(val date: LocalDate, val due: Int, val done: Int) {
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
            for (plan in plans) {
                if (!plan.occurs(date) || plan.at(date) > now) continue
                due++
                if (date in plan.completed) done++
            }
            DayRecord(date, due, done)
        }
    val offset = days.first().date.dayOfWeek.value % 7
    val due = days.sumOf { it.due }
    val done = days.sumOf { it.done }
    val percent = if (due == 0) null else (done * 100.0 / due).roundToInt()
}
