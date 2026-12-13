package dev.routinedonut.presentation.home

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.*
import androidx.compose.ui.unit.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.ui.NavDisplay
import dev.routinedonut.designsystem.component.*
import dev.routinedonut.designsystem.theme.*
import dev.routinedonut.domain.model.*
import dev.routinedonut.presentation.editor.*
import dev.routinedonut.presentation.history.*
import dev.routinedonut.presentation.label
import dev.routinedonut.presentation.navigation.*
import dev.routinedonut.widget.refresh
import java.time.*
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.launch

@Composable
fun PlannerRoute(planner: PlannerViewModel) {
    val state by planner.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val permission =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
            refresh(context)
        }
    LaunchedEffect(planner) {
        planner.effects.collect {
            when (it) {
                PlannerEffect.Refresh -> refresh(context)
                PlannerEffect.RequestPermission ->
                    if (android.os.Build.VERSION.SDK_INT >= 33)
                        permission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                PlannerEffect.SaveFailed ->
                    android.widget.Toast.makeText(
                            context,
                            "저장하지 못했어요. 다시 시도해 주세요.",
                            android.widget.Toast.LENGTH_SHORT,
                        )
                        .show()
            }
        }
    }
    if (state.loading || state.loadFailed) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            if (state.loading) CircularProgressIndicator()
            else
                TextButton({ planner.onAction(PlannerAction.Retry) }) {
                    Text("일정을 불러오지 못했어요. 다시 시도")
                }
        }
        return
    }
    state.draft?.let { draft ->
        Editor(draft, { planner.onAction(PlannerAction.Edit(null)) }) { changed, single ->
            planner.onAction(PlannerAction.Save(changed, single))
        }
        return
    }
    NavDisplay(
        backStack = state.navigation.stack,
        onBack = { planner.onAction(PlannerAction.Back) },
        entryProvider = { screen -> NavEntry(screen) { Home(screen, state, planner::onAction) } },
    )
}

