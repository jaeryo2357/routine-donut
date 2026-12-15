package dev.routinedonut.presentation.editor

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.relocation.*
import androidx.compose.foundation.shape.*
import androidx.compose.foundation.text.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.*
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import dev.routinedonut.R
import dev.routinedonut.designsystem.component.*
import dev.routinedonut.designsystem.theme.*
import dev.routinedonut.domain.model.*
import dev.routinedonut.presentation.scheduleText
import dev.routinedonut.presentation.settings.Options
import java.time.LocalDate

data class Draft(val plan: Plan, val origin: LocalDate? = null)

@Composable
private fun TimeField(
    end: Boolean,
    value: String,
    update: (String) -> Unit,
    modifier: Modifier,
    invalid: Boolean,
) {
    val focus = LocalFocusManager.current
    var focused by remember { mutableStateOf(false) }
    var field by remember { mutableStateOf(TextFieldValue(value, TextRange(value.length))) }
    val style =
        TextStyle(
            fontFamily = appFont,
            fontWeight = semi,
            fontSize = 24.sp,
            textAlign = TextAlign.Center,
            color = ink,
        )
    val label = stringResource(if (end) R.string.end_label else R.string.start_label)
    val description = stringResource(R.string.time_description, label)
    BasicTextField(
        field.copy(text = value),
        { next ->
            if (next.text.length <= 5 && next.text.all { it in '0'..'9' || it == ':' }) {
                field = next
                update(next.text)
            }
        },
        modifier
            .onFocusChanged {
                focused = it.isFocused
                if (focused) field = TextFieldValue(value, TextRange(0, value.length))
                else parseClock(value)?.let { v -> update(clock(v)) }
            }
            .semantics { contentDescription = description },
        singleLine = true,
        textStyle = style,
        cursorBrush = SolidColor(accent),
        keyboardOptions =
            KeyboardOptions(
                keyboardType = KeyboardType.Number,
                imeAction = if (end) ImeAction.Done else ImeAction.Next,
            ),
        keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
        decorationBox = { inner ->
            Column(
                Modifier.background(
                        if (focused) Color.White else Color.Transparent,
                        RoundedCornerShape(16.dp),
                    )
                    .padding(vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(label, color = if (invalid) errorColor else if (focused) accent else secondary, fontSize = 13.sp)
                Spacer(Modifier.height(5.dp))
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    if (value.isEmpty())
                        Text(
                            if (
                                dev.routinedonut.presentation.settings.LocalPlannerSettings.current
                                    .twelve
                            )
                                "12:00"
                            else "00:00",
                            style = style,
                            color = secondary,
                        )
                    inner()
                }
            }
        },
    )
}

@Composable
internal fun EditorError(message: String, modifier: Modifier = Modifier) {
    Text(
        message,
        modifier.padding(bottom = 8.dp).semantics { liveRegion = LiveRegionMode.Polite },
        fontSize = 12.sp,
        lineHeight = 17.sp,
        color = errorColor,
    )
}

private val daysSaver = Saver<Set<Int>, IntArray>(
    save = { it.toIntArray() },
    restore = { it.toSet() },
)

private val errorColor = Color(0xFFB44740)

