package dev.routinedonut.designsystem.component

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.routinedonut.R
import dev.routinedonut.designsystem.theme.*
import dev.routinedonut.domain.model.*

private val timeStyle =
    TextStyle(
        fontFamily = appFont,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontFeatureSettings = "tnum",
        color = secondary,
    )

@Composable
fun ScheduleTime(from: Int, to: Int) {
    val labels = dev.routinedonut.presentation.scheduleText()
    val range = stringResource(R.string.schedule_range, labels.time(from), labels.time(to))
    Column(Modifier.clearAndSetSemantics { contentDescription = range }) {
        Text(labels.time(from), style = timeStyle)
        Text(labels.time(to), style = timeStyle)
    }
}

@Composable
fun CompletionRing(
    title: String,
    tone: Color,
    checked: Boolean,
    started: Boolean,
    onClick: () -> Unit,
) {
    val progress by
        animateFloatAsState(
            targetValue = if (checked) 1f else 0f,
            animationSpec = tween(160),
            label = stringResource(R.string.completion_label),
        )
    val description =
        stringResource(
            if (started) R.string.completion_description else R.string.early_description,
            title,
        )
    val action =
        if (started) {
            Modifier.toggleable(checked, role = Role.Checkbox, onValueChange = { onClick() })
        } else {
            Modifier.clickable(
                role = Role.Button,
                onClickLabel = stringResource(R.string.early_action),
                onClick = onClick,
            )
        }
    Box(
        Modifier.size(48.dp)
            .clip(CircleShape)
            .semantics { contentDescription = description }
            .then(action),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(26.dp)) {
            val radius = size.minDimension / 2
            val edge = if (started) Color(0xFF95857C) else Color(0xFFD5CBC4)
            val stroke = 1.8.dp.toPx()
            drawCircle(lerp(edge, tone, progress), radius - stroke / 2, style = Stroke(stroke))
            if (progress > 0f) {
                drawCircle(tone, radius * progress)
                val start = Offset(size.width * .26f, size.height * .51f)
                val bend = Offset(size.width * .44f, size.height * .68f)
                val end = Offset(size.width * .75f, size.height * .34f)
                val width = 2.4.dp.toPx()
                drawLine(
                    ink,
                    start,
                    start + (bend - start) * (progress * 3).coerceAtMost(1f),
                    width,
                    StrokeCap.Round,
                )
                if (progress > 1f / 3) {
                    drawLine(
                        ink,
                        bend,
                        bend + (end - bend) * ((progress * 3 - 1) / 2),
                        width,
                        StrokeCap.Round,
                    )
                }
            }
        }
    }
}
