package dev.routinedonut

import dev.routinedonut.domain.model.*
import dev.routinedonut.presentation.editor.Draft
import dev.routinedonut.presentation.home.earlyEditDraft
import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class EarlyCompletionTest {
    private val first = LocalDate.of(2026, 12, 13)
    private val plan = Plan("기타 연습", first, 1200, 1260, 0, days = setOf(7))

    @Test
    fun earlyTapTargetsTheSelectedRepeatUntilItsStart() {
        val date = first.plusWeeks(1)
        val row = pieces(listOf(plan), date).single()
        val start = plan.at(date)
        assertEquals(Draft(plan, date), row.earlyEditDraft(start.minusSeconds(1)))
        assertNull(row.earlyEditDraft(start))
        assertNull(row.earlyEditDraft(start.plusHours(2)))
    }

    @Test
    fun afterMidnightUsesThePreviousStart() {
        val night = plan.copy(start = 1380, end = 60)
        val next = first.plusDays(1)
        val row = pieces(listOf(night), next).single()
        assertEquals(Draft(night, first), row.earlyEditDraft(first.atTime(22, 0)))
        assertNull(row.earlyEditDraft(next.atTime(0, 15)))
    }
}
