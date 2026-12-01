package dev.kevin.kevtortue.ui.game

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import dev.kevin.kevtortue.domain.campaign.Lesson
import dev.kevin.kevtortue.domain.model.Level
import dev.kevin.kevtortue.domain.session.Hint
import dev.kevin.kevtortue.domain.solver.Technique
import dev.kevin.kevtortue.game.GameUiState
import dev.kevin.kevtortue.resources.Res
import dev.kevin.kevtortue.resources.dead_end
import dev.kevin.kevtortue.resources.hint_island_exit
import dev.kevin.kevtortue.resources.hint_island_full
import dev.kevin.kevtortue.resources.hint_none
import dev.kevin.kevtortue.resources.hint_overflow
import dev.kevin.kevtortue.resources.hint_pool
import dev.kevin.kevtortue.resources.hint_sand_exit
import dev.kevin.kevtortue.resources.hint_separate
import dev.kevin.kevtortue.resources.hint_try_land
import dev.kevin.kevtortue.resources.hint_try_water
import dev.kevin.kevtortue.resources.hint_unreachable
import dev.kevin.kevtortue.resources.hint_water_exit
import dev.kevin.kevtortue.resources.hint_wrong
import dev.kevin.kevtortue.resources.lesson_island
import dev.kevin.kevtortue.resources.lesson_pool
import dev.kevin.kevtortue.resources.lesson_sand
import dev.kevin.kevtortue.resources.lesson_water
import dev.kevin.kevtortue.resources.touched_clue
import dev.kevin.kevtortue.resources.touched_mystery
import dev.kevin.kevtortue.resources.touched_reef
import dev.kevin.kevtortue.resources.upcoming
import dev.kevin.kevtortue.ui.components.LaguneIcons
import dev.kevin.kevtortue.ui.text.because
import dev.kevin.kevtortue.ui.text.label
import dev.kevin.kevtortue.ui.theme.Dimens
import dev.kevin.kevtortue.ui.theme.LaguneColors
import dev.kevin.kevtortue.ui.theme.LaguneTheme
import dev.kevin.kevtortue.ui.theme.Spacing
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

private enum class Tone(
    val background: Color,
    val border: Color,
) {
    INFO(LaguneColors.Paper, LaguneColors.SandLine),
    ADVICE(LaguneColors.Paper, LaguneColors.Sun),
    WARNING(LaguneColors.Paper, LaguneColors.Danger),
}

private class Message(
    val text: String,
    val tone: Tone,
    val icon: ImageVector?,
)

/**
 * Bandeau de conseil, de hauteur fixe : une seule phrase à la fois, la plus utile sur le moment
 * (la case fixe qu'on vient de toucher, l'indice demandé, l'impasse, la leçon du niveau, la nouveauté
 * qui approche).
 */
@Composable
fun MessageStrip(
    state: GameUiState,
    modifier: Modifier = Modifier,
) {
    val message = messageFor(state)
    Box(
        modifier.fillMaxWidth().height(Dimens.messageStrip).padding(horizontal = Spacing.m, vertical = Spacing.xxs),
        contentAlignment = Alignment.Center,
    ) {
        if (message != null) {
            Row(
                Modifier
                    .clip(RoundedCornerShape(Dimens.cardRadius))
                    .background(message.tone.background)
                    .border(Dimens.border, message.tone.border, RoundedCornerShape(Dimens.cardRadius))
                    .padding(horizontal = Spacing.m, vertical = Spacing.xxs)
                    .testTag("conseil")
                    .semantics { liveRegion = LiveRegionMode.Polite },
                horizontalArrangement = Arrangement.spacedBy(Spacing.s),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (message.icon != null) {
                    Icon(message.icon, contentDescription = null, tint = LaguneColors.Ink, modifier = Modifier.size(Dimens.star))
                }
                Text(message.text, style = LaguneTheme.type.bodyStrong, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun messageFor(state: GameUiState): Message? {
    val touched = state.touched
    val hint = state.hint
    val lesson = state.lesson
    val upcoming = state.upcoming
    return when {
        touched != null -> Message(touchedText(state.game.level, touched.cell), Tone.INFO, null)
        hint is Hint.Step -> Message(hintText(hint), Tone.ADVICE, LaguneIcons.Hint)
        hint is Hint.Wrong -> Message(stringResource(Res.string.hint_wrong), Tone.WARNING, LaguneIcons.Undo)
        state.deadEnd -> Message(stringResource(Res.string.dead_end), Tone.WARNING, LaguneIcons.Undo)
        hint == Hint.None -> Message(stringResource(Res.string.hint_none), Tone.ADVICE, LaguneIcons.Hint)
        lesson != null -> Message(stringResource(lesson.text), Tone.ADVICE, null)
        upcoming != null ->
            Message(stringResource(Res.string.upcoming, upcoming.level, stringResource(upcoming.label)), Tone.INFO, LaguneIcons.Lock)
        else -> null
    }
}

/** Ce qu'est la case fixe qu'on vient de toucher : un nombre, une île mystère ou un récif. */
@Composable
private fun touchedText(
    level: Level,
    cell: Int,
): String {
    val clue = level.clues[cell]
    return when {
        clue == null -> stringResource(Res.string.touched_reef)
        clue == Level.MYSTERY -> stringResource(Res.string.touched_mystery)
        else -> pluralStringResource(Res.plurals.touched_clue, clue, clue)
    }
}

/** L'indice dit pourquoi cette case : c'est ce qui apprend à jouer. */
@Composable
private fun hintText(hint: Hint.Step): String {
    val deduction = hint.deduction
    val breach = deduction.breach
    return when (deduction.technique) {
        Technique.ISLAND_FULL -> stringResource(Res.string.hint_island_full)
        Technique.SEPARATE -> stringResource(Res.string.hint_separate)
        Technique.OVERFLOW -> stringResource(Res.string.hint_overflow)
        Technique.POOL -> stringResource(Res.string.hint_pool)
        Technique.UNREACHABLE -> stringResource(Res.string.hint_unreachable)
        Technique.ISLAND_EXIT -> stringResource(Res.string.hint_island_exit)
        Technique.WATER_EXIT -> stringResource(Res.string.hint_water_exit)
        Technique.SAND_EXIT -> stringResource(Res.string.hint_sand_exit)
        Technique.HYPOTHESIS -> {
            val because = breach?.let { stringResource(it.because) }.orEmpty()
            stringResource(if (hint.water) Res.string.hint_try_land else Res.string.hint_try_water, because)
        }
    }
}

private val Lesson.text: StringResource
    get() =
        when (this) {
            Lesson.WATER -> Res.string.lesson_water
            Lesson.ISLAND -> Res.string.lesson_island
            Lesson.POOL -> Res.string.lesson_pool
            Lesson.SAND -> Res.string.lesson_sand
        }
