package dev.kevin.kevtortue.ui.game

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.unit.sp
import dev.kevin.kevtortue.domain.model.Level
import dev.kevin.kevtortue.domain.model.Mark
import dev.kevin.kevtortue.domain.model.Status
import dev.kevin.kevtortue.game.GameUiState
import dev.kevin.kevtortue.scene.BoardGeometry
import dev.kevin.kevtortue.scene.BoardScene
import dev.kevin.kevtortue.ui.theme.LaguneColors
import kotlin.math.PI
import kotlin.math.sin

/** Ce que le dessin d'une image doit savoir en plus de la scène. */
class BoardLook(
    /** Case désignée par l'indice (ou mal peinte), qui bat doucement. */
    val hinted: Int?,
    /** Case montrée par la main du tutoriel. */
    val pointed: Int?,
    /** Battement (0..1) des cases désignées. */
    val beat: Float,
)

/** Nature d'une case pour le dessin : ce que le joueur a peint, ou ce qui est fixé d'avance. */
private enum class Face { EMPTY, WATER, SAND, CLUE, REEF }

private fun Mark.face(): Face =
    when (this) {
        Mark.EMPTY -> Face.EMPTY
        Mark.WATER -> Face.WATER
        Mark.SAND -> Face.SAND
    }

/**
 * La lagune entière à l'instant [t] : le cadre, chaque case avec son fondu, les nombres qui sursautent,
 * les cases en faute hachurées de rouge, la vague de victoire, et les cases que l'indice désigne.
 * L'état d'une case ne tient jamais à la seule couleur : vagues pour l'eau, grains pour le sable,
 * nombre pour les îles, corail pour les récifs, hachures pour la faute.
 */
@Suppress("LongParameterList")
fun DrawScope.drawLagoon(
    g: BoardGeometry,
    state: GameUiState,
    scene: BoardScene,
    t: Long,
    look: BoardLook,
    measurer: TextMeasurer,
    numberStyle: TextStyle,
) {
    val game = state.game
    val level = game.level
    drawFrame(g)
    val faults = if (game.status == Status.LOST) game.violation?.cells.orEmpty() else emptySet()
    for (i in 0 until level.size) {
        val topLeft = Offset(g.cellLeft(i), g.cellTop(i))
        val wave = scene.wave(i, t)
        when {
            level.isClue(i) -> drawFixed(Face.CLUE, i, topLeft, g, scene, t, level, measurer, numberStyle)
            i in level.reefs -> drawFixed(Face.REEF, i, topLeft, g, scene, t, level, measurer, numberStyle)
            else -> drawPainted(game.mark(i).face(), scene.previous(i).face(), scene.paint(i, t), topLeft, g.cell)
        }
        if (wave > 0f) drawWave(topLeft, g.cell, wave)
        if (i in faults) drawFault(topLeft, g.cell, scene.breach(t))
    }
    look.hinted?.let { drawRing(Offset(g.cellLeft(it), g.cellTop(it)), g.cell, LaguneColors.Sun, look.beat) }
    look.pointed?.let { drawRing(Offset(g.cellLeft(it), g.cellTop(it)), g.cell, LaguneColors.Action, look.beat) }
}

/** Le rivage autour de la lagune : un liseré de sable et une ombre douce. */
private fun DrawScope.drawFrame(g: BoardGeometry) {
    val pad = g.cell * 0.14f
    drawRoundRect(
        LaguneColors.Shadow,
        Offset(g.left - pad, g.top - pad + g.cell * 0.08f),
        Size(g.boardWidth + 2 * pad, g.boardHeight + 2 * pad),
        CornerRadius(g.cell * 0.32f),
    )
    drawRoundRect(
        LaguneColors.SandLine,
        Offset(g.left - pad, g.top - pad),
        Size(g.boardWidth + 2 * pad, g.boardHeight + 2 * pad),
        CornerRadius(g.cell * 0.32f),
    )
}

/** Une case peinte par le joueur, en fondu depuis sa peinture d'avant ; la nouvelle pousse avec un rebond. */
private fun DrawScope.drawPainted(
    face: Face,
    before: Face,
    progress: Float,
    topLeft: Offset,
    cell: Float,
) {
    if (progress >= 1f || before == face) {
        drawFace(face, topLeft, cell)
        return
    }
    drawFace(before, topLeft, cell)
    val grow = BoardGeometry.overshoot(progress)
    val pivot = Offset(topLeft.x + cell / 2, topLeft.y + cell / 2)
    scale(0.55f + 0.45f * grow, pivot) { drawFace(face, topLeft, cell, alpha = progress.coerceIn(0f, 1f)) }
}

