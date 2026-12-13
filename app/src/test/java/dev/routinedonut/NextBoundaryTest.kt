package dev.routinedonut

import dev.routinedonut.domain.model.*
import dev.routinedonut.notification.nextBoundary
import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class NextBoundaryTest {
    private val monday = LocalDate.of(2026, 12, 7)
    private val now = monday.atTime(23, 30)

    @Test
    fun halfDayWidgetRefreshesAtNoonEvenWithoutAlerts() {
        assertEquals(
            monday.atTime(12, 0),
            nextBoundary(
                emptyList(),
                emptyList(),
                monday.atTime(10, 0),
                true,
                twelve = true,
                notifications = false,
            ),
        )
        assertNull(
            nextBoundary(emptyList(), emptyList(), now, false, twelve = true, notifications = false)
        )
    }

    @Test
    fun emptyDayOnlySchedulesMidnightForWidgets() {
        assertNull(nextBoundary(emptyList(), emptyList(), now, false))
        assertEquals(
            monday.plusDays(1).atStartOfDay(),
            nextBoundary(emptyList(), emptyList(), now, true),
        )
    }

    @Test
    fun overnightFinishIsOnFollowingDay() {
        val plans = listOf(Plan("sleep", monday, 1380, 420, 0))
        assertEquals(
            monday.plusDays(1).atTime(7, 0),
            nextBoundary(plans, pieces(plans, monday), now, false),
        )
    }

    @Test
    fun skippedBiweeklyStartSearchesPastTwoWeeks() {
        val plan =
            Plan(
                "walk",
                monday,
                60,
                90,
                0,
                setOf(1),
                everyOtherWeek = true,
                except = setOf(monday.plusWeeks(2)),
            )
        assertEquals(
            monday.plusWeeks(4).atTime(1, 0),
            nextBoundary(listOf(plan), emptyList(), now, false),
        )
    }
}
