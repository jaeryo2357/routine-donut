package dev.routinedonut.presentation.editor

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.foundation.text.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import dev.routinedonut.*
import dev.routinedonut.domain.model.*
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

data class Draft(val plan: Plan, val origin: LocalDate? = null)

val semi = FontWeight.SemiBold

fun LocalDate.label() = format(DateTimeFormatter.ofPattern("M월 d일 (E)", Locale.KOREAN))

@Composable
fun PageHeader(title: String, close: () -> Unit, trailing: @Composable () -> Unit = {}) {
    Box(Modifier.fillMaxWidth().heightIn(min = 56.dp), contentAlignment = Alignment.Center) {
        IconButton(close, Modifier.align(Alignment.CenterStart)) { Icon(Icons.Default.Close, "닫기") }
        Text(title, fontWeight = semi, fontSize = 16.sp)
        Box(Modifier.align(Alignment.CenterEnd)) { trailing() }
    }
}

@Composable
fun PrimaryAction(text: String, enabled: Boolean, action: () -> Unit) {
    Button(
        action,
        Modifier.fillMaxWidth().padding(vertical = 10.dp).heightIn(min = 54.dp),
        enabled = enabled,
        shape = RoundedCornerShape(18.dp),
        colors = ButtonDefaults.buttonColors(containerColor = ink, contentColor = Color.White),
    ) {
        Text(text, fontFamily = appFont, fontWeight = semi, fontSize = 16.sp)
    }
}

@Composable
private fun TimeField(label: String, value: String, update: (String) -> Unit, modifier: Modifier) {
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
    val end = label == "종료"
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
            .semantics { contentDescription = "$label 시간" },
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
                Text(label, color = if (focused) accent else secondary, fontSize = 13.sp)
                Spacer(Modifier.height(5.dp))
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    if (value.isEmpty()) Text("00:00", style = style, color = secondary)
                    inner()
                }
            }
        },
    )
}

@Composable
fun Editor(draft: Draft, close: () -> Unit, save: (Plan?, Boolean) -> Unit) {
    val p = draft.plan
    val date = draft.origin ?: p.first
    var name by remember { mutableStateOf(p.title) }
    var start by remember { mutableStateOf(clock(p.start)) }
    var end by remember { mutableStateOf(clock(p.end)) }
    var color by remember { mutableIntStateOf(p.color) }
    var days by remember { mutableStateOf(p.days) }
    var cadence by remember {
        mutableIntStateOf(if (p.days.isEmpty()) 0 else if (p.everyOtherWeek) 2 else 1)
    }
    var delete by remember { mutableStateOf(false) }
    var discard by remember { mutableStateOf(false) }
    val editing = draft.origin != null
    val recurring = editing && p.days.isNotEmpty()
    var single by remember { mutableStateOf(recurring) }
    val a = parseClock(start)
    val b = parseClock(end)
    val schedule =
        remember(days, cadence, date, p) {
            p.copy(
                days = if (cadence == 0) emptySet() else days,
                everyOtherWeek = cadence == 2,
                anchor = if (cadence == 2 && !p.everyOtherWeek) date else p.anchor,
            )
        }
    val valid =
        a != null &&
            b != null &&
            a != b &&
            name.isNotBlank() &&
            (single || cadence == 0 || days.isNotEmpty())
    val tone = colors[color]
    val focus = LocalFocusManager.current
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
        PageHeader(if (editing) "일정 수정" else "새 일정", ::exit) {
            if (editing)
                IconButton({ delete = true }) {
                    Icon(Icons.Default.Delete, "일정 삭제", tint = secondary)
                }
        }
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 3.dp)
        ) {
            Spacer(Modifier.height(18.dp))
            Text(date.label(), fontSize = 14.sp, color = secondary)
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
                    Modifier.weight(1f).heightIn(min = 48.dp).semantics {
                        contentDescription = "일정 이름"
                    },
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
                                    "일정 이름",
                                    fontSize = 24.sp,
                                    fontWeight = semi,
                                    color = secondary,
                                )
                            inner()
                        }
                    },
                )
            }
            Row(
                Modifier.fillMaxWidth()
                    .background(tone.copy(alpha = .28f), RoundedCornerShape(22.dp))
                    .padding(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TimeField("시작", start, { start = it }, Modifier.weight(1f))
                Text("→", fontSize = 20.sp, color = secondary)
                TimeField("종료", end, { end = it }, Modifier.weight(1f))
            }
            val message =
                when {
                    a == null || b == null -> "시간은 0930처럼 입력해 주세요"
                    a == b -> "시작과 종료 시간을 다르게 입력해 주세요"
                    else -> (if (b < a) "다음 날 종료 · " else "") + durationText(a, b)
                }
            Text(
                message,
                Modifier.padding(top = 10.dp).align(Alignment.CenterHorizontally),
                fontSize = 14.sp,
                color = if (a == null || b == null || a == b) Color(0xFFA23131) else secondary,
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                listOf(15, 30, 60, 90).forEach { n ->
                    TextButton(
                        {
                            focus.clearFocus()
                            if (a != null) end = clock((a + n) % DAY)
                        },
                        enabled = a != null,
                    ) {
                        Text(
                            if (n == 60) "1시간" else "${n}분",
                            fontFamily = appFont,
                            color = if (a != null && b == (a + n) % DAY) accent else secondary,
                        )
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            Text("일정 색상", fontWeight = semi)
            Row(Modifier.padding(vertical = 10.dp)) {
                colors.forEachIndexed { i, c ->
                    Box(
                        Modifier.weight(1f)
                            .height(48.dp)
                            .semantics {
                                contentDescription = listOf("보라", "분홍", "민트", "살구", "하늘", "노랑")[i]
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
                Text("변경 범위", fontWeight = semi)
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
                                if (one) "이날만" else "전체 반복",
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
        PrimaryAction(if (editing) "변경 저장" else "일정 추가", valid) {
            save(schedule.copy(title = name.trim(), start = a!!, end = b!!, color = color), single)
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
                    if (discard) "변경 사항을 버릴까요?"
                    else if (single) "이날 일정만 삭제할까요?"
                    else if (recurring) "전체 반복 일정을 삭제할까요?" else "일정을 삭제할까요?",
                    fontFamily = appFont,
                    fontSize = 18.sp,
                    fontWeight = semi,
                )
            },
            text = {
                Text(
                    if (discard) "입력한 내용은 저장되지 않아요."
                    else if (recurring && !single) "이전 완료 기록도 함께 삭제돼요." else p.title,
                    fontFamily = appFont,
                )
            },
            confirmButton = {
                TextButton({ if (discard) close() else save(null, single) }) {
                    Text(if (discard) "버리기" else "삭제", color = Color(0xFFA23131))
                }
            },
            dismissButton = {
                TextButton({
                    discard = false
                    delete = false
                }) {
                    Text("취소")
                }
            },
        )
}