/** Une case fixe (nombre ou récif), qui sursaute quand on la touche. */
@Suppress("LongParameterList")
private fun DrawScope.drawFixed(
    face: Face,
    cell: Int,
    topLeft: Offset,
    g: BoardGeometry,
    scene: BoardScene,
    t: Long,
    level: Level,
    measurer: TextMeasurer,
    numberStyle: TextStyle,
) {
    val bounce = scene.bounce(cell, t)
    val grow = if (bounce < 0f) 1f else 1f + 0.14f * sin(bounce * PI.toFloat())
    val pivot = Offset(topLeft.x + g.cell / 2, topLeft.y + g.cell / 2)
    scale(grow, pivot) {
        if (face == Face.REEF) {
            drawFace(Face.REEF, topLeft, g.cell)
        } else {
            drawFace(Face.CLUE, topLeft, g.cell)
            val value = level.clues[cell] ?: Level.MYSTERY
            val text = if (value == Level.MYSTERY) "?" else value.toString()
            val layout = measurer.measure(text, numberStyle.copy(fontSize = (g.cell * 0.5f / density / fontScale).sp))
            drawText(
                layout,
                topLeft =
                    Offset(
                        topLeft.x + (g.cell - layout.size.width) / 2,
                        topLeft.y + (g.cell - layout.size.height) / 2,
                    ),
            )
        }
    }
}

/** Le dessin d'une case selon sa nature ; [alpha] sert aux fondus et à l'aperçu sous le doigt. */
fun DrawScope.drawCellFace(
    mark: Mark,
    topLeft: Offset,
    cell: Float,
    alpha: Float,
) = drawFace(mark.face(), topLeft, cell, alpha)

private fun DrawScope.drawFace(
    face: Face,
    topLeft: Offset,
    cell: Float,
    alpha: Float = 1f,
) {
    val inset = cell * 0.04f
    val origin = Offset(topLeft.x + inset, topLeft.y + inset)
    val size = Size(cell - 2 * inset, cell - 2 * inset)
    val radius = CornerRadius(cell * 0.16f)
    when (face) {
        Face.EMPTY -> {
            drawRoundRect(LaguneColors.CellEmpty, origin, size, radius, alpha = alpha)
            drawRoundRect(LaguneColors.CellLine, origin, size, radius, alpha = alpha, style = Stroke(cell * 0.03f))
        }
        Face.WATER -> {
            drawRoundRect(LaguneColors.Water, origin, size, radius, alpha = alpha)
            drawRipples(topLeft, cell, LaguneColors.WaterFoam, alpha)
        }
        Face.SAND -> {
            drawRoundRect(LaguneColors.SandCell, origin, size, radius, alpha = alpha)
            drawGrains(topLeft, cell, alpha)
        }
        Face.CLUE -> {
            drawRoundRect(LaguneColors.Island, origin, size, radius, alpha = alpha)
            drawRoundRect(LaguneColors.SandDot, origin, size, radius, alpha = alpha * 0.6f, style = Stroke(cell * 0.04f))
            drawLeaf(topLeft, cell, alpha)
        }
        Face.REEF -> {
            drawRoundRect(LaguneColors.Water, origin, size, radius, alpha = alpha)
            drawCoral(topLeft, cell, alpha)
        }
    }
}

/** Deux vaguelettes : l'eau se reconnaît à son motif autant qu'à son bleu. */
private fun DrawScope.drawRipples(
    topLeft: Offset,
    cell: Float,
    color: Color,
    alpha: Float,
) {
    val stroke = Stroke(cell * 0.055f, cap = StrokeCap.Round)
    listOf(0.38f to 0.22f, 0.66f to 0.42f).forEach { (y, x) ->
        val path = Path()
        val left = topLeft.x + cell * x
        val base = topLeft.y + cell * y
        val w = cell * 0.36f
        path.moveTo(left, base)
        path.quadraticTo(left + w / 4, base - cell * 0.08f, left + w / 2, base)
        path.quadraticTo(left + w * 3 / 4, base + cell * 0.08f, left + w, base)
        drawPath(path, color, alpha = alpha * 0.85f, style = stroke)
    }
}

