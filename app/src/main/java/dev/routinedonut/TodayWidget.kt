package dev.routinedonut

import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import dev.routinedonut.notification.BOUNDARY
import dev.routinedonut.widget.*
import java.time.LocalDateTime

// Keep both component names stable for widgets already bound by launchers.
class DayWidget : TodayWidget()

open class TodayWidget : AppWidgetProvider() {
    override fun onReceive(context: Context, intent: Intent) {
        val result = goAsync()
        val app = context.applicationContext as RoutineApplication
        val alarmTime = if (intent.action == BOUNDARY) intent.getLongExtra("time", 0) else 0L
        val key = intent.getStringExtra("key")
        val checked = intent.getBooleanExtra("checked", false)
        app.refreshPlanner(alarmTime, result::finish) {
            if (intent.action == CHECK && key != null) {
                repository.update { applyWidgetCheck(it, key, checked, LocalDateTime.now()) }
            }
        }
    }
}
