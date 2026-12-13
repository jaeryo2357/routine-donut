package dev.routinedonut

import dev.routinedonut.presentation.navigation.*
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.*
import org.junit.Test

class PlannerNavigationTest {
    @Test
    fun detailAcrossYearReturnsToJanuary() {
        val dec = LocalDate.of(2026, 12, 31)
        val detail = PlannerNavigation().tab(true).select(dec).select(dec.plusDays(1))
        assertEquals(listOf(Screen.Today, Screen.History, Screen.Detail), detail.stack)
        assertEquals(YearMonth.of(2027, 1), detail.back().month)
        assertEquals(listOf(Screen.Today), detail.back().back().stack)
    }

    @Test
    fun reselectTabResetsTodayOrVisibleMonth() {
        val day = LocalDate.of(2026, 12, 12)
        val home = PlannerNavigation().select(day)
        assertNull(home.tab(false).selected)
        assertEquals(day, home.tab(true).back().selected)
        assertNull(home.tab(true).select(day).back().tab(true).month)
    }
}
