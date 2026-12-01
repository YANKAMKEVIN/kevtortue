package dev.kevin.kevtortue.domain.session

import dev.kevin.kevtortue.domain.model.GameState
import dev.kevin.kevtortue.domain.model.Level
import dev.kevin.kevtortue.domain.model.Mark
import dev.kevin.kevtortue.domain.model.Status
import dev.kevin.kevtortue.domain.rules.Grid
import dev.kevin.kevtortue.domain.solver.Deducer
import dev.kevin.kevtortue.domain.solver.Deduction
import dev.kevin.kevtortue.domain.solver.Solver

/** Un indice qui s'explique, sans jouer à la place du joueur. */
sealed interface Hint {
    /** Une case se déduit : laquelle, de l'eau ou une île, et le raisonnement. */
    data class Step(
        val deduction: Deduction,
    ) : Hint {
        val cell: Int get() = deduction.cell
        val water: Boolean get() = deduction.value == Grid.WATER
    }

    /** Une case peinte contredit la solution : il faut la reprendre. */
    data class Wrong(
        val cell: Int,
    ) : Hint

    /** Rien à conseiller. */
    data object None : Hint
}

/** Calculs purs autour des indices (utilisables hors du fil principal). */
object Hints {
    /** La solution d'une lagune (eau = `true`) : par déduction, ou par le solveur exhaustif en dernier recours. */
    fun solve(level: Level): BooleanArray {
        val deduced = Deducer.solve(level)
        if (deduced.complete) return BooleanArray(level.size) { deduced.grid[it] == Grid.WATER }
        return Solver.solution(level) ?: BooleanArray(level.size)
    }

    /** Première case peinte qui contredit la solution, ou `null`. */
    fun wrongCell(
        state: GameState,
        solution: BooleanArray,
    ): Int? =
        state.marks.indices.firstOrNull { i ->
            !state.level.isFixed(i) &&
                (
                    (state.marks[i] == Mark.WATER && !solution[i]) ||
                        (state.marks[i] == Mark.SAND && solution[i])
                )
        }

    fun forState(
        state: GameState,
        solution: BooleanArray,
    ): Hint {
        if (state.status != Status.PLAYING) return Hint.None
        wrongCell(state, solution)?.let { return Hint.Wrong(it) }
        return Deducer.next(Grid.of(state))?.let { Hint.Step(it) } ?: Hint.None
    }

    /**
     * Case que montre la main du tutoriel : la prochaine case d'eau à peindre, dans l'ordre où elle se
     * déduit ([sand] : aussi les îles à marquer de sable). `null` s'il n'y a rien à montrer.
     */
    fun pointer(
        state: GameState,
        solution: BooleanArray,
        sand: Boolean = false,
    ): Int? {
        if (state.status != Status.PLAYING || wrongCell(state, solution) != null) return null
        val grid = Grid.of(state)
        while (true) {
            val d = Deducer.next(grid) ?: return null
            val wanted = if (d.value == Grid.WATER) Mark.WATER else Mark.SAND
            if ((d.value == Grid.WATER || sand) && state.marks[d.cell] != wanted) return d.cell
            grid[d.cell] = d.value
        }
    }
}
