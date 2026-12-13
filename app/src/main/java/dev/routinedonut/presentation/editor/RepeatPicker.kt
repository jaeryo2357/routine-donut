package dev.routinedonut.presentation.editor

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.*
import dev.routinedonut.designsystem.theme.*
import dev.routinedonut.domain.model.*
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val shortDate = DateTimeFormatter.ofPattern("M/d(E)", Locale.KOREAN)

@Composable
fun RepeatPicker(
    plan: Plan,
    date: LocalDate,
    recurring: Boolean,
    cadence: Int,
    tone: Color,
    onCadence: (Int) -> Unit,
    onDays: (Set<Int>) -> Unit,
) {
    val days = plan.days
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text("반복", fontWeight = semi, modifier = Modifier.weight(1f))
        Row(Modifier.selectableGroup()) {
            for (choice in (if (recurring) 1 else 0)..2) {
                val active = choice == cadence
                Box(
                    Modifier.widthIn(min = 56.dp)
                        .heightIn(min = 48.dp)
                        .selectable(active, role = Role.RadioButton) { onCadence(choice) }
                        .padding(horizontal = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        listOf("한 번", "매주", "격주")[choice],
                        fontWeight = if (active) semi else null,
                        color = if (active) ink else secondary,
                        fontSize = 15.sp,
                    )
                    if (active)
                        Spacer(
                            Modifier.align(Alignment.BottomCenter)
                                .padding(bottom = 4.dp)
                                .size(26.dp, 3.dp)
                                .background(accent, CircleShape)
                        )
                }
            }
        }
    }
    if (cadence == 0) return
    Spacer(Modifier.height(10.dp))
    Row(Modifier.fillMaxWidth()) {
        "월화수목금토일"
            .forEachIndexed { index, ch ->
                val day = index + 1
                val on = day in days
                val left = if (on && day - 1 in days) 0.dp else 16.dp
                val right = if (on && day + 1 in days) 0.dp else 16.dp
                val shape = RoundedCornerShape(left, right, right, left)
                Column(
                    Modifier.weight(1f)
                        .heightIn(min = 58.dp)
                        .clip(shape)
                        .background(if (on) tone.copy(alpha = .58f) else Color.Transparent)
                        .semantics { contentDescription = "${ch}요일" }
                        .toggleable(on, role = Role.Checkbox) { checked ->
                            onDays(if (checked) days + day else days - day)
                        }
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        ch.toString(),
                        fontSize = 16.sp,
                        fontWeight = if (on) semi else null,
                        color = if (on) ink else secondary,
                    )
                    Box(Modifier.size(16.dp), contentAlignment = Alignment.Center) {
                        if (on) Icon(Icons.Default.Check, null, Modifier.size(15.dp), tint = ink)
                    }
                }
            }
    }
    Spacer(Modifier.height(14.dp))
    if (days.isEmpty()) {
        Text("반복할 요일을 선택해 주세요.", color = accent, fontSize = 14.sp)
    } else {
        val preview =
            remember(plan, date) {
                plan.occurrencesFrom(date).take(3).joinToString("  ·  ") { it.format(shortDate) }
            }
        Text("예정일   $preview", fontSize = 14.sp, color = secondary)
    }
    if (recurring)
        Text(
            "전체 반복을 수정하면 지난 일정에도 적용돼요.",
            Modifier.padding(top = 6.dp),
            fontSize = 13.sp,
            color = secondary,
        )
}
