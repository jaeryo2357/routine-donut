package dev.routinedonut

import dev.routinedonut.domain.model.*
import dev.routinedonut.presentation.home.DonutLayout
import java.time.LocalDate
import kotlin.math.*
import org.junit.Assert.*
import org.junit.Test

class DonutLayoutTest {
    private val date = LocalDate.of(2026, 12, 31)
    private val plan = Plan("Guitar", date, 300, 420, 0)

    private fun layout(dial: Dial, vararg plans: Plan, day: LocalDate = date) =
        DonutLayout(dial, dial.visible(pieces(plans.toList(), day)), 320f, 1.5f)

    @Test
    fun overlappingPlansUseTheTappedLane() {
        val other = plan.copy(id = "inner", start = 330)
        val ring = layout(Dial.Full, plan, other)
        assertEquals(plan, ring.hit(122f, 0f)?.plan)
        assertEquals(other, ring.hit(93f, 0f)?.plan)
        assertNull(ring.hit(108f, 0f))
    }

    @Test
    fun emptySpaceAndGapsDoNotOpenTheEditor() {
        val ring = layout(Dial.Full, plan, plan.copy(id = "next", start = 420, end = 480))
        assertNull(ring.hit(0f, 0f))
        assertNull(ring.hit(145f, 0f))
        assertNull(ring.hit(-108f, 0f))
        assertNull(ring.hit(104.32f, 27.95f))
    }

    @Test
    fun afternoonUsesTheOriginalPlanAcrossNoon() {
        val spanning = plan.copy(start = 660, end = 960)
        assertEquals(spanning, layout(Dial.Afternoon, spanning).hit(108f, 0f)?.plan)
    }

    @Test
    fun afterMidnightEditsTheStartingDay() {
        val night = plan.copy(start = 1380, end = 240)
        val ring = layout(Dial.Morning, night, day = date.plusDays(1))
        assertEquals(date, ring.hit(108f, 0f)?.origin)
    }

    @Test
    fun lastMinuteBeforeMidnightCanBeTapped() {
        val last = plan.copy(start = 1439, end = 0)
        val angle = 1439.6 * 2 * PI / DAY
        val hit = layout(Dial.Full, last).hit(108f * sin(angle).toFloat(), -108f * cos(angle).toFloat())
        assertEquals(last, hit?.plan)
    }
}