@Composable
fun Editor(draft: Draft, saving: Boolean, close: () -> Unit, save: (Plan?, Boolean) -> Unit) {
    val labels = scheduleText()
    val nameLabel = stringResource(R.string.plan_name)
    val colorNames = stringArrayResource(R.array.plan_color_names)
    val twelve = labels.twelve
    val p = draft.plan
    val date = draft.origin ?: p.first
    var name by rememberSaveable { mutableStateOf(p.title) }
    var start by rememberSaveable { mutableStateOf(inputTime(p.start, twelve)) }
    var end by rememberSaveable { mutableStateOf(inputTime(p.end, twelve)) }
    var color by rememberSaveable { mutableIntStateOf(p.color) }
    var days by rememberSaveable(stateSaver = daysSaver) { mutableStateOf(p.days) }
    var cadence by rememberSaveable {
        mutableIntStateOf(if (p.days.isEmpty()) 0 else if (p.everyOtherWeek) 2 else 1)
    }
    var delete by remember { mutableStateOf(false) }
    var discard by remember { mutableStateOf(false) }
    val editing = draft.origin != null
    val targets = remember { EditorField.entries.associateWith { FocusRequester() } }
    val nameFocus = targets.getValue(EditorField.Name)
    var focusOnOpen by rememberSaveable { mutableStateOf(!editing) }
    LaunchedEffect(Unit) {
        if (focusOnOpen) {
            nameFocus.requestFocus()
            focusOnOpen = false
        }
    }
    val recurring = editing && p.days.isNotEmpty()
    var single by rememberSaveable { mutableStateOf(recurring) }
    var startPm by rememberSaveable { mutableStateOf(p.start >= NOON) }
    var endPm by rememberSaveable { mutableStateOf(p.end >= NOON) }
    val a = parseInputTime(start, twelve, startPm)
    val b = parseInputTime(end, twelve, endPm)
    val schedule =
        remember(days, cadence, date, p) {
            p.copy(
                days = if (cadence == 0) emptySet() else days,
                everyOtherWeek = cadence == 2,
                anchor = if (cadence == 2 && !p.everyOtherWeek) date else p.anchor,
            )
        }
    val errors = validateEditor(name, a, b, !single && cadence != 0, days)
    val tone = colors[color]
    val focus = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val scroll = rememberScrollState()
    val timeError = remember { BringIntoViewRequester() }
    var attempts by rememberSaveable { mutableIntStateOf(0) }
    val showErrors = attempts > 0

    // A correction should clear the message without moving focus to another field.
    LaunchedEffect(attempts) {
        if (!showErrors) return@LaunchedEffect
        val field = errors.first ?: return@LaunchedEffect
        if (field == EditorField.Days) focus.clearFocus()
        targets.getValue(field).requestFocus()
        if (field != EditorField.Days) keyboard?.show()
        withFrameNanos { }
        when (field) {
            EditorField.Name -> scroll.animateScrollTo(0)
            EditorField.Start, EditorField.End -> timeError.bringIntoView()
            EditorField.Days -> scroll.animateScrollTo(scroll.maxValue)
        }
    }
    fun exit() {
        if (
            name != p.title ||
                a != p.start ||
                b != p.end ||
                color != p.color ||
                (!single && schedule != p)
        )
            discard = true
        else close()
    }
    BackHandler { exit() }
    Column(
        Modifier.safeDrawingPadding()
            .imePadding()
            .fillMaxWidth()
            .wrapContentWidth()
            .widthIn(max = 520.dp)
            .fillMaxWidth()
            .padding(horizontal = 18.dp)
    ) {
        PageHeader(
            if (editing) stringResource(R.string.edit_plan) else stringResource(R.string.new_plan),
            ::exit,
        ) {
            if (editing)
                IconButton({ delete = true }) {
                    Icon(
                        Icons.Default.Delete,
                        stringResource(R.string.delete_plan),
                        tint = secondary,
                    )
                }
        }
        Column(
            Modifier.weight(1f).verticalScroll(scroll).padding(horizontal = 3.dp)
        ) {
            Spacer(Modifier.height(18.dp))
            Text(labels.dateLabel(date), fontSize = 14.sp, color = secondary)
            Row(
                Modifier.fillMaxWidth().padding(vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Canvas(Modifier.size(26.dp)) {
                    drawCircle(tone)
                    drawCircle(paper, radius = size.width * .23f)
                }
                Spacer(Modifier.width(12.dp))
                BasicTextField(
                    name,
                    { name = it.take(80) },
                    Modifier.weight(1f)
                        .heightIn(min = 48.dp)
                        .focusRequester(nameFocus)
                        .semantics { contentDescription = nameLabel },
                    textStyle =
                        TextStyle(
                            fontFamily = appFont,
                            fontSize = 24.sp,
                            fontWeight = semi,
                            color = ink,
                        ),
                    singleLine = true,
                    cursorBrush = SolidColor(accent),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
                    decorationBox = { inner ->
                        Box(contentAlignment = Alignment.CenterStart) {
                            if (name.isEmpty())
                                Text(
                                    stringResource(R.string.plan_name_hint),
                                    fontSize = 24.sp,
                                    fontWeight = semi,
                                    color = secondary,
                                )
                            inner()
                        }
                    },
                )
            }
            if (showErrors && errors.missingName)
                EditorError(stringResource(R.string.plan_name_required), Modifier.padding(start = 38.dp))
            Row(
                Modifier.fillMaxWidth()
                    .background(tone.copy(alpha = .28f), RoundedCornerShape(22.dp))
                    .padding(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val periods = listOf(stringResource(R.string.am), stringResource(R.string.pm))
                Column(Modifier.weight(1f)) {
                    if (twelve)
                        Options(periods, if (startPm) 1 else 0, Modifier.fillMaxWidth()) {
                            startPm = it == 1
                        }
                    TimeField(
                        false,
                        start,
                        { start = it },
                        Modifier.fillMaxWidth().focusRequester(targets.getValue(EditorField.Start)),
                        invalid = showErrors && errors.invalidStart,
                    )
                }
                Text("→", fontSize = 20.sp, color = secondary)
                Column(Modifier.weight(1f)) {
                    if (twelve)
                        Options(periods, if (endPm) 1 else 0, Modifier.fillMaxWidth()) {
                            endPm = it == 1
                        }
                    TimeField(
                        true,
                        end,
                        { end = it },
                        Modifier.fillMaxWidth().focusRequester(targets.getValue(EditorField.End)),
                        invalid = showErrors && (errors.invalidEnd || errors.equalTimes),
                    )
                }
            }
            val timeCaption = Modifier.padding(top = 10.dp).align(Alignment.CenterHorizontally)
            if (a != null && b != null && a != b) {
                val duration = labels.durationText(a, b)
                Text(
                    if (b < a) stringResource(R.string.time_overnight, duration) else duration,
                    timeCaption,
                    fontSize = 14.sp,
                    color = secondary,
                )
            } else if (showErrors) {
                EditorError(
                    stringResource(
                        when {
                            errors.equalTimes -> R.string.time_equal
                            twelve -> R.string.time_invalid_half
                            else -> R.string.time_invalid
                        }
                    ),
                    timeCaption.bringIntoViewRequester(timeError),
                )
            } else {
                Spacer(Modifier.height(30.dp))
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                listOf(15, 30, 60, 90).forEach { n ->
                    TextButton(
                        {
                            focus.clearFocus()
                            if (a != null) {
                                val target = (a + n) % DAY
                                end = inputTime(target, twelve)
                                endPm = target >= NOON
                            }
                        },
                        enabled = a != null,
                    ) {
                        Text(
                            if (n == 60) stringResource(R.string.duration_hours, 1)
                            else stringResource(R.string.duration_minutes, n),
                            fontFamily = appFont,
                            color = if (a != null && b == (a + n) % DAY) accent else secondary,
                        )
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            Text(stringResource(R.string.plan_color), fontWeight = semi)
            Row(Modifier.padding(vertical = 10.dp)) {
                colors.forEachIndexed { i, c ->
                    Box(
                        Modifier.weight(1f)
                            .height(48.dp)
                            .semantics {
                                contentDescription = colorNames[i]
                                selected = i == color
                            }
                            .clickable { color = i },
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            Modifier.size(36.dp).background(c, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (i == color)
                                Icon(Icons.Default.Check, null, Modifier.size(20.dp), tint = ink)
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            if (recurring) {
                Text(stringResource(R.string.edit_scope), fontWeight = semi)
                Row(
                    Modifier.padding(vertical = 10.dp)
                        .background(Color(0xFFF2EEE9), RoundedCornerShape(15.dp))
                        .padding(4.dp)
                ) {
                    listOf(true, false).forEach { one ->
                        Box(
                            Modifier.weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (one == single) Color.White else Color.Transparent)
                                .semantics { selected = one == single }
                                .clickable { single = one },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                if (one) stringResource(R.string.scope_single)
                                else stringResource(R.string.scope_all),
                                fontSize = 15.sp,
                                fontWeight = if (one == single) semi else FontWeight.Normal,
                            )
                        }
                    }
                }
            }
            if (!single) {
                RepeatPicker(
                    schedule,
                    date,
                    recurring,
                    cadence,
                    tone,
                    daysFocus = targets.getValue(EditorField.Days),
                    showError = showErrors && errors.missingDays,
                    onCadence = { value ->
                        focus.clearFocus()
                        if (value != 0 && days.isEmpty()) days = setOf(date.dayOfWeek.value)
                        cadence = value
                    },
                    onDays = { days = it },
                )
            }
            Spacer(Modifier.height(16.dp))
        }
        PrimaryAction(
            if (editing) stringResource(R.string.save_changes)
            else stringResource(R.string.add_plan),
            enabled = !saving,
        ) {
            if (errors.first == null && a != null && b != null) {
                save(schedule.copy(title = name.trim(), start = a, end = b, color = color), single)
            } else {
                attempts++
            }
        }
    }
    if (discard || delete)
        AlertDialog(
            onDismissRequest = {
                discard = false
                delete = false
            },
            containerColor = paper,
            title = {
                Text(
                    if (discard) stringResource(R.string.discard_title)
                    else if (single) stringResource(R.string.delete_single)
                    else if (recurring) stringResource(R.string.delete_series)
                    else stringResource(R.string.delete_title),
                    fontFamily = appFont,
                    fontSize = 18.sp,
                    fontWeight = semi,
                )
            },
            text = {
                Text(
                    if (discard) stringResource(R.string.discard_message)
                    else if (recurring && !single) stringResource(R.string.delete_warning)
                    else p.title,
                    fontFamily = appFont,
                )
            },
            confirmButton = {
                TextButton({
                    if (discard) {
                        discard = false
                        close()
                    } else {
                        delete = false
                        save(null, single)
                    }
                }) {
                    Text(
                        if (discard) stringResource(R.string.discard)
                        else stringResource(R.string.delete),
                        color = Color(0xFFA23131),
                    )
                }
            },
            dismissButton = {
                TextButton({
                    discard = false
                    delete = false
                }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
}
