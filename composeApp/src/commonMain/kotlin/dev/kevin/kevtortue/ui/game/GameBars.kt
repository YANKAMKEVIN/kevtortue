package dev.kevin.kevtortue.ui.game

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import dev.kevin.kevtortue.domain.campaign.Campaign
import dev.kevin.kevtortue.domain.model.Status
import dev.kevin.kevtortue.game.GameEvent
import dev.kevin.kevtortue.game.GameMode
import dev.kevin.kevtortue.game.GameUiState
import dev.kevin.kevtortue.game.Overlay
import dev.kevin.kevtortue.resources.Res
import dev.kevin.kevtortue.resources.game_beyond
import dev.kevin.kevtortue.resources.game_daily
import dev.kevin.kevtortue.resources.game_hard
import dev.kevin.kevtortue.resources.game_level
import dev.kevin.kevtortue.resources.game_pause
import dev.kevin.kevtortue.resources.game_remaining
import dev.kevin.kevtortue.resources.game_remaining_short
import dev.kevin.kevtortue.resources.game_remaining_unknown
import dev.kevin.kevtortue.resources.tool_hint
import dev.kevin.kevtortue.resources.tool_restart
import dev.kevin.kevtortue.resources.tool_undo
import dev.kevin.kevtortue.ui.components.LaguneIcons
import dev.kevin.kevtortue.ui.components.RoundIconButton
import dev.kevin.kevtortue.ui.components.pulse
import dev.kevin.kevtortue.ui.text.stageName
import dev.kevin.kevtortue.ui.theme.Dimens
import dev.kevin.kevtortue.ui.theme.LaguneColors
import dev.kevin.kevtortue.ui.theme.LaguneTheme
import dev.kevin.kevtortue.ui.theme.Spacing
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * Barre du haut : pause à gauche, niveau au centre, et à droite les cases d'eau qui restent à peindre
 * (« ? » quand une île mystère cache la taille de la lagune).
 */
@Composable
fun GameTopBar(
    state: GameUiState,
    onEvent: (GameEvent) -> Unit,
) {
    val total = state.game.level.waterCount
    val remaining = total?.let { (it - state.game.water).coerceAtLeast(0) }
    val remainingLabel =
        if (remaining == null) {
            stringResource(Res.string.game_remaining_unknown)
        } else {
            pluralStringResource(Res.plurals.game_remaining, remaining, remaining)
        }
    Box(Modifier.fillMaxWidth().height(Dimens.topBar).padding(horizontal = Spacing.m)) {
        RoundIconButton(
            LaguneIcons.Pause,
            stringResource(Res.string.game_pause),
            { onEvent(GameEvent.PauseClicked) },
            Modifier.align(Alignment.CenterStart).testTag("pause"),
        )
        Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
            when (val mode = state.mode) {
                is GameMode.Route -> {
                    Text(
                        stringResource(Res.string.game_level, mode.number),
                        style = LaguneTheme.type.heading,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        if (Campaign.isHard(mode.number)) {
                            stringResource(Res.string.game_hard)
                        } else if (mode.number > Campaign.LEVELS) {
                            stringResource(Res.string.game_beyond)
                        } else {
                            stringResource(stageName(Campaign.stage(mode.number)))
                        },
                        style = LaguneTheme.type.label,
                    )
                }
                is GameMode.Daily ->
                    Text(
                        stringResource(Res.string.game_daily),
                        style = LaguneTheme.type.heading,
                        modifier = Modifier.semantics { heading() },
                    )
            }
        }
        Column(
            Modifier
                .align(Alignment.CenterEnd)
                .clip(CircleShape)
                .background(LaguneColors.Paper)
                .padding(horizontal = Spacing.m, vertical = Spacing.xxs)
                .clearAndSetSemantics { contentDescription = remainingLabel },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(remaining?.toString() ?: "?", style = LaguneTheme.type.number, modifier = Modifier.testTag("eau-restante"))
            Text(stringResource(Res.string.game_remaining_short), style = LaguneTheme.type.caption)
        }
    }
}

/** Les trois outils, gratuits et sans limite : annuler, indice, recommencer. */
@Composable
fun GameToolBar(
    state: GameUiState,
    onEvent: (GameEvent) -> Unit,
) {
    val playing = state.game.status == Status.PLAYING && state.overlay == Overlay.None
    Row(
        Modifier.fillMaxWidth().height(Dimens.toolBar).padding(horizontal = Spacing.l),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Tool(
            LaguneIcons.Undo,
            stringResource(Res.string.tool_undo),
            "annuler",
            enabled = state.canUndo,
            urgent = state.deadEnd && state.canUndo,
        ) { onEvent(GameEvent.UndoClicked) }
        Tool(LaguneIcons.Hint, stringResource(Res.string.tool_hint), "indice", enabled = playing) { onEvent(GameEvent.HintClicked) }
        Tool(LaguneIcons.Restart, stringResource(Res.string.tool_restart), "recommencer", enabled = state.canUndo) {
            onEvent(GameEvent.RestartClicked)
        }
    }
}

/** Un outil : bouton rond et son nom dessous. [urgent] le fait battre en jaune (impasse : il faut annuler). */
@Composable
private fun Tool(
    icon: ImageVector,
    label: String,
    tag: String,
    enabled: Boolean,
    urgent: Boolean = false,
    onClick: () -> Unit,
) {
    val beat by pulse(urgent)
    Column(
        Modifier.widthIn(min = Dimens.toolWidth),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.xxs),
    ) {
        RoundIconButton(
            icon = icon,
            contentDescription = label,
            onClick = onClick,
            enabled = enabled,
            size = Dimens.toolButton,
            background = if (urgent) LaguneColors.Sun else LaguneColors.Paper,
            modifier =
                Modifier.testTag(tag).graphicsLayer {
                    scaleX = 1f + beat * URGENT_GROW
                    scaleY = 1f + beat * URGENT_GROW
                },
        )
        Text(
            label,
            style = LaguneTheme.type.label.copy(color = if (enabled) LaguneColors.Ink else LaguneColors.InkSoft),
            modifier = Modifier.clearAndSetSemantics {},
        )
    }
}

private const val URGENT_GROW = 0.12f
