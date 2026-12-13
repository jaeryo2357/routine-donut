package dev.routinedonut.domain.model

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit
import java.util.Locale
import java.util.UUID
import kotlin.math.*

const val DAY = 1440

fun clock(minute: Int) = String.format(Locale.ROOT, "%02d:%02d", minute / 60, minute % 60)

fun parseClock(input: String): Int? {
    val value = input.trim()
    if (!value.matches(Regex("([01]?[0-9]|2[0-3]):?[0-5][0-9]"))) return null
    return value.dropLast(2).removeSuffix(":").toInt() * 60 + value.takeLast(2).toInt()
}

fun polarMinute(x: Float, y: Float) =
    ((atan2(x.toDouble(), -y.toDouble()) * DAY / (2 * PI)).roundToInt()).mod(DAY)

data class Plan(
    val title: String,
    val first: LocalDate,
    val start: Int,
    val end: Int,
    val color: Int,
    val days: Set<Int> = emptySet(),
    val id: String = UUID.randomUUID().toString(),
    val completed: Set<LocalDate> = emptySet(),
    val except: Set<LocalDate> = emptySet(),
    val everyOtherWeek: Boolean = false,
    val anchor: LocalDate = first,
) {
    // Group selected weekdays in the same Monday–Sunday calendar week.
    private val anchorMonday by lazy {
        val offset = days.minOfOrNull { (it - anchor.dayOfWeek.value).mod(7) } ?: 0
        val firstMatch = anchor.plusDays(offset.toLong())
        firstMatch.minusDays(firstMatch.dayOfWeek.value - 1L)
    }

    fun occurs(date: LocalDate): Boolean {
        if (date < first || date in except) return false
        if (days.isEmpty()) return date == first
        if (date.dayOfWeek.value !in days) return false
        return !everyOtherWeek || ChronoUnit.DAYS.between(anchorMonday, date).mod(14L) < 7L
    }

    fun occurrencesFrom(date: LocalDate): Sequence<LocalDate> {
        if (days.isEmpty()) return sequenceOf(first).filter { it >= date && occurs(it) }
        return generateSequence(maxOf(date, first)) { it.plusDays(1) }.filter(::occurs)
    }

    fun repeatLabel(): String {
        val weekdays =
            when (days) {
                (1..7).toSet() -> if (everyOtherWeek) "월~일" else return "매일"
                (1..5).toSet() -> "평일"
                setOf(6, 7) -> "주말"
                else -> "월화수목금토일".filterIndexed { i, _ -> i + 1 in days }.toList().joinToString("·")
            }
        return (if (everyOtherWeek) "격주 " else "매주 ") + weekdays
    }

    fun at(date: LocalDate) = date.atStartOfDay().plusMinutes(start.toLong())

    fun toggle(date: LocalDate, now: LocalDateTime): Plan {
        if (!occurs(date) || now < at(date)) return this
        return copy(completed = if (date in completed) completed - date else completed + date)
    }
}

data class Piece(
    val plan: Plan,
    val origin: LocalDate,
    val from: Int,
    val to: Int,
    val lane: Int = 0,
) {
    val done
        get() = origin in plan.completed

    val key
        get() = plan.id + origin

    val finish
        get() =
            origin
                .plusDays(if (plan.end < plan.start) 1 else 0)
                .atStartOfDay()
                .plusMinutes(plan.end.toLong())

    fun active(now: LocalDateTime) = now >= plan.at(origin) && now < finish
}

// Midnight splits only the drawing. Both halves share a completion key.
fun pieces(plans: List<Plan>, date: LocalDate): List<Piece> {
    val parts = mutableListOf<Piece>()
    val prev = date.minusDays(1)
    for (p in plans) {
        val overnight = p.end < p.start
        if (overnight && p.end > 0 && p.occurs(prev)) parts += Piece(p, prev, 0, p.end)
        if (p.occurs(date)) parts += Piece(p, date, p.start, if (overnight) DAY else p.end)
    }
    val ends = mutableListOf<Int>()
    return parts.sortedWith(compareBy<Piece> { it.from }.thenByDescending { it.to }).map {
        val lane = ends.indexOfFirst { end -> end <= it.from }
        if (lane < 0) {
            ends += it.to
            it.copy(lane = ends.lastIndex)
        } else {
            ends[lane] = it.to
            it.copy(lane = lane)
        }
    }
}

fun durationText(start: Int, end: Int): String {
    val minutes = (end - start).mod(DAY)
    return listOfNotNull(
            if (minutes >= 60) "${minutes / 60}시간" else null,
            if (minutes % 60 != 0) "${minutes % 60}분" else null,
        )
        .joinToString(" ")
}
