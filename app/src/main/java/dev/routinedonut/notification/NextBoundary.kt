package dev.routinedonut.notification

import dev.routinedonut.domain.model.*
import java.time.*

internal fun nextBoundary(
    plans: List<Plan>,
    day: List<Piece>,
    now: LocalDateTime,
    hasWidgets: Boolean,
): LocalDateTime? {
    val date = now.toLocalDate()
    // The next start can be more than two weeks away after a skipped occurrence.
    val nextStarts =
        plans.mapNotNull { plan ->
            val from = if (plan.at(date) > now) date else date.plusDays(1)
            plan.occurrencesFrom(from).firstOrNull()?.let(plan::at)
        }
    return (nextStarts +
            day.map { it.finish } +
            if (hasWidgets) listOf(date.plusDays(1).atStartOfDay()) else emptyList())
        .filter { it > now }
        .minOrNull()
}
