package dev.routinedonut.domain.model

const val NOON = DAY / 2

enum class Dial(val offset: Int, val span: Int) {
    Full(0, DAY),
    Morning(0, NOON),
    Afternoon(NOON, NOON);

    operator fun contains(minute: Int) = minute in offset until offset + span

    fun visible(day: List<Piece>): List<Piece> {
        if (this == Full) return day
        return assignLanes(
            day.mapNotNull {
                val from = maxOf(it.from, offset)
                val to = minOf(it.to, offset + span)
                if (from < to) it.copy(from = from, to = to) else null
            }
        )
    }

    fun minute(x: Float, y: Float) = offset + polarMinute(x, y, span)

    // Clockwise drags crossing twelve continue into the next half-day.
    fun end(start: Int, pointer: Int) = (start + (pointer - start).mod(span)) % DAY

    companion object {
        fun current(twelve: Boolean, pm: Boolean) =
            when {
                !twelve -> Full
                pm -> Afternoon
                else -> Morning
            }
    }
}

fun inputTime(minute: Int, twelve: Boolean) =
    if (twelve) clock((minute / 60 + 11) % 12 * 60 + 60 + minute % 60) else clock(minute)

fun parseInputTime(value: String, twelve: Boolean, pm: Boolean): Int? {
    val minute = parseClock(value) ?: return null
    if (!twelve) return minute
    if (minute / 60 !in 1..12) return null
    return minute % NOON + if (pm) NOON else 0
}
