package dev.routinedonut.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.*
import android.content.res.Configuration
import android.net.Uri
import android.os.SystemClock
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import dev.routinedonut.DayWidget
import dev.routinedonut.R
import dev.routinedonut.TodayWidget
import dev.routinedonut.domain.model.*
import java.time.*
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

internal const val CHECK = "dev.routinedonut.CHECK"

internal fun renderWidgets(context: Context, state: WidgetState, open: PendingIntent): Boolean {
    val manager = AppWidgetManager.getInstance(context)
    val mini = manager.getAppWidgetIds(ComponentName(context, TodayWidget::class.java))
    val full = manager.getAppWidgetIds(ComponentName(context, DayWidget::class.java))
    if (mini.isEmpty() && full.isEmpty()) return false
    val ring = widgetRing(state)
    val landscape =
        context.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    for (id in mini + full) {
        val options = manager.getAppWidgetOptions(id)
        val large = id in full
        val fallback = if (large) 280 else 130
        val width =
            options.getInt(
                if (landscape) AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH
                else AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH,
                fallback,
            )
        val height =
            options.getInt(
                if (landscape) AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT
                else AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT,
                fallback,
            )
        val detailed = large && height >= 208 && width >= 205
        val views =
            RemoteViews(context.packageName, if (detailed) R.layout.widget_day else R.layout.widget)
        val rows = if (detailed) state.rows(((height - 163) / 48).coerceIn(1, 3)) else emptyList()
        val contentWidth = width - if (detailed) 28 else 12
        val diameter =
            minOf(contentWidth, height - if (detailed) 52 + 48 * rows.size else 12)
                .coerceAtLeast(50)
        val inset =
            ((contentWidth - diameter * .57f) / 2 * context.resources.displayMetrics.density)
                .roundToInt()
                .coerceAtLeast(0)
        views.setViewPadding(R.id.centerText, inset, 0, inset, 0)
        views.setImageViewBitmap(R.id.ring, ring)
        views.setOnClickPendingIntent(R.id.widget, open)
        views.setTextViewText(R.id.title, state.title)
        views.setContentDescription(R.id.title, state.title)
        val titleSize = (diameter * .105f).coerceIn(11f, 17f)
        views.setTextViewTextSize(R.id.title, TypedValue.COMPLEX_UNIT_SP, titleSize)
        val current = state.active.firstOrNull()
        val counting = current != null && diameter >= 106
        views.setViewVisibility(
            R.id.time,
            if (counting || diameter < 82) View.GONE else View.VISIBLE,
        )
        views.setViewVisibility(R.id.countdown, if (counting) View.VISIBLE else View.GONE)
        views.setTextViewText(
            R.id.time,
            if (current != null) clock(current.plan.end) + "까지" else state.caption,
        )
        views.setTextViewTextSize(
            R.id.time,
            TypedValue.COMPLEX_UNIT_SP,
            (titleSize * .8f).coerceIn(10f, 13f),
        )
        views.setTextViewTextSize(
            R.id.countdown,
            TypedValue.COMPLEX_UNIT_SP,
            (titleSize * .8f).coerceIn(10f, 13f),
        )
        views.setChronometerCountDown(R.id.countdown, true)
        val remaining =
            if (current == null) 0L else Duration.between(state.now, current.finish).toMillis()
        val format = if (diameter >= 146 && remaining < 3600000L) "%s 남음" else "%s"
        views.setChronometer(
            R.id.countdown,
            SystemClock.elapsedRealtime() + remaining,
            format,
            counting,
        )
        if (detailed) {
            views.setTextViewText(
                R.id.date,
                state.now.format(DateTimeFormatter.ofPattern("M월 d일 EEEE", Locale.KOREAN)),
            )
            views.setTextViewText(R.id.progress, "${state.doneCount}/${state.day.size} 완료")
            views.removeAllViews(R.id.rows)
            rows.forEach { item ->
                views.addView(R.id.rows, rowViews(context, item, state.now, open))
            }
        }
        manager.updateAppWidget(id, views)
    }
    return true
}

private fun rowViews(
    context: Context,
    item: Piece,
    now: LocalDateTime,
    open: PendingIntent,
): RemoteViews {
    val enabled = now >= item.plan.at(item.origin)
    val row = RemoteViews(context.packageName, R.layout.widget_row)
    row.setTextViewText(R.id.startTime, clock(item.from))
    row.setTextViewText(R.id.rowTitle, item.plan.title)
    row.setImageViewBitmap(R.id.swatch, widgetSwatch(item))
    row.setImageViewBitmap(R.id.check, widgetMark(item, enabled))
    val action =
        when {
            !enabled -> "시작 전"
            item.done -> "완료 취소"
            else -> "완료"
        }
    row.setContentDescription(R.id.check, item.plan.title + " " + action)
    val intent =
        Intent(context, TodayWidget::class.java)
            .setAction(CHECK)
            .setData(
                Uri.Builder()
                    .scheme("routinedonut")
                    .authority("check")
                    .appendPath(item.key)
                    .appendPath((!item.done).toString())
                    .build()
            )
            .putExtra("key", item.key)
            .putExtra("checked", !item.done)
    row.setOnClickPendingIntent(
        R.id.check,
        if (enabled)
            PendingIntent.getBroadcast(
                context,
                0,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        else open,
    )
    return row
}
