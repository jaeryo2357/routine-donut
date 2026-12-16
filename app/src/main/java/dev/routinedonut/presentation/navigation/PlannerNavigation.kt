package dev.routinedonut.presentation.navigation

import java.time.LocalDate
import java.time.YearMonth

enum class Screen {
    Today,
    History,
    Detail,
    Editor,
    Settings,
}

data class PlannerNavigation(
    val settings: Boolean = false,
    val history: Boolean = false,
    val selected: LocalDate? = null,
    val detail: LocalDate? = null,
    val month: YearMonth? = null,
) {
    val stack
        get() = buildList {
            add(Screen.Today)
            if (settings) add(Screen.Settings)
            else if (history) {
                add(Screen.History)
                if (detail != null) add(Screen.Detail)
            }
        }

    fun select(date: LocalDate) =
        if (history) copy(detail = date, month = YearMonth.from(date)) else copy(selected = date)

    fun tab(showHistory: Boolean) =
        copy(
            settings = false,
            history = showHistory,
            selected = if (showHistory) selected else null,
            detail = null,
            month = if (history && showHistory && detail == null) null else month,
        )

    fun historyDate(today: LocalDate): LocalDate {
        val visible = month ?: YearMonth.from(today)
        return detail ?: if (visible == YearMonth.from(today)) today else visible.atDay(1)
    }

    fun changeMonth(target: YearMonth): PlannerNavigation {
        val day = detail?.dayOfMonth ?: return copy(month = target)
        return select(target.atDay(day.coerceAtMost(target.lengthOfMonth())))
    }

    fun back(split: Boolean = false) =
        if (settings) copy(settings = false)
        else if (detail != null && !split) copy(detail = null)
        else copy(history = false, detail = null)
}
