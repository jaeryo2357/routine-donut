package dev.routinedonut

import dev.routinedonut.domain.model.Plan
import dev.routinedonut.domain.usecase.editPlan
import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class EditPlanTest {
    private val monday = LocalDate.of(2026, 12, 7)
    private val plan = Plan("walk", monday, 60, 80, 1, setOf(1))
    private val checked = plan.copy(completed = setOf(monday))

    @Test
    fun editDuringWidgetCheck() {
        val saved = editPlan(listOf(checked), plan.id, plan.copy(title = "run"), null)
        assertEquals(checked.copy(title = "run"), saved.single())
    }

    @Test
    fun detachCompletedOccurrence() {
        val (series, detached) = editPlan(listOf(checked), plan.id, plan, monday)
        assertFalse(series.occurs(monday))
        assertTrue(series.occurs(monday.plusWeeks(1)))
        assertNotEquals(series.id, detached.id)
        assertEquals(setOf(monday), detached.completed)
        assertTrue(detached.days.isEmpty())
    }

    @Test
    fun skipOneOccurrence() {
        val saved = editPlan(listOf(plan), plan.id, null, monday).single()
        assertEquals(plan.copy(except = setOf(monday)), saved)
    }
}
