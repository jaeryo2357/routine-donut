package dev.routinedonut.widget

import android.app.PendingIntent
import android.content.*
import dev.routinedonut.*
import dev.routinedonut.data.localized
import dev.routinedonut.domain.model.*
import dev.routinedonut.notification.*
import java.time.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.*

fun refresh(context: Context) {
    (context.applicationContext as RoutineApplication).refreshPlanner()
}

private val refreshLock = Mutex()

internal suspend fun RoutineApplication.syncPlanner(alarmTime: Long, replay: String?) =
    refreshLock.withLock {
        val settings = preferences.settings.first()
        val context = localized(settings)
        val plans = repository.plans.first()
        val now = LocalDateTime.now()
        val date = now.toLocalDate()
        val day = pieces(plans, date)
        val active = day.filter { it.active(now) && !it.done }
        val open =
            PendingIntent.getActivity(
                context,
                0,
                Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        val hasWidgets = renderWidgets(context, WidgetState(day, now), open, settings.twelve)

        scheduleBoundary(
            context,
            nextBoundary(plans, day, now, hasWidgets, settings.twelve, settings.notifications),
        )
        notifyStarts(context, plans, active, alarmTime, replay, open, settings)
    }
