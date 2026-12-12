package dev.routinedonut

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.unit.*
import java.time.LocalDate

@Composable
fun CopyDay(
    store: Store,
    plans: List<Plan>,
    target: LocalDate,
    close: () -> Unit,
    apply: (List<Plan>) -> Unit,
) {
    BackHandler(onBack = close)
    var date by remember(target) { mutableStateOf(target.minusDays(1)) }
    val saved = remember { store.templates() }
    var template by remember { mutableStateOf<String?>(null) }
    val candidates =
        remember(date, template, plans, target) {
            val source = template?.let { store.load(it) } ?: plans.filter { it.occurs(date) }
            copyCandidates(plans, source, target)
        }
    var chosen by remember(candidates) { mutableStateOf(candidates.toSet()) }
    Column(
        Modifier.safeDrawingPadding()
            .fillMaxWidth()
            .wrapContentWidth()
            .widthIn(max = 520.dp)
            .fillMaxWidth()
            .padding(horizontal = 18.dp)
    ) {
        PageHeader("일정 가져오기", close)
        Text(
            "${target.label()}에 추가할 일정",
            fontWeight = semi,
            fontSize = 19.sp,
            modifier = Modifier.padding(vertical = 16.dp),
        )
        if (saved.isNotEmpty())
            LazyRow {
                item {
                    TextButton({ template = null }) {
                        Text("날짜별", color = if (template == null) accent else secondary)
                    }
                }
                items(saved) { key ->
                    TextButton({ template = key }) {
                        Text(
                            key.substringAfter(":"),
                            color = if (template == key) accent else secondary,
                        )
                    }
                }
            }
        if (template == null) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                IconButton({ date = date.minusDays(1) }) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "전날")
                }
                Text("${date.year}년 ${date.label()}", fontWeight = semi)
                IconButton({ date = date.plusDays(1) }) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, "다음 날")
                }
            }
            Row {
                TextButton({ date = target.minusDays(1) }) { Text("하루 전") }
                TextButton({ date = target.minusDays(7) }) { Text("일주일 전") }
                TextButton({ date = LocalDate.now() }) { Text("오늘") }
            }
        }
        Text("반복 설정과 완료 기록은 복사하지 않아요. 이름과 시간이 같은 일정은 제외했어요.", fontSize = 14.sp, color = secondary)
        LazyColumn(Modifier.weight(1f).padding(top = 14.dp)) {
            if (candidates.isEmpty())
                item { Text("새로 가져올 일정이 없어요.", Modifier.padding(vertical = 24.dp)) }
            items(candidates, key = { it.id }) { plan ->
                Row(
                    Modifier.fillMaxWidth()
                        .clickable { chosen = if (plan in chosen) chosen - plan else chosen + plan }
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Spacer(Modifier.size(8.dp, 34.dp).background(colors[plan.color], CircleShape))
                    Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                        Text(plan.title, fontWeight = semi)
                        Text(
                            clock(plan.start) +
                                " – " +
                                (if (plan.end < plan.start) "다음 날 " else "") +
                                clock(plan.end),
                            fontSize = 14.sp,
                            color = secondary,
                        )
                    }
                    Checkbox(plan in chosen, null)
                }
            }
        }
        PrimaryAction("${chosen.size}개 일정 가져오기", chosen.isNotEmpty()) {
            apply(candidates.filter { it in chosen })
        }
    }
}
