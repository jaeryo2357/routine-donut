package dev.routinedonut.presentation

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalResources
import dev.routinedonut.R
import dev.routinedonut.domain.model.DAY
import dev.routinedonut.domain.model.Plan
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable internal fun scheduleText() = ScheduleText(LocalResources.current::getString)

// Shared by Compose, notifications and RemoteViews. The schedule model stays resource independent.
internal class ScheduleText(private val lookup: (Int) -> String) {
    operator fun invoke(@StringRes id: Int, vararg args: Any): String {
        val template = lookup(id)
        return if (args.isEmpty()) template else template.format(Locale.KOREAN, *args)
    }

    fun dateLabel(date: LocalDate, @StringRes pattern: Int = R.string.date_short): String =
        date.format(DateTimeFormatter.ofPattern(lookup(pattern), Locale.KOREAN))

    fun dayTitle(date: LocalDate, today: LocalDate, history: Boolean): String {
        if (!history && date == today) return lookup(R.string.today)
        return dateLabel(date, if (history) R.string.date_full else R.string.date_day)
    }

    fun durationText(start: Int, end: Int): String {
        val duration = (end - start).mod(DAY)
        val hours = duration / 60
        val minutes = duration % 60
        return when {
            duration == 0 -> ""
            hours == 0 -> invoke(R.string.duration_minutes, minutes)
            minutes == 0 -> invoke(R.string.duration_hours, hours)
            else -> invoke(R.string.duration_both, hours, minutes)
        }
    }

    fun repeatLabel(plan: Plan): String {
        val days =
            when (plan.days) {
                (1..7).toSet() ->
                    if (plan.everyOtherWeek) lookup(R.string.repeat_all_days)
                    else return lookup(R.string.repeat_daily)
                (1..5).toSet() -> lookup(R.string.repeat_weekdays)
                setOf(6, 7) -> lookup(R.string.repeat_weekend)
                else ->
                    lookup(R.string.weekdays_monday)
                        .filterIndexed { i, _ -> i + 1 in plan.days }
                        .toList()
                        .joinToString("·")
            }
        return invoke(
            if (plan.everyOtherWeek) R.string.biweekly_days else R.string.weekly_days,
            days,
        )
    }
}
