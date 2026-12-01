package dev.kevin.kevtortue.ui.text

import androidx.compose.runtime.Composable
import dev.kevin.kevtortue.domain.campaign.Feature
import dev.kevin.kevtortue.domain.model.Breach
import dev.kevin.kevtortue.domain.model.GameState
import dev.kevin.kevtortue.domain.model.Level
import dev.kevin.kevtortue.domain.model.Mark
import dev.kevin.kevtortue.resources.Res
import dev.kevin.kevtortue.resources.because_big
import dev.kevin.kevtortue.resources.because_cut
import dev.kevin.kevtortue.resources.because_none
import dev.kevin.kevtortue.resources.because_pool
import dev.kevin.kevtortue.resources.because_small
import dev.kevin.kevtortue.resources.because_two
import dev.kevin.kevtortue.resources.cell_clue
import dev.kevin.kevtortue.resources.cell_empty
import dev.kevin.kevtortue.resources.cell_fault
import dev.kevin.kevtortue.resources.cell_label
import dev.kevin.kevtortue.resources.cell_mystery
import dev.kevin.kevtortue.resources.cell_reef
import dev.kevin.kevtortue.resources.cell_sand
import dev.kevin.kevtortue.resources.cell_water
import dev.kevin.kevtortue.resources.feature_big_islands
import dev.kevin.kevtortue.resources.feature_mystery
import dev.kevin.kevtortue.resources.feature_reefs
import dev.kevin.kevtortue.resources.lost_big_text
import dev.kevin.kevtortue.resources.lost_big_title
import dev.kevin.kevtortue.resources.lost_cut_text
import dev.kevin.kevtortue.resources.lost_cut_title
import dev.kevin.kevtortue.resources.lost_none_text
import dev.kevin.kevtortue.resources.lost_none_title
import dev.kevin.kevtortue.resources.lost_pool_text
import dev.kevin.kevtortue.resources.lost_pool_title
import dev.kevin.kevtortue.resources.lost_small_text
import dev.kevin.kevtortue.resources.lost_small_title
import dev.kevin.kevtortue.resources.lost_two_text
import dev.kevin.kevtortue.resources.lost_two_title
import dev.kevin.kevtortue.resources.stage_0
import dev.kevin.kevtortue.resources.stage_1
import dev.kevin.kevtortue.resources.stage_2
import dev.kevin.kevtortue.resources.stage_3
import dev.kevin.kevtortue.resources.stage_4
import dev.kevin.kevtortue.resources.stage_5
import dev.kevin.kevtortue.resources.win_title_0
import dev.kevin.kevtortue.resources.win_title_1
import dev.kevin.kevtortue.resources.win_title_2
import dev.kevin.kevtortue.resources.win_title_3
import dev.kevin.kevtortue.resources.win_title_4
import dev.kevin.kevtortue.resources.win_title_5
import dev.kevin.kevtortue.resources.win_title_6
import dev.kevin.kevtortue.resources.win_title_7
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * « Ligne 2, colonne 3 : eau » pour les lecteurs d'écran : l'état d'une case n'est jamais dit par la
 * couleur seule (motifs à l'écran, mots à l'oral).
 */
@Composable
fun cellLabel(
    state: GameState,
    cell: Int,
    fault: Boolean,
): String {
    val level = state.level
    val what =
        when {
            level.isClue(cell) && level.clues[cell] == Level.MYSTERY -> stringResource(Res.string.cell_mystery)
            level.isClue(cell) -> {
                val size = level.clues[cell] ?: 0
                pluralStringResource(Res.plurals.cell_clue, size, size)
            }
            cell in level.reefs -> stringResource(Res.string.cell_reef)
            else ->
                when (state.mark(cell)) {
                    Mark.EMPTY -> stringResource(Res.string.cell_empty)
                    Mark.WATER -> stringResource(Res.string.cell_water)
                    Mark.SAND -> stringResource(Res.string.cell_sand)
                }
        }
    val suffix = if (fault) stringResource(Res.string.cell_fault) else ""
    return stringResource(Res.string.cell_label, level.y(cell) + 1, level.x(cell) + 1, what) + suffix
}

/** Nom d'une étape de la route. */
fun stageName(stage: Int): StringResource =
    when (stage) {
        0 -> Res.string.stage_0
        1 -> Res.string.stage_1
        2 -> Res.string.stage_2
        3 -> Res.string.stage_3
        4 -> Res.string.stage_4
        else -> Res.string.stage_5
    }

/** Nom d'une nouveauté de la route. */
val Feature.label: StringResource
    get() =
        when (this) {
            Feature.BIG_ISLANDS -> Res.string.feature_big_islands
            Feature.REEFS -> Res.string.feature_reefs
            Feature.MYSTERY -> Res.string.feature_mystery
        }

/** Titre de l'échec : la règle enfreinte, en trois mots. */
val Breach.title: StringResource
    get() =
        when (this) {
            Breach.POOL -> Res.string.lost_pool_title
            Breach.WATER_CUT -> Res.string.lost_cut_title
            Breach.ISLAND_TOO_BIG -> Res.string.lost_big_title
            Breach.ISLAND_TOO_SMALL -> Res.string.lost_small_title
            Breach.TWO_NUMBERS -> Res.string.lost_two_title
            Breach.NO_NUMBER -> Res.string.lost_none_title
        }

/** Explication de l'échec, en une phrase. */
val Breach.text: StringResource
    get() =
        when (this) {
            Breach.POOL -> Res.string.lost_pool_text
            Breach.WATER_CUT -> Res.string.lost_cut_text
            Breach.ISLAND_TOO_BIG -> Res.string.lost_big_text
            Breach.ISLAND_TOO_SMALL -> Res.string.lost_small_text
            Breach.TWO_NUMBERS -> Res.string.lost_two_text
            Breach.NO_NUMBER -> Res.string.lost_none_text
        }

/** La règle qui casserait, en bout de phrase (indices par l'absurde). */
val Breach.because: StringResource
    get() =
        when (this) {
            Breach.POOL -> Res.string.because_pool
            Breach.WATER_CUT -> Res.string.because_cut
            Breach.ISLAND_TOO_BIG -> Res.string.because_big
            Breach.ISLAND_TOO_SMALL -> Res.string.because_small
            Breach.TWO_NUMBERS -> Res.string.because_two
            Breach.NO_NUMBER -> Res.string.because_none
        }

/** Titres de victoire : ils tournent d'un niveau à l'autre. */
fun victoryTitle(index: Int): StringResource =
    when (index) {
        0 -> Res.string.win_title_0
        1 -> Res.string.win_title_1
        2 -> Res.string.win_title_2
        3 -> Res.string.win_title_3
        4 -> Res.string.win_title_4
        5 -> Res.string.win_title_5
        6 -> Res.string.win_title_6
        else -> Res.string.win_title_7
    }
