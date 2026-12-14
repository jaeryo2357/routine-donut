package dev.routinedonut.presentation.home

import dev.routinedonut.domain.model.Dial
import dev.routinedonut.domain.model.Piece
import kotlin.math.*

internal fun arcGap(duration: Int) = min(.9f, duration * .04f)

// Drawing and hit testing use the same visible pieces, including split days and overlapping lanes.
internal class DonutLayout(
    private val dial: Dial,
    private val entries: List<Piece>,
    private val diameter: Float,
    laneGap: Float,
) {
    private val lanes = (entries.maxOfOrNull { it.lane } ?: 0) + 1
    val band = diameter * .181f / lanes
    val stroke = (band - laneGap).coerceAtLeast(band * .75f)

    fun radius(piece: Piece) = diameter * .428f - band * (piece.lane + .5f)

    // Use fractional angles here. Rounding to minutes can miss very short plans.
    fun hit(x: Float, y: Float): Piece? {
        val distance = hypot(x, y)
        val degrees = Math.toDegrees(atan2(x.toDouble(), -y.toDouble())).mod(360.0)
        return entries.firstOrNull { piece ->
            val inset = arcGap(piece.to - piece.from) / 2
            val start = (piece.from - dial.offset) * 360f / dial.span + inset
            val end = (piece.to - dial.offset) * 360f / dial.span - inset
            abs(distance - radius(piece)) <= stroke / 2 && degrees >= start && degrees <= end
        }
    }
}
