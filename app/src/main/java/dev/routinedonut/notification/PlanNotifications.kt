package dev.routinedonut.notification

import android.Manifest
import android.app.*
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import dev.routinedonut.R
import dev.routinedonut.domain.model.*
import java.time.*

private const val CHANNEL = "starts"

internal fun notifyStarts(
    context: Context,
    active: List<Piece>,
    alarmTime: Long,
    open: PendingIntent,
) {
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
}
