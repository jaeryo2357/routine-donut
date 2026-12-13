package dev.routinedonut

import dev.routinedonut.domain.model.*

import android.Manifest
import android.app.*
import android.appwidget.*
import android.content.*
import android.content.pm.PackageManager
import android.os.Build
import java.time.*

private const val CHANNEL = "starts"
private const val BOUNDARY = "dev.routinedonut.BOUNDARY"
private const val FLAGS = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE

class DayWidget : AppWidgetProvider() {
    override fun onReceive(context: Context, intent: Intent) = refresh(context)
}

class TodayWidget : AppWidgetProvider() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == CHECK) {
            val key = intent.getStringExtra("key") ?: return
            val store = Store(context)
            val plans = store.load()
            val updated =
                applyWidgetCheck(
                    plans,
                    key,
                    intent.getBooleanExtra("checked", false),
                    LocalDateTime.now(),
                )
            if (updated != plans) store.save(updated)
        }
        refresh(context, if (intent.action == BOUNDARY) intent.getLongExtra("time", 0) else 0)
    }
}

fun refresh(context: Context, alarmTime: Long = 0) {
    val now = LocalDateTime.now()
    val date = now.toLocalDate()
    val plans = Store(context).load()
    val day = pieces(plans, date)
    val active = day.filter { it.active(now) && !it.done }
    val open =
        PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP),
            FLAGS,
        )
    val hasWidgets = renderWidgets(context, WidgetState(day, now), open)
    val zone = ZoneId.systemDefault()
    fun millis(t: LocalDateTime) = t.atZone(zone).toInstant().toEpochMilli()
    val manager = context.getSystemService(NotificationManager::class.java)
    manager.createNotificationChannel(
        NotificationChannel(CHANNEL, "일정 시작", NotificationManager.IMPORTANCE_DEFAULT)
    )
    if (
        alarmTime > 0 &&
            (Build.VERSION.SDK_INT < 33 ||
                context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) ==
                    PackageManager.PERMISSION_GRANTED)
    ) {
        active
            .filter { millis(it.plan.at(it.origin)) in alarmTime..System.currentTimeMillis() }
            .forEach {
                manager.notify(
                    it.key.hashCode(),
                    Notification.Builder(context, CHANNEL)
                        .setSmallIcon(R.drawable.notify)
                        .setContentTitle(it.plan.title)
                        .setContentText(clock(it.plan.start) + " – " + clock(it.plan.end))
                        .setTimeoutAfter(
                            (millis(it.finish) - System.currentTimeMillis()).coerceAtLeast(1)
                        )
                        .setContentIntent(open)
                        .setAutoCancel(true)
                        .build(),
                )
            }
    }
    val alarms = context.getSystemService(AlarmManager::class.java)
    // The next start can be more than two weeks away after a skipped occurrence.
    val nextStarts =
        plans.mapNotNull { plan ->
            val from = if (plan.at(date) > now) date else date.plusDays(1)
            plan.occurrencesFrom(from).firstOrNull()?.let(plan::at)
        }
    val next =
        (nextStarts +
                day.map { it.finish } +
                if (hasWidgets) listOf(date.plusDays(1).atStartOfDay()) else emptyList())
            .map(::millis)
            .filter { it > System.currentTimeMillis() }
            .minOrNull()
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
