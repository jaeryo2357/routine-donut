package dev.routinedonut.data.mapper

import dev.routinedonut.data.local.*
import dev.routinedonut.domain.model.Plan
import java.time.LocalDate

fun StoredPlan.toPlan() =
    with(plan) {
        Plan(
            title,
            LocalDate.ofEpochDay(firstDay),
            start,
            end,
            color,
            days = (1..7).filter { weekdays and (1 shl it) != 0 }.toSet(),
            id = id,
            completed =
                records.filter { it.completed }.map { LocalDate.ofEpochDay(it.day) }.toSet(),
            except = records.filter { it.skipped }.map { LocalDate.ofEpochDay(it.day) }.toSet(),
            everyOtherWeek = everyOtherWeek,
            anchor = LocalDate.ofEpochDay(anchor),
        )
    }

fun Plan.toStored(position: Int) =
    StoredPlan(
        PlanEntity(
            id,
            position,
            title,
            first.toEpochDay(),
            start,
            end,
            color,
            days.fold(0) { mask, day -> mask or (1 shl day) },
            everyOtherWeek,
            anchor.toEpochDay(),
        ),
        (completed + except).map {
            OccurrenceEntity(id, it.toEpochDay(), it in completed, it in except)
        },
    )
