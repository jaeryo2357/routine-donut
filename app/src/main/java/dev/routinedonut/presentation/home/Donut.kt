package dev.routinedonut.presentation.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import dev.routinedonut.R
import dev.routinedonut.designsystem.theme.*
import dev.routinedonut.domain.model.*
import dev.routinedonut.presentation.scheduleText
import dev.routinedonut.presentation.settings.Options
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import kotlin.math.*

@Composable
fun Donut(
    date: LocalDate,
    now: LocalDateTime,
    day: List<Piece>,
    pm: Boolean,
    select: (Boolean) -> Unit,
    create: (Int, Int) -> Unit,
    edit: (Piece) -> Unit,
) {
    val labels = scheduleText()
    val dial = Dial.current(labels.twelve, pm)
    val entries = remember(day, dial) { dial.visible(day) }
    val span = dial.span
    val today = date == now.toLocalDate() && (now.hour * 60 + now.minute) in dial
    val minute = now.hour * 60 + now.minute
    val active = entries.filter { today && it.active(now) }
    var selection by remember(date, dial) { mutableStateOf<Pair<Int, Int>?>(null) }
    val periods = listOf(stringResource(R.string.am), stringResource(R.string.pm))
    val description =
        if (labels.twelve) stringResource(R.string.half_description, periods[if (pm) 1 else 0])
        else stringResource(R.string.donut_description)
    val onEdit by rememberUpdatedState(edit)
    val onCreate by rememberUpdatedState(create)
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.widthIn(max = 372.dp).fillMaxWidth().aspectRatio(1f),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(
                Modifier.fillMaxSize()
                    .semantics { contentDescription = description }
                    .pointerInput(date, dial, entries) {
                        awaitEachGesture {
                            val down = awaitFirstDown()
                            val layout = DonutLayout(dial, entries, size.width.toFloat(), 1.5.dp.toPx())
                            val p = down.position - Offset(size.width / 2f, size.height / 2f)
                            val item = layout.hit(p.x, p.y) ?: return@awaitEachGesture
                            // Leave movement to the day swipe, scrolling and long-press editor.
                            val up = waitForUpOrCancellation() ?: return@awaitEachGesture
                            if (
                                up.uptimeMillis - down.uptimeMillis < viewConfiguration.longPressTimeoutMillis &&
                                    (up.position - down.position).getDistance() <= viewConfiguration.touchSlop
                            ) {
                                up.consume()
                                onEdit(item)
                            }
                        }
                    }
                    .pointerInput(date, dial) {
                        val c = Offset(size.width / 2f, size.height / 2f)
                        fun time(p: Offset) = dial.minute(p.x - c.x, p.y - c.y)
                        detectDragGesturesAfterLongPress(
                            onDragStart = { p ->
                                if ((p - c).getDistance() in size.width * .24f..size.width * .46f)
                                    selection = time(p) to time(p)
                            },
                            onDragCancel = { selection = null },
                            onDragEnd = {
                                selection?.let { (a, b) ->
                                    onCreate(a, if (a == b) (a + 60) % DAY else b)
                                }
                                selection = null
                            },
                        ) { change, _ ->
                            selection?.let {
                                change.consume()
                                selection = it.first to dial.end(it.first, time(change.position))
                            }
                        }
                    }
            ) {
                val w = size.width
                val layout = DonutLayout(dial, entries, w, 1.5.dp.toPx())
                fun point(m: Int, radius: Float): Offset {
                    val angle = (m - dial.offset) * 2 * PI / span
                    return center + Offset(sin(angle).toFloat(), -cos(angle).toFloat()) * radius
                }
                fun arc(start: Int, duration: Int, r: Float, stroke: Float, color: Color) {
                    val gap = arcGap(duration)
                    drawArc(
                        color,
                        (start - dial.offset) * 360f / span - 90 + gap / 2,
                        duration * 360f / span - gap,
                        false,
                        center - Offset(r, r),
                        Size(2 * r, 2 * r),
                        style = Stroke(stroke),
                    )
                }
                drawCircle(Color(0xFFF2E4D7), w * .337f, style = Stroke(w * .194f))
                drawCircle(Color(0xFFFBF1E7), w * .337f, style = Stroke(w * .18f))
                for (h in 0 until span / 60) {
                    if (h % (span / 240) != 0)
                        drawLine(
                            Color(0xFFBDB5AF),
                            point(h * 60, w * .448f),
                            point(h * 60, w * .461f),
                            1.dp.toPx(),
                        )
                }
                entries.forEach { item ->
                    val radius = layout.radius(item)
                    val duration = item.to - item.from
                    val width = layout.stroke
                    arc(item.from, duration, radius, width, colors[item.plan.color])
                    if (item.done && layout.band > 7.dp.toPx()) {
                        repeat((duration / 24).coerceIn(1, 18)) { j ->
                            val m =
                                item.from +
                                    duration * (2 * j + 1) / (2 * (duration / 24).coerceIn(1, 18))
                            val p = point(m, radius + ((j * 7) % 5 - 2) * width * .12f)
                            val d = Offset(if (j % 2 == 0) 2f else -2f, 1.6f) * density
                            drawLine(
                                if (j % 3 == 0) accent else Color.White,
                                p - d,
                                p + d,
                                2.2.dp.toPx(),
                                StrokeCap.Round,
                            )
                        }
                    }
                }
                selection?.let { (a, b) ->
                    arc(a, (b - a).mod(DAY), w * .337f, w * .18f, accent.copy(alpha = .75f))
                }
                if (today) {
                    drawCurrentTimeMarker(
                        tip = point(minute, w * .244f),
                        hub = point(minute, w * .428f),
                    )
                }
            }
            listOf(
                    Alignment.TopCenter,
                    Alignment.CenterEnd,
                    Alignment.BottomCenter,
                    Alignment.CenterStart,
                )
                .forEachIndexed { i, align ->
                    Text(
                        if (labels.twelve) listOf("12", "3", "6", "9")[i]
                        else listOf("00", "06", "12", "18")[i],
                        Modifier.align(align),
                        fontSize = 12.sp,
                        color = secondary,
                    )
                }
            val pick = selection
            if (pick != null) {
                Text(
                    labels.time(pick.first) +
                        (if (labels.twelve) "\n" else " – ") +
                        labels.time(pick.second),
                    fontSize = 16.sp,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
            } else if (active.isNotEmpty()) {
                key(active.map { it.key }) {
                    val pager = rememberPagerState { active.size }
                    HorizontalPager(
                        state = pager,
                        modifier = Modifier.fillMaxWidth(.45f),
                        userScrollEnabled = active.size > 1,
                    ) { index ->
                        val item = active[index]
                        val left =
                            Duration.between(now.withSecond(0).withNano(0), item.finish).toMinutes()
                        Column(
                            Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(labels.time(minute), color = accent, fontSize = 14.sp)
                            Text(
                                item.plan.title,
                                fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
                                fontSize = 19.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                if (item.done) stringResource(R.string.complete)
                                else stringResource(R.string.minutes_remaining, left),
                                color = accent,
                                fontSize = 14.sp,
                            )
                            if (active.size > 1)
                                Text("‹  ${index+1} / ${active.size}  ›", fontSize = 12.sp)
                        }
                    }
                }
            } else {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        if (today) labels.time(minute)
                        else stringResource(R.string.plan_count, entries.size),
                        color = if (today) accent else ink,
                        fontSize = 21.sp,
                    )
                    val next = entries.firstOrNull { it.from > minute }
                    Text(
                        when {
                            entries.isEmpty() -> stringResource(R.string.empty_schedule)
                            !today -> stringResource(R.string.done_count, entries.count { it.done })
                            next == null -> stringResource(R.string.free_time)
                            else -> stringResource(R.string.next_at, labels.time(next.from))
                        },
                        color = secondary,
                        fontSize = 14.sp,
                    )
                }
            }
        }

        if (labels.twelve)
            Options(periods, if (pm) 1 else 0, Modifier.padding(top = 8.dp).width(180.dp)) {
                select(it == 1)
            }
    }
}

// Keep the hub outside the schedule lanes and clear of the hour ticks.
private fun DrawScope.drawCurrentTimeMarker(tip: Offset, hub: Offset) {
    val unit = minOf(1.dp.toPx(), size.minDimension / 320f)
    val axis = hub - tip
    val length = axis.getDistance()
    if (length == 0f) return
    val direction = axis / length
    val side = Offset(-direction.y, direction.x) * unit
    val hand = Path().apply {
        val left = hub + side * 1.7f
        val right = hub - side * 1.7f
        moveTo(left.x, left.y)
        lineTo(tip.x, tip.y)
        lineTo(right.x, right.y)
        close()
    }

    // The light edge separates the hand from both pastel fills and completion marks.
    drawPath(hand, paper, style = Stroke(width = 2f * unit, join = StrokeJoin.Round))
    drawPath(hand, accent)
    drawCircle(paper, 6.5f * unit, hub)
    drawCircle(accent, 5f * unit, hub)
    drawCircle(paper, 2f * unit, hub)
}
