package dev.routinedonut

import dev.routinedonut.domain.model.*

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import kotlin.math.*

val colors =
    listOf(0xFFC4B6EC, 0xFFF4B6BD, 0xFFAAD9C6, 0xFFFFD19F, 0xFFA7CEEA, 0xFFE5CF8A).map { Color(it) }
val ink = Color(0xFF382C29)
val accent = Color(0xFF9D4658)
val secondary = Color(0xFF6C605B)
val paper = Color(0xFFFFFCF8)

@Composable
fun Donut(date: LocalDate, now: LocalDateTime, entries: List<Piece>, create: (Int, Int) -> Unit) {
    val today = date == now.toLocalDate()
    val minute = now.hour * 60 + now.minute
    val active = entries.filter { today && it.active(now) }
    val lanes = (entries.maxOfOrNull { it.lane } ?: 0) + 1
    var selection by remember(date) { mutableStateOf<Pair<Int, Int>?>(null) }
    val onCreate by rememberUpdatedState(create)
    Box(
        Modifier.widthIn(max = 372.dp).fillMaxWidth().aspectRatio(1f),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(
            Modifier.fillMaxSize()
                .semantics { contentDescription = "24시간 시간표. 길게 누르고 시계 방향으로 드래그해 일정 추가" }
                .pointerInput(date) {
                    val c = Offset(size.width / 2f, size.height / 2f)
                    fun time(p: Offset) = polarMinute(p.x - c.x, p.y - c.y)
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
                            selection = it.first to time(change.position)
                        }
                    }
                }
        ) {
            val w = size.width
            val band = w * .181f / lanes
            fun point(m: Int, radius: Float): Offset {
                val angle = m * 2 * PI / DAY
                return center + Offset(sin(angle).toFloat(), -cos(angle).toFloat()) * radius
            }
            fun arc(start: Int, duration: Int, r: Float, stroke: Float, color: Color) {
                val gap = min(.9f, duration * .04f)
                drawArc(
                    color,
                    start / 4f - 90 + gap / 2,
                    duration / 4f - gap,
                    false,
                    center - Offset(r, r),
                    Size(2 * r, 2 * r),
                    style = Stroke(stroke),
                )
            }
            drawCircle(Color(0xFFF2E4D7), w * .337f, style = Stroke(w * .194f))
            drawCircle(Color(0xFFFBF1E7), w * .337f, style = Stroke(w * .18f))
            for (h in 0..23) {
                if (h % 6 != 0)
                    drawLine(
                        Color(0xFFBDB5AF),
                        point(h * 60, w * .448f),
                        point(h * 60, w * .461f),
                        1.dp.toPx(),
                    )
            }
            entries.forEach { item ->
                val radius = w * .428f - band * (item.lane + .5f)
                val duration = item.to - item.from
                val width = (band - 1.5.dp.toPx()).coerceAtLeast(band * .75f)
                arc(item.from, duration, radius, width, colors[item.plan.color])
                if (item.done && band > 7.dp.toPx()) {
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
                drawLine(
                    ink,
                    point(minute, w * .245f),
                    point(minute, w * .444f),
                    2.dp.toPx(),
                    StrokeCap.Round,
                )
                drawCircle(ink, 4.dp.toPx(), point(minute, w * .245f))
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
                    listOf("00", "06", "12", "18")[i],
                    Modifier.align(align),
                    fontSize = 12.sp,
                    color = secondary,
                )
            }
        val pick = selection
        if (pick != null) {
            Text(clock(pick.first) + " – " + clock(pick.second), fontSize = 16.sp)
        } else if (active.isNotEmpty()) {
            key(active.map { it.key }) {
                val pager = rememberPagerState { active.size }
                HorizontalPager(pager, Modifier.fillMaxWidth(.45f)) { index ->
                    val item = active[index]
                    val left =
                        Duration.between(now.withSecond(0).withNano(0), item.finish).toMinutes()
                    Column(
                        Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(clock(minute), color = secondary, fontSize = 14.sp)
                        Text(
                            item.plan.title,
                            fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
                            fontSize = 19.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            if (item.done) "완료" else "${left}분 남음",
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
                Text(if (today) clock(minute) else "${entries.size}개 일정", fontSize = 21.sp)
                val next = entries.firstOrNull { it.from > minute }
                Text(
                    when {
                        entries.isEmpty() -> "빈 시간표"
                        !today -> "${entries.count { it.done }}개 완료"
                        next == null -> "자유 시간"
                        else -> "다음 " + clock(next.from)
                    },
                    color = secondary,
                    fontSize = 14.sp,
                )
            }
        }
    }
}
