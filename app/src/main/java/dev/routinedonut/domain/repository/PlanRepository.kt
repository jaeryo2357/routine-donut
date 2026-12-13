package dev.routinedonut.domain.repository

import dev.routinedonut.domain.model.Plan
import kotlinx.coroutines.flow.Flow

interface PlanRepository {
    val plans: Flow<List<Plan>>

    suspend fun update(transform: (List<Plan>) -> List<Plan>)
}
