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
import androidx.compose.ui.focus.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.*
import dev.routinedonut.R
import dev.routinedonut.designsystem.theme.*
import dev.routinedonut.domain.model.*
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun RepeatPicker(
    plan: Plan,
    date: LocalDate,
    recurring: Boolean,
    cadence: Int,
    tone: Color,
    daysFocus: FocusRequester,
    showError: Boolean,
    onCadence: (Int) -> Unit,
    onDays: (Set<Int>) -> Unit,
) {
    val days = plan.days
    val locale = dev.routinedonut.presentation.scheduleText().locale
    val pattern = stringResource(R.string.date_preview)
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            stringResource(R.string.repeat_title),
            fontWeight = semi,
            modifier = Modifier.weight(1f),
        )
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
                        stringResource(
                            when (choice) {
                                0 -> R.string.repeat_once
                                1 -> R.string.repeat_weekly
                                else -> R.string.repeat_biweekly
                            }
                        ),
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
    Row(Modifier.fillMaxWidth().focusRequester(daysFocus).focusable()) {
        stringResource(R.string.weekdays_monday).split("|").forEachIndexed { index, ch ->
            val description = stringResource(R.string.weekday_description, ch)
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
                    .semantics { contentDescription = description }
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
        if (showError) EditorError(stringResource(R.string.repeat_choose_days))
    } else {
        val preview =
            remember(plan, date, pattern, locale) {
                val shortDate = DateTimeFormatter.ofPattern(pattern, locale)
                plan.occurrencesFrom(date).take(3).joinToString("  ·  ") { it.format(shortDate) }
            }
        Text(stringResource(R.string.repeat_preview, preview), fontSize = 14.sp, color = secondary)
    }
    if (recurring)
        Text(
            stringResource(R.string.repeat_warning),
            Modifier.padding(top = 6.dp),
            fontSize = 13.sp,
            color = secondary,
        )
}
