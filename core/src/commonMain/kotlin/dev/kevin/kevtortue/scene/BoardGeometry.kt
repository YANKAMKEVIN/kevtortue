package dev.kevin.kevtortue.scene

import dev.kevin.kevtortue.domain.model.Level
import kotlin.math.floor
import kotlin.math.min

data class Pt(
    val x: Float,
    val y: Float,
)

/**
 * Géométrie du plateau pour une surface de [width] x [height] pixels : la lagune est centrée, ses cases
 * carrées, toujours au même endroit d'un coup à l'autre. Sert au dessin et à retrouver la case touchée.
 */
class BoardGeometry(
    val width: Float,
    val height: Float,
    private val level: Level,
) {
    private val margin = width * MARGIN

    /** Côté d'une case. */
    val cell: Float =
        min(
            min((width - 2 * margin) / level.width, (height - 2 * margin) / level.height),
            width * MAX_CELL,
        )
    val boardWidth: Float = cell * level.width
    val boardHeight: Float = cell * level.height
    val left: Float = (width - boardWidth) / 2
    val top: Float = (height - boardHeight) / 2

    fun cellLeft(i: Int): Float = left + level.x(i) * cell

    fun cellTop(i: Int): Float = top + level.y(i) * cell

    fun center(i: Int): Pt = Pt(cellLeft(i) + cell / 2, cellTop(i) + cell / 2)

    /** Case sous le point ([x], [y]), ou `null` hors de la lagune. */
    fun cellAt(
        x: Float,
        y: Float,
    ): Int? {
        if (x < left || y < top) return null
        val cx = floor((x - left) / cell).toInt()
        val cy = floor((y - top) / cell).toInt()
        if (cx >= level.width || cy >= level.height) return null
        return level.index(cx, cy)
    }

    companion object {
        private const val MARGIN = 0.04f
        private const val MAX_CELL = 0.2f

        fun easeOut(t: Float): Float = 1f - (1f - t) * (1f - t)

        /** Rebond à l'apparition : dépasse un peu puis se pose (0 → 1). */
        fun overshoot(t: Float): Float {
            val c = t.coerceIn(0f, 1f) - 1f
            return 1f + c * c * ((OVERSHOOT + 1) * c + OVERSHOOT)
        }

        private const val OVERSHOOT = 1.7f
    }
}
