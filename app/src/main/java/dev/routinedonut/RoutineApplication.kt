package dev.routinedonut

import android.app.Application
import dagger.hilt.android.HiltAndroidApp
import dev.routinedonut.domain.repository.PlanRepository
import dev.routinedonut.widget.syncPlanner
import javax.inject.Inject
import kotlinx.coroutines.*

@HiltAndroidApp
class RoutineApplication : Application() {
    @Inject lateinit var repository: PlanRepository
    @Inject lateinit var preferences: dev.routinedonut.data.PlannerPreferences
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    internal fun refreshPlanner(
        alarmTime: Long = 0,
        finish: () -> Unit = {},
        replay: String? = null,
        beforeRefresh: suspend RoutineApplication.() -> Unit = {},
    ) {
        scope.launch {
            try {
                beforeRefresh()
                syncPlanner(alarmTime, replay)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                android.util.Log.e("RoutineDonut", "Planner refresh failed", e)
            } finally {
                finish()
            }
        }
    }
}
