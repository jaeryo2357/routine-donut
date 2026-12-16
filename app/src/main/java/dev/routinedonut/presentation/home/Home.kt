package dev.routinedonut.presentation.home

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.*
import androidx.compose.ui.unit.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.ui.NavDisplay
import dev.routinedonut.R
import dev.routinedonut.data.localized
import dev.routinedonut.designsystem.component.*
import dev.routinedonut.designsystem.theme.*
import dev.routinedonut.domain.model.*
import dev.routinedonut.presentation.editor.*
import dev.routinedonut.presentation.history.*
import dev.routinedonut.presentation.navigation.*
import dev.routinedonut.presentation.scheduleText
import dev.routinedonut.presentation.settings.*
import dev.routinedonut.widget.refresh
import java.time.*
import kotlinx.coroutines.launch

@Composable
fun PlannerRoute(planner: PlannerViewModel) {
    val settings by planner.settings.collectAsStateWithLifecycle()
    val preferences = settings ?: return
    val base = LocalContext.current
    val config = androidx.compose.ui.platform.LocalConfiguration.current
    val localized =
        remember(base, config, preferences.language) {
            val translated = base.localized(preferences)
            if (translated === base) base
            else
                object : android.content.ContextWrapper(base) {
                    override fun getResources() = translated.resources
                }
        }
    CompositionLocalProvider(
        LocalContext provides localized,
        androidx.compose.ui.platform.LocalConfiguration provides localized.resources.configuration,
        LocalPlannerSettings provides preferences,
    ) {
        PlannerContent(planner)
    }
}

@Composable
private fun PlannerContent(planner: PlannerViewModel) {
    val state by planner.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val permission =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
            refresh(context)
        }
    LaunchedEffect(planner, context) {
        planner.effects.collect {
            when (it) {
                PlannerEffect.Refresh -> refresh(context)
                PlannerEffect.RequestPermission ->
                    if (android.os.Build.VERSION.SDK_INT >= 33)
                        permission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                PlannerEffect.SaveFailed ->
                    android.widget.Toast.makeText(
                            context,
                            R.string.home_save_error,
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
                    Text(stringResource(R.string.home_retry))
                }
        }
        return
    }
    // The outgoing entry still draws after the ViewModel clears its draft.
    val editorDraft = state.draft
    val window = currentWindowAdaptiveInfo().windowSizeClass
    val split = window.isWidthAtLeastBreakpoint(600)
    val rail = window.isWidthAtLeastBreakpoint(840)
    NavDisplay(
        backStack = state.visibleScreens(split),
        onBack = {
            // The editor handles back itself to confirm discarding unsaved changes.
            if (state.draft == null) {
                planner.onAction(
                    if (split && state.navigation.history) PlannerAction.LeaveSplitHistory
                    else PlannerAction.Back
                )
            }
        },
        entryProvider = { screen ->
            NavEntry(
                key = screen,
                contentKey = screen.name,
                metadata = screen.transitionMetadata(),
            ) {
                Surface(Modifier.fillMaxSize(), color = paper) {
                    if (screen == Screen.Editor) {
                        Editor(
                            checkNotNull(editorDraft),
                            state.saving,
                            { planner.onAction(PlannerAction.Edit(null)) },
                        ) { changed, single ->
                            planner.onAction(PlannerAction.Save(changed, single))
                        }
                    } else {
                        Home(screen, state, split, rail, planner::onAction)
                    }
                }
            }
        },
    )
}

@Composable
private fun Home(
    screen: Screen,
    state: PlannerState,
    split: Boolean,
    rail: Boolean,
    dispatch: (PlannerAction) -> Unit,
) {
    val today = state.now.toLocalDate()
    val month = state.navigation.month ?: YearMonth.from(today)
    val showCalendar = screen == Screen.History
    val selectedDay = state.navigation.historyDate(today)
    fun tab(target: Screen) {
        dispatch(
            if (target == Screen.Settings) PlannerAction.Settings
            else PlannerAction.Tab(target == Screen.History)
        )
    }
    Row(Modifier.fillMaxSize().safeDrawingPadding()) {
        if (rail) PlannerRail(screen, ::tab)
        val maxWidth = if (split && screen != Screen.Settings) 1080.dp else 540.dp
        Column(
            Modifier.weight(1f).wrapContentWidth().widthIn(max = maxWidth)
                .fillMaxWidth().padding(horizontal = 16.dp)
        ) {
            Row(Modifier.weight(1f).fillMaxWidth()) {
                if (screen == Screen.Settings) {
                    SettingsScreen(Modifier.weight(1f)) { dispatch(PlannerAction.ChangeSettings(it)) }
                } else {
                    if (showCalendar) {
                        HistoryMonth(
                            month,
                            state.now,
                            state.plans,
                            Modifier.weight(1f),
                            onMonth = { dispatch(PlannerAction.Month(it)) },
                            onSelect = { dispatch(PlannerAction.Select(it)) },
                            selectedDay = if (split) selectedDay else null,
                        )
                        if (split) PaneDivider()
                    }
                    if (!showCalendar || split) {
                        DaySchedule(screen, state, split, Modifier.weight(1f), dispatch)
                    }
                }
            }
            if (!rail) PlannerTabs(screen, ::tab)
        }
    }
}

@Composable
private fun PaneDivider() {
    VerticalDivider(Modifier.padding(horizontal = 12.dp, vertical = 16.dp), color = ink.copy(alpha = .08f))
}