/** Grains de sable : une case sûre d'être une île, sans nombre. */
private fun DrawScope.drawGrains(
    topLeft: Offset,
    cell: Float,
    alpha: Float,
) {
    listOf(0.3f to 0.32f, 0.62f to 0.26f, 0.46f to 0.56f, 0.72f to 0.7f, 0.28f to 0.74f).forEach { (x, y) ->
        drawCircle(LaguneColors.SandDot, cell * 0.045f, Offset(topLeft.x + cell * x, topLeft.y + cell * y), alpha = alpha)
    }
}

/** Petite feuille de palmier dans le coin d'une île numérotée. */
private fun DrawScope.drawLeaf(
    topLeft: Offset,
    cell: Float,
    alpha: Float,
) {
    val path = Path()
    val x = topLeft.x + cell * 0.8f
    val y = topLeft.y + cell * 0.2f
    path.moveTo(x - cell * 0.12f, y + cell * 0.08f)
    path.quadraticTo(x - cell * 0.02f, y - cell * 0.1f, x + cell * 0.09f, y - cell * 0.05f)
    path.quadraticTo(x + cell * 0.02f, y + cell * 0.08f, x - cell * 0.12f, y + cell * 0.08f)
    path.close()
    drawPath(path, LaguneColors.Leaf, alpha = alpha)
}

/** Un récif : une tache sombre et des branches de corail. */
private fun DrawScope.drawCoral(
    topLeft: Offset,
    cell: Float,
    alpha: Float,
) {
    val c = Offset(topLeft.x + cell / 2, topLeft.y + cell * 0.6f)
    drawOval(LaguneColors.Reef, Offset(c.x - cell * 0.34f, c.y - cell * 0.1f), Size(cell * 0.68f, cell * 0.3f), alpha = alpha)
    val stroke = cell * 0.08f
    drawLine(LaguneColors.Coral, c, Offset(c.x, c.y - cell * 0.34f), stroke, StrokeCap.Round, alpha = alpha)
    drawLine(
        LaguneColors.Coral,
        Offset(c.x, c.y - cell * 0.14f),
        Offset(c.x - cell * 0.16f, c.y - cell * 0.3f),
        stroke,
        StrokeCap.Round,
        alpha = alpha,
    )
    drawLine(
        LaguneColors.Coral,
        Offset(c.x, c.y - cell * 0.2f),
        Offset(c.x + cell * 0.17f, c.y - cell * 0.32f),
        stroke,
        StrokeCap.Round,
        alpha = alpha,
    )
}

/** La vague de victoire : un reflet d'écume qui traverse la lagune en diagonale. */
private fun DrawScope.drawWave(
    topLeft: Offset,
    cell: Float,
    lift: Float,
) {
    drawRoundRect(
        LaguneColors.WaterFoam,
        topLeft,
        Size(cell, cell),
        CornerRadius(cell * 0.16f),
        alpha = lift * 0.55f,
    )
}

/** Une case en faute : hachures rouges et contour épais, qui s'allument juste après l'échec. */
private fun DrawScope.drawFault(
    topLeft: Offset,
    cell: Float,
    glow: Float,
) {
    if (glow <= 0f) return
    val width = cell * 0.06f
    clipRect(topLeft.x, topLeft.y, topLeft.x + cell, topLeft.y + cell) {
        var d = -cell
        while (d < cell) {
            drawLine(
                LaguneColors.Danger,
                Offset(topLeft.x + d, topLeft.y + cell),
                Offset(topLeft.x + d + cell, topLeft.y),
                width,
                alpha = 0.55f * glow,
            )
            d += cell * 0.25f
        }
    }
    drawRoundRect(
        LaguneColors.Danger,
        Offset(topLeft.x + width / 2, topLeft.y + width / 2),
        Size(cell - width, cell - width),
        CornerRadius(cell * 0.16f),
        alpha = glow,
        style = Stroke(width * 1.4f),
    )
}

/** Anneau qui bat autour d'une case désignée (indice ou tutoriel). */
private fun DrawScope.drawRing(
    topLeft: Offset,
    cell: Float,
    color: Color,
    beat: Float,
) {
    val grow = cell * 0.05f * beat
    drawRoundRect(
        color,
        Offset(topLeft.x - grow, topLeft.y - grow),
        Size(cell + 2 * grow, cell + 2 * grow),
        CornerRadius(cell * 0.2f),
        alpha = 0.55f + 0.45f * beat,
        style = Stroke(cell * 0.09f),
    )
}