@Composable
private fun Home(screen: Screen, state: PlannerState, dispatch: (PlannerAction) -> Unit) {
    val plans = state.plans
    val now = state.now
    val today = now.toLocalDate()
    val history = screen != Screen.Today
    val month = state.navigation.month ?: YearMonth.from(today)
    val date = (if (history) state.navigation.detail else state.navigation.selected) ?: today
    fun navigate(day: LocalDate) = dispatch(PlannerAction.Select(day))
    fun add(a: Int, b: Int) {
        dispatch(PlannerAction.Edit(Draft(Plan("", date, a, b, plans.size % colors.size))))
    }
    val itemsToday = remember(plans, date) { pieces(plans, date) }
    var pendingKey by rememberSaveable(date.toEpochDay()) { mutableStateOf<String?>(null) }
    pendingKey?.let { key ->
        val draft = itemsToday.find { it.key == key }?.earlyEditDraft(now)
        if (draft == null) {
            LaunchedEffect(key) { pendingKey = null }
        } else {
            EarlyCompletionDialog(
                draft = draft,
                dismiss = { pendingKey = null },
                edit = {
                    pendingKey = null
                    dispatch(PlannerAction.Edit(draft))
                },
            )
        }
    }
    val listState = key(date) { rememberLazyListState() }
    Column(
        Modifier.safeDrawingPadding()
            .fillMaxWidth()
            .wrapContentWidth()
            .widthIn(max = 540.dp)
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        if (screen == Screen.History) {
            HistoryMonth(
                month,
                now,
                plans,
                Modifier.weight(1f),
                onMonth = { dispatch(PlannerAction.Month(it)) },
                onSelect = ::navigate,
            )
        } else {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                IconButton({ navigate(date.minusDays(1)) }) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "전날")
                }
                TextButton({
                    dispatch(if (history) PlannerAction.Back else PlannerAction.Tab(false))
                }) {
                    if (history)
                        Icon(
                            Icons.Default.DateRange,
                            "달력으로 돌아가기",
                            Modifier.padding(end = 6.dp).size(18.dp),
                        )
                    Text(dayTitle(date, today, history), fontSize = 16.sp, color = ink)
                }
                val nextDay = date.plusDays(1)
                IconButton({ navigate(nextDay) }) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, "다음 날")
                }
            }
            key(date) {
                LazyColumn(
                    Modifier.weight(1f),
                    state = listState,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    item { Donut(date, now, itemsToday, ::add) }
                    item {
                        Row(
                            Modifier.fillMaxWidth().padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                if (date == now.toLocalDate()) "오늘 일정" else "일정",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp,
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                "${itemsToday.count{it.done}} / ${itemsToday.size} 완료",
                                fontSize = 13.sp,
                                color = secondary,
                            )
                            Spacer(Modifier.weight(1f))
                            IconButton({
                                val a = now.hour * 60 + now.minute
                                add(a, (a + 60) % DAY)
                            }) {
                                Icon(Icons.Default.Add, "일정 추가")
                            }
                        }
                    }
                    if (itemsToday.isEmpty())
                        item {
                            Text(
                                "도넛을 길게 눌러 시계 방향으로 그리거나\n＋를 눌러 시간을 직접 입력해 보세요.",
                                color = secondary,
                                fontSize = 15.sp,
                            )
                        }
                    items(itemsToday, key = { it.key }) { part ->
                        val p = part.plan
                        val active = date == now.toLocalDate() && part.active(now)
                        Row(
                            Modifier.fillMaxWidth()
                                .background(
                                    if (active) colors[p.color].copy(alpha = .21f)
                                    else Color.Transparent,
                                    RoundedCornerShape(14.dp),
                                )
                                .clickable { dispatch(PlannerAction.Edit(Draft(p, part.origin))) }
                                .padding(start = 10.dp, top = 8.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            ScheduleTime(part.from, part.to)
                            Spacer(
                                Modifier.padding(horizontal = 14.dp)
                                    .size(7.dp, 28.dp)
                                    .background(colors[p.color], CircleShape)
                            )
                            Column(Modifier.weight(1f)) {
                                Text(p.title, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                                val note =
                                    listOfNotNull(
                                        if (active) "진행 중" else null,
                                        if (p.days.isNotEmpty()) p.repeatLabel() else null,
                                        if (part.origin != date) "전날부터"
                                        else if (p.start > p.end && p.end > 0)
                                            "다음 날 " + clock(p.end) + "까지"
                                        else null,
                                    )
                                if (note.isNotEmpty())
                                    Text(
                                        note.joinToString(" · "),
                                        fontSize = 12.sp,
                                        color = secondary,
                                    )
                            }
                            CompletionRing(
                                title = p.title,
                                tone = colors[p.color],
                                checked = part.done,
                                started = now >= p.at(part.origin),
                                onClick = {
                                    if (part.earlyEditDraft(LocalDateTime.now()) != null) {
                                        pendingKey = part.key
                                    } else {
                                        dispatch(PlannerAction.Toggle(part))
                                    }
                                },
                            )
                        }
                    }
                    item { Spacer(Modifier.height(24.dp)) }
                }
            }
        }
        PlannerTabs(history) { dispatch(PlannerAction.Tab(it)) }
    }
}

internal fun dayTitle(date: LocalDate, today: LocalDate, history: Boolean): String {
    if (!history && date == today) return "오늘"
    val pattern = if (history) "yyyy년 M월 d일 (E)" else "M월 d일 EEEE"
    return date.format(DateTimeFormatter.ofPattern(pattern, Locale.KOREAN))
}

internal fun Piece.earlyEditDraft(now: LocalDateTime): Draft? =
    if (now < plan.at(origin)) Draft(plan, origin) else null

@Composable
private fun EarlyCompletionDialog(draft: Draft, dismiss: () -> Unit, edit: () -> Unit) {
    AlertDialog(
        onDismissRequest = dismiss,
        containerColor = paper,
        title = {
            Text(
                "일정이 시작해야 완료할 수 있어요!",
                fontFamily = appFont,
                fontWeight = semi,
                fontSize = 18.sp,
                lineHeight = 25.sp,
                color = ink,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(draft.plan.title, fontFamily = appFont, fontWeight = semi, color = ink)
                Text(
                    "${requireNotNull(draft.origin).label()} ${clock(draft.plan.start)} 시작",
                    fontFamily = appFont,
                    color = secondary,
                )
                Text(
                    "일정을 수정할까요?",
                    modifier = Modifier.padding(top = 8.dp),
                    fontFamily = appFont,
                    color = ink,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = dismiss) { Text("닫기", fontFamily = appFont, color = secondary) }
        },
        confirmButton = {
            TextButton(onClick = edit) {
                Text("일정 수정", fontFamily = appFont, fontWeight = semi, color = accent)
            }
        },
    )
}
