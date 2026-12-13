package dev.routinedonut

import dev.routinedonut.domain.model.*
import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class DialTest {
    private val date = LocalDate.of(2026, 12, 13)
    private val plan = Plan("guitar", date, 660, 780, 0)

    @Test
    fun noonSplitIsOnlyVisual() {
        val day = pieces(listOf(plan), date)
        val am = Dial.Morning.visible(day).single()
        val pm = Dial.Afternoon.visible(day).single()
        assertEquals(660 to NOON, am.from to am.to)
        assertEquals(NOON to 780, pm.from to pm.to)
        assertEquals(am.key, pm.key)
        assertEquals(1, day.size)
    }

    @Test
    fun noonBelongsToAfternoon() {
        val day = pieces(listOf(plan.copy(end = NOON), plan.copy(id = "b", start = NOON)), date)
        assertEquals(plan.id, Dial.Morning.visible(day).single().plan.id)
        assertEquals("b", Dial.Afternoon.visible(day).single().plan.id)
        assertFalse(NOON in Dial.Morning)
        assertTrue(NOON in Dial.Afternoon)
    }

    @Test
    fun clockwiseAcrossTwelve() {
        assertEquals(900, Dial.Afternoon.minute(1f, 0f))
        assertEquals(180, Dial.Morning.minute(1f, 0f))
        assertEquals(780, Dial.Morning.end(660, 60))
        assertEquals(60, Dial.Afternoon.end(1380, 780))
    }

    @Test
    fun inputRoundTripsEveryMinute() {
        for (minute in 0 until DAY) {
            assertEquals(minute, parseInputTime(inputTime(minute, true), true, minute >= NOON))
            assertEquals(minute, parseInputTime(inputTime(minute, false), false, false))
        }
        assertNull(parseInputTime("00:00", true, false))
        assertNull(parseInputTime("13:01", true, false))
    }
}
