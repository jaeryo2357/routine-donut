package dev.routinedonut.notification

import android.app.*
import android.content.Context
import android.content.Intent
import dev.routinedonut.TodayWidget
import java.time.*

internal const val BOUNDARY = "dev.routinedonut.BOUNDARY"
private const val FLAGS = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE

internal fun scheduleBoundary(context: Context, boundary: LocalDateTime?) {
    val alarms = context.getSystemService(AlarmManager::class.java)
    val next = boundary?.atZone(ZoneId.systemDefault())?.toInstant()?.toEpochMilli()
    val pending =
        PendingIntent.getBroadcast(
            context,
            1,
            Intent(context, TodayWidget::class.java)
                .setAction(BOUNDARY)
                .putExtra("time", next ?: 0L),
            FLAGS,
        )
    if (next == null) alarms.cancel(pending)
    else alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next, pending)
}
