package dev.routinedonut.domain.usecase

import dev.routinedonut.domain.model.Plan
import java.time.LocalDate

// Apply edits to the latest snapshot so a widget check during editing is retained.
fun editPlan(plans: List<Plan>, id: String, changed: Plan?, onlyOn: LocalDate?): List<Plan> {
    val current = plans.find { it.id == id }
    val remaining = plans.filterNot { it.id == id }
    if (onlyOn == null) {
        val saved =
            if (current == null) changed
            else changed?.copy(completed = current.completed, except = current.except)
        return remaining + listOfNotNull(saved)
    }
    if (current == null || !current.occurs(onlyOn)) return plans
    val series = current.copy(except = current.except + onlyOn)
    val replacement =
        changed?.let {
            Plan(
                it.title,
                onlyOn,
                it.start,
                it.end,
                it.color,
                completed = current.completed.intersect(setOf(onlyOn)),
            )
        }
    return remaining + series + listOfNotNull(replacement)
}
