package dev.routinedonut.widget

import android.graphics.*
import androidx.compose.ui.graphics.toArgb
import dev.routinedonut.designsystem.theme.*
import dev.routinedonut.domain.model.*
import kotlin.math.*

private fun paint() = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeCap = Paint.Cap.ROUND }

fun widgetRing(state: WidgetState, dial: Dial): Bitmap {
    val size = 480
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    canvas.translate(240f, 240f)
    val brush =
        paint().apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.BUTT
        }
    brush.color = 0xfff1decc.toInt()
    brush.strokeWidth = 89f
    canvas.drawCircle(0f, 0f, 189f, brush)
    brush.color = 0xfffbf1e7.toInt()
    brush.strokeWidth = 80f
    canvas.drawCircle(0f, 0f, 189f, brush)
    val pieces = dial.visible(state.day)
    val band = 80f / ((pieces.maxOfOrNull { it.lane } ?: 0) + 1)
    val sprinkle = paint()
    for (piece in pieces) {
        val r = 229f - band * (piece.lane + .5f)
        val duration = piece.to - piece.from
        val gap = min(.8f, duration * .04f)
        brush.strokeWidth = max(band * .8f, band - 2)
        brush.color = colors[piece.plan.color].toArgb()
        canvas.drawArc(
            -r,
            -r,
            r,
            r,
            (piece.from - dial.offset) * 360f / dial.span - 90 + gap / 2,
            duration * 360f / dial.span - gap,
            false,
            brush,
        )
        if (piece.done && band >= 12) {
            val count = (duration / 24).coerceIn(1, 16)
            sprinkle.strokeWidth = min(6f, band / 4)
            repeat(count) { i ->
                val angle = 2 * PI * (piece.from + duration * (i + .5) / count) / dial.span
                val radius = r + ((i * 7) % 5 - 2) * band * .1f
                val x = sin(angle).toFloat() * radius
                val y = -cos(angle).toFloat() * radius
                val dx = if (i % 2 == 0) 4f else -4f
                sprinkle.color = if (i % 3 == 0) accent.toArgb() else Color.WHITE
                canvas.drawLine(x - dx, y - 3, x + dx, y + 3, sprinkle)
            }
        }
    }
    val marker =
        paint().apply {
            color = ink.toArgb()
            strokeWidth = 5f
        }
    canvas.rotate((state.now.hour * 60 + state.now.minute - dial.offset) * 360f / dial.span)
    canvas.drawLine(0f, -147f, 0f, -236f, marker)
    canvas.drawCircle(0f, -147f, 8f, marker)
    return bitmap
}

fun widgetMark(item: Piece, enabled: Boolean): Bitmap {
    val image = Bitmap.createBitmap(72, 72, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(image)
    val brush = paint()
    if (item.done) {
        brush.color = colors[item.plan.color].toArgb()
        canvas.drawCircle(36f, 36f, 34f, brush)
        brush.color = ink.toArgb()
        brush.strokeWidth = 7f
        canvas.drawLine(19f, 36f, 31f, 48f, brush)
        canvas.drawLine(31f, 48f, 53f, 24f, brush)
    } else {
        brush.style = Paint.Style.STROKE
        brush.strokeWidth = 5f
        brush.color = if (enabled) 0xff95857c.toInt() else 0xffd5cbc4.toInt()
        canvas.drawCircle(36f, 36f, 32f, brush)
    }
    return image
}

fun widgetSwatch(item: Piece): Bitmap {
    val image = Bitmap.createBitmap(18, 66, Bitmap.Config.ARGB_8888)
    Canvas(image)
        .drawRoundRect(
            0f,
            0f,
            18f,
            66f,
            9f,
            9f,
            paint().apply { color = colors[item.plan.color].toArgb() },
        )
    return image
}
