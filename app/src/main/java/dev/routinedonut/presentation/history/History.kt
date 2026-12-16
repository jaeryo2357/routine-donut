package dev.routinedonut.presentation.history

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.*
import dev.routinedonut.R
import dev.routinedonut.designsystem.component.*
import dev.routinedonut.designsystem.theme.*
import dev.routinedonut.domain.model.*
import dev.routinedonut.presentation.navigation.Screen
import dev.routinedonut.presentation.scheduleText
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth

@Composable
fun PlannerTabs(screen: Screen, onTab: (Screen) -> Unit) {
    HorizontalDivider(color = ink.copy(alpha = .08f))
    Row(Modifier.fillMaxWidth().selectableGroup()) {
        TabItems(screen, Modifier.weight(1f), onTab)
    }
}

@Composable
fun PlannerRail(screen: Screen, onTab: (Screen) -> Unit) {
    Column(
        Modifier.width(80.dp).fillMaxHeight().verticalScroll(rememberScrollState())
            .selectableGroup().padding(top = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        TabItems(screen, Modifier.fillMaxWidth(), onTab)
    }
    VerticalDivider(color = ink.copy(alpha = .08f))
}

@Composable
private fun TabItems(screen: Screen, modifier: Modifier, onTab: (Screen) -> Unit) {
    listOf(Screen.Today, Screen.History, Screen.Settings).forEach { tab ->
        val record = tab == Screen.History
        val current = screen == tab || (record && screen == Screen.Detail)
        val tint = if (current) accent else secondary
        Column(
            modifier
                .selectable(current, role = Role.Tab) { onTab(tab) }
                .padding(vertical = 9.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (tab == Screen.Settings)
                Icon(Icons.Default.Settings, null, Modifier.size(23.dp), tint = tint)
            else if (record)
                Icon(Icons.Default.DateRange, null, Modifier.size(23.dp), tint = tint)
            else
                Canvas(Modifier.size(23.dp)) {
                    drawArc(
                        tint,
                        -86f,
                        250f,
                        false,
                        style = Stroke(4.dp.toPx()),
                        size = size * .76f,
                        topLeft = center * .24f,
                    )
                    drawArc(
                        tint,
                        174f,
                        90f,
                        false,
                        style = Stroke(4.dp.toPx()),
                        size = size * .76f,
                        topLeft = center * .24f,
                    )
                }
            Text(
                if (tab == Screen.Settings) stringResource(R.string.settings)
                else if (record) stringResource(R.string.history)
                else stringResource(R.string.today),
                fontWeight = if (current) semi else null,
                color = tint,
                fontSize = 13.sp,
            )
        }
    }
}

@Composable
fun HistoryMonth(
    month: YearMonth,
    now: LocalDateTime,
    plans: List<Plan>,
    modifier: Modifier,
    onMonth: (YearMonth) -> Unit,
    onSelect: (LocalDate) -> Unit,
    selectedDay: LocalDate? = null,
) {
    val today = now.toLocalDate()
    val record =
        remember(month, now.withSecond(0).withNano(0), plans) { MonthRecord(month, now, plans) }
    Column(modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            IconButton({ onMonth(month.minusMonths(1)) }) {
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    stringResource(R.string.previous_month),
                )
            }
            Text(
                stringResource(R.string.month_title, month.year, month.monthValue),
                fontWeight = semi,
                fontSize = 17.sp,
            )
            IconButton({ onMonth(month.plusMonths(1)) }) {
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    stringResource(R.string.next_month),
                )
            }
        }
        val futureMonth = month > YearMonth.from(today)
        Column(Modifier.padding(start = 8.dp, top = 22.dp, bottom = 26.dp)) {
            Text(
                if (futureMonth) stringResource(R.string.upcoming_plans)
                else stringResource(R.string.completion_rate),
                color = secondary,
                fontSize = 14.sp,
            )
            Text(
                if (futureMonth) stringResource(R.string.upcoming_count, record.upcoming)
                else record.percent?.let { stringResource(R.string.completion_percent, it) } ?: "—",
                fontSize = 36.sp,
                lineHeight = 44.sp,
                fontWeight = semi,
                color = ink,
            )
            Text(
                if (futureMonth) stringResource(R.string.history_select)
                else if (record.due == 0) stringResource(R.string.history_empty)
                else stringResource(R.string.history_progress, record.due, record.done),
                fontSize = 15.sp,
                color = secondary,
            )
        }
        Row(Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
            stringResource(R.string.weekdays_sunday).split("|").forEach { day ->
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Text(day.toString(), fontSize = 13.sp, color = secondary)
                }
            }
        }
        repeat((record.offset + record.days.size + 6) / 7) { week ->
            Row(Modifier.fillMaxWidth()) {
                repeat(7) { weekday ->
                    val day = record.days.getOrNull(week * 7 + weekday - record.offset)
                    if (day == null) Spacer(Modifier.weight(1f))
                    else DayCell(day, today, day.date == selectedDay, Modifier.weight(1f)) {
                        onSelect(day.date)
                    }
                }
            }
        }
        if (!futureMonth)
            Text(
                stringResource(R.string.history_guide),
                Modifier.padding(horizontal = 8.dp, vertical = 22.dp),
                fontSize = 13.sp,
                lineHeight = 20.sp,
                color = secondary,
            )
    }
}

