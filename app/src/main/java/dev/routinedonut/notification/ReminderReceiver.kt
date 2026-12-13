package dev.routinedonut.notification

import android.app.*
import android.content.*
import android.net.Uri
import android.os.SystemClock
import android.widget.Toast
import dev.routinedonut.R
import dev.routinedonut.RoutineApplication
import dev.routinedonut.data.localized
import java.time.LocalDateTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

internal const val COMPLETE = "dev.routinedonut.COMPLETE"
internal const val SNOOZE = "dev.routinedonut.SNOOZE"
private const val REPLAY = "dev.routinedonut.REPLAY"

internal fun reminderIntent(context: Context, id: String, action: String): PendingIntent =
    PendingIntent.getBroadcast(
        context,
        0,
        Intent(context, ReminderReceiver::class.java)
            .setAction(action)
            .setData(Uri.fromParts("routine", id, null)),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.data?.schemeSpecificPart ?: return
        val app = context.applicationContext as RoutineApplication
        val result = goAsync()
        app.refreshPlanner(
            finish = result::finish,
            replay = id.takeIf { intent.action == REPLAY },
        ) {
            when (intent.action) {
                COMPLETE -> repository.update { completeReminder(it, id, LocalDateTime.now()) }
                SNOOZE -> {
                    val settings = preferences.settings.first()
                    val plans = repository.plans.first()
                    val now = LocalDateTime.now()
                    if (plans.activeReminder(id, now)?.canSnooze(now, settings.snooze) == true) {
                        getSystemService(AlarmManager::class.java)
                            .setAndAllowWhileIdle(
                                AlarmManager.ELAPSED_REALTIME_WAKEUP,
                                SystemClock.elapsedRealtime() + settings.snooze * 60_000L,
                                reminderIntent(this, id, REPLAY),
                            )
                        getSystemService(NotificationManager::class.java).cancel(id, REMINDER)
                    } else {
                        withContext(Dispatchers.Main) {
                            Toast.makeText(
                                    app,
                                    app.localized(settings)
                                        .getString(R.string.snooze_unavailable, settings.snooze),
                                    Toast.LENGTH_SHORT,
                                )
                                .show()
                        }
                    }
                }
            }
        }
    }
}
