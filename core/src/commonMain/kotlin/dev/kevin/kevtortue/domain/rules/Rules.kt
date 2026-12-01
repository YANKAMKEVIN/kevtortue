package dev.kevin.kevtortue.domain.rules

import dev.kevin.kevtortue.domain.model.GameState
import dev.kevin.kevtortue.domain.model.Level
import dev.kevin.kevtortue.domain.model.Mark
import dev.kevin.kevtortue.domain.model.MoveResult
import dev.kevin.kevtortue.domain.model.Status

/**
 * Règles de la lagune.
 *  - Chaque nombre est le germe d'une île de cette taille ; chaque île contient un seul nombre.
 *  - L'eau est d'un seul tenant, et jamais quatre cases d'eau en carré.
 *  - Un toucher fait tourner la case : vide, eau, sable sûr, vide.
 *  - Perdu dès qu'une règle est enfreinte sans retour possible ; gagné quand l'eau dessine la solution
 *    (les cases laissées vides comptent comme de la terre).
 */
object Rules {
    fun initial(level: Level): GameState {
        val marks = List(level.size) { if (it in level.reefs) Mark.WATER else Mark.EMPTY }
        return evaluate(GameState(level, marks, Status.PLAYING))
    }

    /** Peinture suivante dans le cycle du toucher. */
    fun next(mark: Mark): Mark =
        when (mark) {
            Mark.EMPTY -> Mark.WATER
            Mark.WATER -> Mark.SAND
            Mark.SAND -> Mark.EMPTY
        }

    fun tap(
        state: GameState,
        cell: Int,
    ): MoveResult {
        if (state.status != Status.PLAYING || cell !in 0 until state.level.size) return MoveResult.Ignored
        if (state.level.isFixed(cell)) return MoveResult.Fixed(cell)
        return paint(state, cell, next(state.marks[cell]))
    }

    /** Peint directement [mark] sur la case (glisser du doigt, tests). */
    fun paint(
        state: GameState,
        cell: Int,
        mark: Mark,
    ): MoveResult {
        if (state.status != Status.PLAYING || cell !in 0 until state.level.size) return MoveResult.Ignored
        if (state.level.isFixed(cell)) return MoveResult.Fixed(cell)
        val from = state.marks[cell]
        if (from == mark) return MoveResult.Ignored
        val marks = state.marks.toMutableList().also { it[cell] = mark }
        return MoveResult.Marked(evaluate(GameState(state.level, marks, Status.PLAYING)), cell, from)
    }

    private fun evaluate(state: GameState): GameState {
        Checker.violation(Grid.of(state))?.let { return state.copy(status = Status.LOST, violation = it) }
        return if (Checker.solved(Grid.of(state, emptyIsLand = true))) state.copy(status = Status.WON) else state
    }

    /** Vrai si le niveau est bien formé (nombres dans la grille, récifs hors des nombres). */
    fun validate(level: Level): String? =
        when {
            level.width < 2 || level.height < 2 -> "Lagune trop petite"
            level.clues.isEmpty() -> "Aucun nombre"
            level.clues.keys.any { it !in 0 until level.size } -> "Nombre hors de la lagune"
            level.reefs.any { it !in 0 until level.size || it in level.clues } -> "Récif mal placé"
            level.clues.values.any { it < 0 || it > Level.MAX_CLUE } -> "Nombre invalide"
            else -> null
        }
}