@Composable
private fun DaySchedule(
    screen: Screen,
    state: PlannerState,
    split: Boolean,
    modifier: Modifier,
    dispatch: (PlannerAction) -> Unit,
) {
    val labels = scheduleText()
    val plans = state.plans
    val now = state.now
    val today = now.toLocalDate()
    var afternoon by
        rememberSaveable(today.toEpochDay(), now.hour >= 12, labels.twelve) {
            mutableStateOf(now.hour >= 12)
        }
    val history = screen != Screen.Today
    val separateDial = split && !history
    val date =
        if (screen == Screen.Detail) {
            // Keep the last viewed date on screen until the pop animation finishes.
            val detail = state.navigation.detail
            var lastDate by remember { mutableStateOf(detail ?: today) }
            if (detail != null) SideEffect { lastDate = detail }
            detail ?: lastDate
        } else if (history) state.navigation.historyDate(today)
        else state.navigation.selected ?: today
    fun navigate(day: LocalDate) = dispatch(PlannerAction.Select(day))
    fun edit(piece: Piece) = dispatch(PlannerAction.Edit(Draft(piece.plan, piece.origin)))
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
    val swipe = Modifier.daySwipe(date, ::navigate)
    val dial: @Composable () -> Unit = {
        Donut(date, now, itemsToday, afternoon, { afternoon = it }, ::add, ::edit)
    }
    Column(modifier.fillMaxHeight()) {
        Row(
            Modifier.fillMaxWidth().then(swipe),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            IconButton({ navigate(date.minusDays(1)) }) {
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    stringResource(R.string.previous_day),
                )
            }
            TextButton(onClick = {
                dispatch(when {
                    !history -> PlannerAction.Tab(false)
                    split -> PlannerAction.Select(today)
                    else -> PlannerAction.Back
                })
            }, modifier = Modifier.weight(1f)) {
                if (history && !split)
                    Icon(
                        Icons.Default.DateRange,
                        stringResource(R.string.back_to_calendar),
                        Modifier.padding(end = 6.dp).size(18.dp),
                    )
                Text(labels.dayTitle(date, today, history), fontSize = 16.sp, color = ink)
            }
            val nextDay = date.plusDays(1)
            IconButton({ navigate(nextDay) }) {
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    stringResource(R.string.next_day),
                )
            }
        }
        Row(Modifier.weight(1f).fillMaxWidth()) {
            if (separateDial) {
                BoxWithConstraints(
                    Modifier.weight(1f).fillMaxHeight().then(swipe),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    val room = maxHeight - if (labels.twelve) 56.dp else 0.dp
                    Column(
                        Modifier.widthIn(max = room.coerceIn(236.dp, 372.dp))
                            .verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) { dial() }
                }
                PaneDivider()
            }
            key(date, separateDial) {
                LazyColumn(
                    Modifier.weight(1f).fillMaxHeight().then(swipe),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    if (!separateDial) item { dial() }
                    item {
                        Row(
                            Modifier.fillMaxWidth().padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                if (date == now.toLocalDate()) stringResource(R.string.today_plans)
                                else stringResource(R.string.plans),
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp,
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                stringResource(
                                    R.string.home_progress,
                                    itemsToday.count { it.done },
                                    itemsToday.size,
                                ),
                                fontSize = 13.sp,
                                color = secondary,
                            )
                            Spacer(Modifier.weight(1f))
                            IconButton({
                                val a =
                                    now.hour * 60 +
                                        now.minute +
                                        if (labels.twelve && afternoon != (now.hour >= 12))
                                            (if (afternoon) NOON else -NOON)
                                        else 0
                                add(a, (a + 60) % DAY)
                            }) {
                                Icon(Icons.Default.Add, stringResource(R.string.add_plan))
                            }
                        }
                    }
                    if (itemsToday.isEmpty())
                        item {
                            Text(
                                stringResource(R.string.home_empty),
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
                                .clickable { edit(part) }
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
                                        if (active) stringResource(R.string.in_progress) else null,
                                        if (p.days.isNotEmpty()) labels.repeatLabel(p) else null,
                                        if (part.origin != date)
                                            stringResource(R.string.from_yesterday)
                                        else if (p.start > p.end && p.end > 0)
                                            stringResource(
                                                R.string.until_tomorrow,
                                                labels.time(p.end),
                                            )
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
    }
}

private fun Modifier.daySwipe(date: LocalDate, navigate: (LocalDate) -> Unit) =
    pointerInput(date) {
        val threshold = 48.dp.toPx()
        var distance = 0f
        detectHorizontalDragGestures(
            onDragStart = { distance = 0f },
            onDragEnd = { date.swipeTarget(distance, threshold)?.let(navigate) },
        ) { change, dx ->
            change.consume()
            distance += dx
        }
    }

internal fun LocalDate.swipeTarget(distance: Float, threshold: Float): LocalDate? =
    when {
        distance <= -threshold -> plusDays(1)
        distance >= threshold -> minusDays(1)
        else -> null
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
                stringResource(R.string.early_title),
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
                    stringResource(
                        R.string.early_start,
                        scheduleText().dateLabel(requireNotNull(draft.origin)),
                        scheduleText().time(draft.plan.start),
                    ),
                    fontFamily = appFont,
                    color = secondary,
                )
                Text(
                    stringResource(R.string.early_edit),
                    modifier = Modifier.padding(top = 8.dp),
                    fontFamily = appFont,
                    color = ink,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = dismiss) {
                Text(stringResource(R.string.close), fontFamily = appFont, color = secondary)
            }
        },
        confirmButton = {
            TextButton(onClick = edit) {
                Text(
                    stringResource(R.string.edit_plan),
                    fontFamily = appFont,
                    fontWeight = semi,
                    color = accent,
                )
            }
        },
    )
}
