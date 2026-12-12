package dev.routinedonut

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.*
import java.time.LocalDate

data class Draft(val plan: Plan, val origin: LocalDate? = null)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Editor(draft: Draft, close: () -> Unit, save: (Plan?, Boolean) -> Unit) {
    val p = draft.plan
    var name by remember { mutableStateOf(p.title) }
    var start by remember { mutableStateOf(clock(p.start)) }
    var end by remember { mutableStateOf(clock(p.end)) }
    var color by remember { mutableIntStateOf(p.color) }
    var days by remember { mutableStateOf(p.days) }
    var delete by remember { mutableStateOf(false) }
    val a = parseClock(start)
    val b = parseClock(end)
    val editing = draft.origin != null
    val recurring = editing && p.days.isNotEmpty()
    val valid = a != null && b != null && a != b && name.isNotBlank()
    ModalBottomSheet(
        onDismissRequest = close,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = paper,
    ) {
        Column(
            Modifier.fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(if (editing) "일정 수정" else "일정 추가", fontSize = 20.sp)
            OutlinedTextField(
                name,
                { name = it.take(80) },
                Modifier.fillMaxWidth(),
                label = { Text("일정 이름") },
                singleLine = true,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    start,
                    { start = it },
                    Modifier.weight(1f),
                    label = { Text("시작") },
                    singleLine = true,
                )
                OutlinedTextField(
                    end,
                    { end = it },
                    Modifier.weight(1f),
                    label = { Text("종료") },
                    singleLine = true,
                )
            }
            Text(
                when {
                    a == null || b == null -> "시간을 09:30 또는 0930 형식으로 입력하세요."
                    a == b -> "시작과 종료 시간을 다르게 입력하세요."
                    b < a -> "다음 날 종료 · ${DAY+b-a}분"
                    else -> "${b-a}분"
                },
                fontSize = 14.sp,
                color = secondary,
            )
            Row {
                colors.forEachIndexed { i, c ->
                    Box(
                        Modifier.weight(1f)
                            .height(48.dp)
                            .semantics {
                                contentDescription = listOf("보라", "분홍", "민트", "살구", "하늘", "노랑")[i]
                                selected = color == i
                            }
                            .clickable { color = i },
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            Modifier.size(32.dp).background(c, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (color == i) Text("✓")
                        }
                    }
                }
            }
            Text(if (days.isEmpty()) "반복 안 함" else "매주 반복")
            Row {
                "월화수목금토일"
                    .forEachIndexed { index, ch ->
                        val day = index + 1
                        Box(
                            Modifier.weight(1f)
                                .height(48.dp)
                                .semantics { selected = day in days }
                                .clickable { days = if (day in days) days - day else days + day },
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                Modifier.size(36.dp)
                                    .background(if (day in days) colors[0] else paper, CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(ch.toString())
                            }
                        }
                    }
            }
            fun result() =
                p.copy(title = name.trim(), start = a!!, end = b!!, color = color, days = days)
            if (recurring) {
                Text("하루만 수정하면 반복 요일은 바뀌지 않아요.", fontSize = 13.sp)
                OutlinedButton({ save(result(), true) }, Modifier.fillMaxWidth(), enabled = valid) {
                    Text("이 일정만 저장")
                }
            }
            Button({ save(result(), false) }, Modifier.fillMaxWidth(), enabled = valid) {
                Text(if (recurring) "전체 반복 일정에 저장" else "저장")
            }
            if (editing) TextButton({ delete = true }) { Text("일정 삭제") }
            Spacer(Modifier.height(16.dp))
        }
    }
    if (delete)
        AlertDialog(
            onDismissRequest = { delete = false },
            title = { Text("일정을 삭제할까요?") },
            text = { Text(if (recurring) "전체 삭제 시 이전 완료 기록도 사라집니다." else p.title) },
            confirmButton = {
                TextButton({ save(null, false) }) { Text(if (recurring) "전체 삭제" else "삭제") }
            },
            dismissButton = {
                Row {
                    TextButton({ delete = false }) { Text("취소") }
                    if (recurring) TextButton({ save(null, true) }) { Text("하루만 삭제") }
                }
            },
        )
}
