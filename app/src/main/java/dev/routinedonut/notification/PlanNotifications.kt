package dev.routinedonut.notification

import android.Manifest
import android.app.*
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.drawable.Icon
import android.os.Build
import dev.routinedonut.R
import dev.routinedonut.domain.model.*
import java.time.*

private const val CHANNEL = "starts"
internal const val REMINDER = 1

internal fun notifyStarts(
    context: Context,
    plans: List<Plan>,
    active: List<Piece>,
    alarmTime: Long,
    replay: String?,
    open: PendingIntent,
) {
    val manager = context.getSystemService(NotificationManager::class.java)
    manager.createNotificationChannel(
        NotificationChannel(CHANNEL, "일정 시작", NotificationManager.IMPORTANCE_DEFAULT)
    )
    if (Build.VERSION.SDK_INT >= 33 &&
        context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
    ) return

    // Dismiss completed, deleted and rescheduled occurrences, including checks from the widget.
    val live = active.map { it.reminderId }.toSet()
    manager.activeNotifications.forEach {
        if (it.id == REMINDER && it.tag?.startsWith("plan/") == true && it.tag !in live) {
            manager.cancel(it.tag, it.id)
        }
    }
    if (alarmTime == 0L && replay == null) return

    val zone = ZoneId.systemDefault()
    val now = LocalDateTime.now(zone)
    fun millis(time: LocalDateTime) = time.atZone(zone).toInstant().toEpochMilli()
    for (piece in active) {
        val snoozed = piece.reminderId == replay
        if (!piece.active(now)) continue
        if (!snoozed && (alarmTime <= 0L || millis(piece.plan.at(piece.origin)) < alarmTime)) continue

        fun action(text: String, type: String) =
            Notification.Action.Builder(
                null as Icon?, text, reminderIntent(context, piece.reminderId, type)
            ).build()

        val prompt = piece.prompt(plans, snoozed)
        val notification = Notification.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.notify)
            .setContentTitle(piece.plan.title)
            .setSubText(piece.timeSummary())
            .setShowWhen(false)
            .setContentText(prompt)
            .setStyle(Notification.BigTextStyle().bigText(prompt))
            .setTimeoutAfter((millis(piece.finish) - System.currentTimeMillis()).coerceAtLeast(1))
            .setContentIntent(open)
            .setAutoCancel(true)
            .addAction(action("완료하기", COMPLETE))
        if (piece.canSnooze(now)) {
            notification.addAction(action("5분 뒤 다시 알림", SNOOZE))
        }
        manager.notify(piece.reminderId, REMINDER, notification.build())
    }
}
