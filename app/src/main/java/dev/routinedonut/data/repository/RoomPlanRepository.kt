package dev.routinedonut.data.repository

import androidx.room.withTransaction
import dev.routinedonut.data.local.*
import dev.routinedonut.data.mapper.*
import dev.routinedonut.domain.model.Plan
import dev.routinedonut.domain.repository.PlanRepository
import kotlinx.coroutines.flow.*

class RoomPlanRepository(private val database: PlanDatabase, private val legacy: LegacyPlans) :
    PlanRepository {
    private val dao = database.plans()

    // Both the marker and the imported rows roll back if parsing or writing fails.
    private suspend fun importOnce() {
        if (dao.claim(ImportMarker("routine/plans")) != -1L) {
            val plans = legacy.load()
            require(plans.distinctBy { it.id }.size == plans.size)
            persist(emptyList(), plans)
        }
    }

    override val plans: Flow<List<Plan>> = flow {
        database.withTransaction { importOnce() }
        emitAll(dao.observe().map { rows -> rows.map { it.toPlan() } })
    }

    override suspend fun update(transform: (List<Plan>) -> List<Plan>) {
        database.withTransaction {
            importOnce()
            val rows = dao.read()
            persist(rows, transform(rows.map { it.toPlan() }))
        }
    }

    private suspend fun persist(before: List<StoredPlan>, after: List<Plan>) {
        val previous = before.associateBy { it.plan.id }
        val ids = after.map { it.id }.toSet()
        before.filterNot { it.plan.id in ids }.forEach { dao.delete(it.plan) }
        after.forEachIndexed { index, item ->
            val old = previous[item.id]
            val row = item.toStored(index)
            if (old?.plan != row.plan) dao.save(row.plan)
            val records = old?.records.orEmpty().associateBy { it.day }
            val current = row.records.associateBy { it.day }
            records.filterKeys { it !in current }.values.forEach { dao.deleteRecord(it) }
            row.records.filter { it != records[it.day] }.forEach { dao.saveRecord(it) }
        }
    }
}
