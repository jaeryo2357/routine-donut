package dev.routinedonut

import dev.routinedonut.domain.model.*
import dev.routinedonut.widget.*
import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class WidgetStateTest {
    private val d = LocalDate.of(2026, 12, 13)
    private val now = d.atTime(20, 24)
    private val plan = Plan("기타", d, 1200, 1260, 0)
    private val later = Plan("그림", d, 1260, 1320, 1)

    private fun state(vararg plans: Plan) = WidgetState(pieces(plans.toList(), d), now)

    @Test
    fun empty() {
        assertTrue(state().rows(3).isEmpty())
        assertEquals("일정 추가", state().title(testText))
    }

    @Test
    fun focusNowThenNext() {
        val s = state(plan, later)
        assertEquals("기타", s.title(testText))
        assertEquals("그림", state(plan.toggle(d, now), later).title(testText))
        assertEquals("모두 완료", state(plan.toggle(d, now)).title(testText))
    }

    @Test
    fun limitsRowsAndPrioritizesCurrent() {
        val s = state(plan, later, Plan("아침", d, 480, 500, 2), Plan("독서", d, 1320, 1380, 3))
        assertEquals(listOf("기타", "그림", "독서"), s.rows(3).map { it.plan.title })
        assertEquals("기타", s.rows(1).single().plan.title)
    }

    @Test
    fun checkIsIdempotentAndReversible() {
        val key = state(plan).day.single().key
        val done = applyWidgetCheck(listOf(plan), key, true, now)
        assertTrue(d in done.single().completed)
        assertEquals(done, applyWidgetCheck(done, key, true, now))
        assertEquals(listOf(plan), applyWidgetCheck(done, key, false, now))
    }

    @Test
    fun rejectsFutureAndStaleClicks() {
        val key = state(later).day.single().key
        assertEquals(listOf(later), applyWidgetCheck(listOf(later), key, true, now))
        assertEquals(listOf(later), applyWidgetCheck(listOf(later), key, true, now.plusDays(1)))
    }

    @Test
    fun overnightCheckUsesOriginalDate() {
        val night = Plan("수면", d.minusDays(1), 1380, 420, 1)
        val key = state(night).day.single().key
        val saved = applyWidgetCheck(listOf(night), key, true, d.atTime(3, 0)).single()
        assertEquals(setOf(d.minusDays(1)), saved.completed)
    }
}
