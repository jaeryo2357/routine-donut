package dev.routinedonut

import dev.routinedonut.domain.model.Plan
import dev.routinedonut.presentation.editor.Draft
import dev.routinedonut.presentation.home.PlannerState
import dev.routinedonut.presentation.navigation.*
import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class PlannerTransitionTest {
    private val date = LocalDate.of(2026, 12, 13)
    private val draft = Draft(Plan("", date, 600, 660, 0))

    @Test
    fun addingFromTodayOrDetailPreservesTheUnderlyingStack() {
        val today = PlannerNavigation()
        val detail = today.tab(true).select(date)
        for (nav in listOf(today, detail)) {
            val state = PlannerState(nav, draft = draft)
            assertEquals(nav.stack + Screen.Editor, state.screens)
            assertTrue(Screen.Editor.slidesDownTo(nav.stack.last().name))
            assertEquals(nav.stack, state.copy(draft = null).screens)
        }
    }

    @Test
    fun resizingKeepsSelectionWithoutPushingAnotherDetailInSplitMode() {
        val nav = PlannerNavigation().tab(true).select(date)
        val day = PlannerState(nav)
        assertEquals(listOf(Screen.Today, Screen.History), day.visibleScreens(true))
        assertEquals(date, nav.historyDate(date.plusDays(1)))
        assertEquals(nav.stack, day.visibleScreens(false))
        assertEquals(
            listOf(Screen.Today, Screen.History, Screen.Editor),
            day.copy(draft = draft).visibleScreens(true),
        )
    }

    @Test
    fun onlyReturningToTheCalendarSlidesDetailDown() {
        assertTrue(Screen.Detail.slidesDownTo(Screen.History.name))
        assertFalse(Screen.Detail.slidesDownTo(Screen.Today.name))
        assertFalse(Screen.Detail.slidesDownTo(Screen.Settings.name))
        assertFalse(Screen.History.slidesDownTo(Screen.Today.name))
        assertFalse(Screen.Settings.slidesDownTo(Screen.Today.name))
    }
}