@Composable
private fun DayCell(day: DayRecord, today: LocalDate, chosen: Boolean, modifier: Modifier, select: () -> Unit) {
    val current = day.date == today
    val future = day.date > today
    val date = scheduleText().dateLabel(day.date)
    val dateDescription = if (current) stringResource(R.string.today_date, date) else date
    val progressDescription =
        when {
            future && day.upcoming > 0 -> stringResource(R.string.day_upcoming, day.upcoming)
            future -> stringResource(R.string.day_empty)
            day.due == 0 -> stringResource(R.string.day_not_started)
            else -> stringResource(R.string.day_progress, day.due, day.done)
        }
    val fraction = day.fraction
    val ringColor = if (day.done == day.due) Color(0xFF408574) else accent
    Box(
        modifier.heightIn(min = 56.dp).clickable(role = Role.Button, onClick = select).semantics(
            mergeDescendants = true
        ) {
            selected = chosen
            contentDescription = dateDescription
            stateDescription = progressDescription
        },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.widthIn(max = 42.dp).fillMaxWidth().aspectRatio(1f)) {
            val width = 3.dp.toPx()
            if (chosen) drawCircle(accent, radius = size.minDimension * .38f)
            else if (current) drawCircle(Color(0xFFF9DFDE), radius = size.minDimension * .38f)
            if (future && day.upcoming > 0) {
                drawCircle(
                    accent,
                    radius = 2.5.dp.toPx(),
                    center = center.copy(y = size.height - 4.dp.toPx()),
                )
            }
            if (day.due > 0) {
                drawCircle(
                    Color(0xFFE5DFD9),
                    radius = (size.minDimension - width) / 2,
                    style = Stroke(width),
                )
                if (day.done > 0)
                    drawArc(
                        ringColor,
                        -90f,
                        360 * fraction,
                        false,
                        topLeft = androidx.compose.ui.geometry.Offset(width / 2, width / 2),
                        size =
                            androidx.compose.ui.geometry.Size(
                                size.width - width,
                                size.height - width,
                            ),
                        style = Stroke(width, cap = StrokeCap.Round),
                    )
            }
        }
        Text(
            day.date.dayOfMonth.toString(),
            Modifier.clearAndSetSemantics {},
            fontWeight = if (current) semi else null,
            color =
                when {
                    chosen -> Color.White
                    current -> accent
                    future -> secondary
                    else -> ink
                },
            fontSize = 15.sp,
        )
    }
}
