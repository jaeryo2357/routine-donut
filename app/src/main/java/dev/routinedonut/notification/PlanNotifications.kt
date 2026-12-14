package dev.routinedonut.notification

import android.Manifest
import android.app.*
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.drawable.Icon
import android.media.AudioAttributes
import android.net.Uri
import android.os.Build
import dev.routinedonut.R
import dev.routinedonut.data.ReminderSound
import dev.routinedonut.domain.model.*
import dev.routinedonut.presentation.ScheduleText
import java.time.*

internal const val REMINDER = 1

private fun reminderChannel(context: Context, sound: ReminderSound): NotificationChannel {
    val name = context.getString(
        when (sound) {
            ReminderSound.System -> R.string.notification_channel
            ReminderSound.Mongle -> R.string.mongle_channel
            ReminderSound.Silent -> R.string.silent_channel
        }
    )
    val importance =
        if (sound == ReminderSound.Silent) NotificationManager.IMPORTANCE_LOW
        else NotificationManager.IMPORTANCE_DEFAULT
    return NotificationChannel(sound.channelId, name, importance).apply {
        when (sound) {
            ReminderSound.System -> Unit
            ReminderSound.Silent -> setSound(null, null)
            ReminderSound.Mongle -> {
                // Use the resource name, not a numeric ID that can change between builds.
                val uri = Uri.parse("android.resource://${context.packageName}/raw/mongle")
                val attributes = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                setSound(uri, attributes)
            }
        }
    }
}

internal fun notifyStarts(
    context: Context,
    plans: List<Plan>,
    active: List<Piece>,
    alarmTime: Long,
    replay: String?,
    open: PendingIntent,
    settings: dev.routinedonut.data.PlannerSettings,
) {
    val manager = context.getSystemService(NotificationManager::class.java)
    manager.createNotificationChannel(reminderChannel(context, settings.sound))
    if (!settings.notifications) {
        manager.activeNotifications
            .filter { it.id == REMINDER && it.tag?.startsWith("plan/") == true }
            .forEach { manager.cancel(it.tag, it.id) }
        return
    }
    if (
        Build.VERSION.SDK_INT >= 33 &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) !=
                PackageManager.PERMISSION_GRANTED
    )
        return

    // Dismiss completed, deleted and rescheduled occurrences, including checks from the widget.
    val live = active.map { it.reminderId }.toSet()
    manager.activeNotifications.forEach {
        if (it.id == REMINDER && it.tag?.startsWith("plan/") == true && it.tag !in live) {
            manager.cancel(it.tag, it.id)
        }
    }
    if (alarmTime == 0L && replay == null) return

    val labels =
        ScheduleText(
            settings.twelve,
            context.resources.configuration.locales[0],
            context::getString,
        )
    val zone = ZoneId.systemDefault()
    val now = LocalDateTime.now(zone)
    fun millis(time: LocalDateTime) = time.atZone(zone).toInstant().toEpochMilli()
    for (piece in active) {
        val snoozed = piece.reminderId == replay
        if (!piece.active(now)) continue
        if (!snoozed && (alarmTime <= 0L || millis(piece.plan.at(piece.origin)) < alarmTime))
            continue

        fun action(text: String, type: String) =
            Notification.Action.Builder(
                    null as Icon?,
                    text,
                    reminderIntent(context, piece.reminderId, type),
                )
                .build()

        val prompt = context.getString(piece.prompt(plans, snoozed))
        val notification =
            Notification.Builder(context, settings.sound.channelId)
                .setSmallIcon(R.drawable.notify)
                .setContentTitle(piece.plan.title)
                .setSubText(piece.timeSummary(labels))
                .setShowWhen(false)
                .setContentText(prompt)
                .setStyle(Notification.BigTextStyle().bigText(prompt))
                .setTimeoutAfter(
                    (millis(piece.finish) - System.currentTimeMillis()).coerceAtLeast(1)
                )
                .setContentIntent(open)
                .setAutoCancel(true)
                .addAction(action(context.getString(R.string.notification_complete), COMPLETE))
        if (piece.canSnooze(now, settings.snooze)) {
            notification.addAction(
                action(context.getString(R.string.notification_snooze, settings.snooze), SNOOZE)
            )
        }
        manager.notify(piece.reminderId, REMINDER, notification.build())
    }
}
