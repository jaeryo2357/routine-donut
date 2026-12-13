package dev.routinedonut

import android.app.Application
import dagger.hilt.android.HiltAndroidApp
import dev.routinedonut.domain.repository.PlanRepository
import javax.inject.Inject
import kotlinx.coroutines.*

@HiltAndroidApp
class RoutineApplication : Application() {
    @Inject lateinit var repository: PlanRepository
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
}
