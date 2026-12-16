package dev.routinedonut

import dev.routinedonut.presentation.home.swipeTarget
import dev.routinedonut.presentation.navigation.*
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.*
import org.junit.Test

class PlannerNavigationTest {
    @Test
    fun shortDragsLeaveTheDateUnchanged() {
        val today = LocalDate.of(2026, 12, 31)
        assertNull(today.swipeTarget(47f, 48f))
        assertNull(today.swipeTarget(-47f, 48f))
    }

    @Test
    fun swipeAdvancesOnlyOneDayAndReversesAcrossNewYear() {
        val dec = LocalDate.of(2026, 12, 31)
        val jan = LocalDate.of(2027, 1, 1)
        assertEquals(jan, dec.swipeTarget(-300f, 48f))
        assertEquals(dec, jan.swipeTarget(48f, 48f))
    }

    @Test
    fun splitHistoryUsesTodayOrFirstOfAnotherMonth() {
        val today = LocalDate.of(2026, 12, 16)
        val history = PlannerNavigation().tab(true)
        assertEquals(today, history.historyDate(today))
        val january = history.changeMonth(YearMonth.of(2027, 1))
        assertEquals(LocalDate.of(2027, 1, 1), january.historyDate(today))
        assertNull(january.detail)
    }

    @Test
    fun changingMonthKeepsSelectedDayWithinBounds() {
        val january = PlannerNavigation().tab(true).select(LocalDate.of(2028, 1, 31))
        val february = january.changeMonth(YearMonth.of(2028, 2))
        assertEquals(LocalDate.of(2028, 2, 29), february.detail)
        assertEquals(YearMonth.of(2028, 2), february.month)
    }

    @Test
    fun splitBackReturnsToThePreviouslyViewedDayInOneStep() {
        val home = LocalDate.of(2026, 12, 16)
        val history = PlannerNavigation().select(home).tab(true).select(home.plusDays(3))
        val back = history.back(split = true)
        assertEquals(listOf(Screen.Today), back.stack)
        assertEquals(home, back.selected)
        assertNull(back.detail)
        assertEquals(Screen.History, history.back().stack.last())
    }

    @Test
    fun settingsIsATopLevelTab() {
        val settings = PlannerNavigation(settings = true)
        assertEquals(listOf(Screen.Today, Screen.Settings), settings.stack)
        assertEquals(listOf(Screen.Today), settings.back().stack)
        assertEquals(listOf(Screen.Today, Screen.History), settings.tab(true).stack)
    }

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
