package dev.routinedonut

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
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
import java.time.*
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.delay

val appFont =
    FontFamily(Font(R.font.pretendard), Font(R.font.pretendard_semibold, FontWeight.SemiBold))

class MainActivity : ComponentActivity() {
    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        // The app always paints a light surface, even when the device uses dark mode.
        val lightBar =
            SystemBarStyle.light(
                scrim = android.graphics.Color.TRANSPARENT,
                darkScrim = android.graphics.Color.BLACK,
            )
        enableEdgeToEdge(statusBarStyle = lightBar, navigationBarStyle = lightBar)
        val store = Store(this)
        refresh(this)
        setContent {
            MaterialTheme(
                colorScheme =
                    lightColorScheme(
                        primary = accent,
                        background = paper,
                        surface = paper,
                        onSurface = ink,
                    )
            ) {
                Surface(Modifier.fillMaxSize()) {
                    ProvideTextStyle(LocalTextStyle.current.copy(fontFamily = appFont)) {
                        Home(store)
                    }
                }
            }
        }
    }
}

@Composable
fun Home(store: Store) {
    val context = LocalContext.current
    val permission =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
            refresh(context)
        }
    var now by remember { mutableStateOf(LocalDateTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = LocalDateTime.now()
            delay(1000L * (60 - now.second))
        }
    }
    var selected by rememberSaveable { mutableStateOf<Long?>(null) }
    var history by rememberSaveable { mutableStateOf(false) }
    var detail by rememberSaveable { mutableStateOf<Long?>(null) }
    var monthStart by rememberSaveable { mutableStateOf<Long?>(null) }
    val today = now.toLocalDate()
    val month = YearMonth.from(monthStart?.let(LocalDate::ofEpochDay) ?: today)
    val date = (if (history) detail else selected)?.let(LocalDate::ofEpochDay) ?: today
    fun navigate(day: LocalDate) {
        if (history) {
            if (!canOpenHistory(day, today)) return
            detail = day.toEpochDay()
            monthStart = day.withDayOfMonth(1).toEpochDay()
        } else selected = day.toEpochDay()
    }
    fun back() {
        if (detail != null) detail = null else history = false
    }
    var plans by remember { mutableStateOf(store.load()) }
    fun update(list: List<Plan>) {
        store.save(list)
        refresh(context)
        if (plans.isEmpty() && list.isNotEmpty() && android.os.Build.VERSION.SDK_INT >= 33)
            permission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
        plans = list
    }
    val itemsToday = remember(plans, date) { pieces(plans, date) }
    val listState = key(date) { rememberLazyListState() }
    var draft by remember { mutableStateOf<Draft?>(null) }

    fun add(a: Int, b: Int) {
        draft = Draft(Plan("", date, a, b, plans.size % colors.size))
    }
    draft?.let { d ->
        Editor(d, { draft = null }) { changed, single ->
            val remaining = plans.filterNot { it.id == d.plan.id }
            if (single) {
                val origin = d.origin!!
                val old = d.plan.copy(except = d.plan.except + origin)
                val replacement =
                    changed?.let {
                        Plan(
                            it.title,
                            origin,
                            it.start,
                            it.end,
                            it.color,
                            completed = it.completed.filter { day -> day == origin }.toSet(),
                        )
                    }
                update(remaining + old + listOfNotNull(replacement))
            } else update(remaining + listOfNotNull(changed))
            draft = null
        }
        return
    }
    BackHandler(enabled = history) { back() }
    Column(
        Modifier.safeDrawingPadding()
            .fillMaxWidth()
            .wrapContentWidth()
            .widthIn(max = 540.dp)
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        if (history && detail == null) {
            HistoryMonth(
                month,
                now,
                plans,
                Modifier.weight(1f),
                onMonth = { monthStart = it.atDay(1).toEpochDay() },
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
                TextButton({ if (history) back() else selected = null }) {
                    if (history)
                        Icon(
                            Icons.Default.DateRange,
                            "달력으로 돌아가기",
                            Modifier.padding(end = 6.dp).size(18.dp),
                        )
                    Text(
                        dayTitle(date, today, history),
                        fontSize = 16.sp,
                        color = ink,
                    )
                }
                val nextDay = date.plusDays(1)
                IconButton(
                    { navigate(nextDay) },
                    enabled = !history || canOpenHistory(nextDay, today),
                ) {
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
                                .clickable { draft = Draft(p, part.origin) }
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
                                        if (p.days.isNotEmpty())
                                            "매주 " +
                                                "월화수목금토일".filterIndexed { i, _ -> i + 1 in p.days }
                                        else null,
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
                                onToggle = {
                                    update(
                                        plans.map {
                                            if (it.id == p.id)
                                                it.toggle(part.origin, LocalDateTime.now())
                                            else it
                                        }
                                    )
                                },
                                enabled = now >= p.at(part.origin),
                            )
                        }
                    }
                    item { Spacer(Modifier.height(24.dp)) }
                }
            }
        }
        PlannerTabs(history) { showHistory ->
            if (!showHistory) selected = null
            if (history && showHistory && detail == null) monthStart = null
            detail = null
            history = showHistory
        }
    }
}

internal fun dayTitle(date: LocalDate, today: LocalDate, history: Boolean): String {
    if (!history && date == today) return "오늘"
    val pattern = if (history) "yyyy년 M월 d일 (E)" else "M월 d일 EEEE"
    return date.format(DateTimeFormatter.ofPattern(pattern, Locale.KOREAN))
}
