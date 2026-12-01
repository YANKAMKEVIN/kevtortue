package dev.kevin.kevtortue.ui.game

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntOffset
import dev.kevin.kevtortue.domain.model.Status
import dev.kevin.kevtortue.domain.rules.Rules
import dev.kevin.kevtortue.domain.session.Hint
import dev.kevin.kevtortue.game.GameUiState
import dev.kevin.kevtortue.resources.Res
import dev.kevin.kevtortue.resources.board_label
import dev.kevin.kevtortue.scene.BoardGeometry
import dev.kevin.kevtortue.scene.BoardScene
import dev.kevin.kevtortue.ui.components.LaguneIcons
import dev.kevin.kevtortue.ui.components.LocalAnimated
import dev.kevin.kevtortue.ui.text.cellLabel
import dev.kevin.kevtortue.ui.theme.Dimens
import dev.kevin.kevtortue.ui.theme.LaguneColors
import dev.kevin.kevtortue.ui.theme.LaguneTheme
import org.jetbrains.compose.resources.stringResource
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * La lagune, dessinée d'après la scène à l'instant présent. Elle ne redessine en continu que pendant
 * qu'une animation court (ou qu'une case désignée bat) ; au repos, elle ne coûte rien. Chaque case est
 * aussi une cible tactile, lisible par un lecteur d'écran, qui montre sous le doigt ce qu'elle va
 * devenir avant même qu'on le lève.
 */
@Composable
fun BoardView(
    state: GameUiState,
    scene: BoardScene,
    now: () -> Long,
    onTap: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val level = state.game.level
    val animated = LocalAnimated.current
    val hinted =
        when (val hint = state.hint) {
            is Hint.Step -> hint.cell
            is Hint.Wrong -> hint.cell
            else -> null
        }
    val pointed = state.pointAt.takeIf { state.game.status == Status.PLAYING }
    var frame by remember { mutableLongStateOf(now()) }
    val pulsing = animated && (hinted != null || pointed != null)
    LaunchedEffect(state.game, state.touched?.stamp, pulsing) {
        do {
            withFrameNanos { }
            val t = now()
            frame = t
        } while (scene.animating(t) || pulsing)
    }
    val measurer = rememberTextMeasurer()
    val numberStyle = LaguneTheme.type.number
    val boardLabel = stringResource(Res.string.board_label, level.width, level.height)
    BoxWithConstraints(modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val g =
            remember(constraints.maxWidth, constraints.maxHeight, level) {
                BoardGeometry(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat(), level)
            }
        val beat = if (animated) (sin(frame % BEAT_MS / BEAT_MS.toFloat() * 2 * PI.toFloat()) + 1f) / 2f else 1f
        val look = BoardLook(hinted = hinted, pointed = pointed, beat = beat)
        Canvas(Modifier.fillMaxSize().testTag("plateau").semantics { contentDescription = boardLabel }) {
            drawLagoon(g, state, scene, frame, look, measurer, numberStyle)
        }
        val playing = state.game.status == Status.PLAYING
        for (cell in 0 until level.size) {
            CellTarget(cell, g, state, playing, onTap)
        }
        if (pointed != null) {
            val c = g.center(pointed)
            val bob = if (animated) sin(frame % BOB_MS / BOB_MS.toFloat() * 2 * PI.toFloat()) else 0f
            val hand = with(density) { Dimens.hand.toPx() }
            Icon(
                LaguneIcons.Hand,
                contentDescription = null,
                tint = LaguneColors.Ink,
                modifier =
                    Modifier
                        .offset { IntOffset((c.x - hand * HAND_TIP_X).roundToInt(), (c.y - hand * HAND_TIP_Y).roundToInt()) }
                        .size(Dimens.hand)
                        .graphicsLayer { translationY = bob * hand * BOB_AMOUNT },
            )
        }
    }
}

/**
 * Cible tactile d'une case. Tant que le doigt appuie sur une case à peindre, elle montre en
 * transparence ce qu'elle deviendra (eau, sable, vide) : on voit avant de lâcher.
 */
@Composable
private fun CellTarget(
    cell: Int,
    g: BoardGeometry,
    state: GameUiState,
    playing: Boolean,
    onTap: (Int) -> Unit,
) {
    val density = LocalDensity.current
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val fixed = state.game.level.isFixed(cell)
    val preview = if (pressed && playing && !fixed) Rules.next(state.game.mark(cell)) else null
    val fault =
        state.game.status == Status.LOST && state.game.violation
            ?.cells
            ?.contains(cell) == true
    val label = cellLabel(state.game, cell, fault)
    val side = with(density) { g.cell.toDp() }
    Box(
        Modifier
            .offset { IntOffset(g.cellLeft(cell).roundToInt(), g.cellTop(cell).roundToInt()) }
            .size(side)
            .testTag("case-$cell")
            .semantics { contentDescription = label }
            .drawBehind { preview?.let { drawCellFace(it, Offset.Zero, size.width, PREVIEW_ALPHA) } }
            .clickable(
                interactionSource = source,
                indication = null,
                role = Role.Button,
            ) { onTap(cell) },
    )
}

private const val BEAT_MS = 1100L
private const val BOB_MS = 900L
private const val BOB_AMOUNT = 0.14f
private const val HAND_TIP_X = 0.38f
private const val HAND_TIP_Y = 0.12f
private const val PREVIEW_ALPHA = 0.6f
