package dev.routinedonut.presentation.navigation

import java.time.LocalDate
import java.time.YearMonth

enum class Screen {
    Today,
    History,
    Detail,
}

data class PlannerNavigation(
    val history: Boolean = false,
    val selected: LocalDate? = null,
    val detail: LocalDate? = null,
    val month: YearMonth? = null,
) {
    val stack
        get() = buildList {
            add(Screen.Today)
            if (history) {
                add(Screen.History)
                if (detail != null) add(Screen.Detail)
            }
        }

    fun select(date: LocalDate) =
        if (history) copy(detail = date, month = YearMonth.from(date)) else copy(selected = date)

    fun tab(showHistory: Boolean) =
        copy(
            history = showHistory,
            selected = if (showHistory) selected else null,
            detail = null,
            month = if (history && showHistory && detail == null) null else month,
        )

    fun back() = if (detail != null) copy(detail = null) else copy(history = false)
}
