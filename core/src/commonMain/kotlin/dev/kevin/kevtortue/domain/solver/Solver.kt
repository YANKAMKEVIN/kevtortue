package dev.kevin.kevtortue.domain.solver

import dev.kevin.kevtortue.domain.model.Level
import dev.kevin.kevtortue.domain.rules.Grid

/** Combien de solutions : aucune, une seule, plusieurs, ou recherche trop longue. */
enum class Verdict { NONE, UNIQUE, MANY, UNKNOWN }

/** Résultat d'un comptage : verdict et, si elle est unique, la solution (eau = `true`). */
data class Count(
    val verdict: Verdict,
    val water: BooleanArray? = null,
    val nodes: Int = 0,
) {
    override fun equals(other: Any?): Boolean =
        other is Count && verdict == other.verdict && nodes == other.nodes && water.contentEquals(other.water)

    override fun hashCode(): Int = verdict.hashCode() * 31 + nodes
}

/**
 * Solveur exhaustif : propage les déductions sûres puis essaie les deux choix sur une case, jusqu'à
 * trouver deux solutions. Indépendant des indices : il vérifie que chaque niveau a une solution unique.
 */
object Solver {
    const val DEFAULT_BUDGET = 20_000

    fun count(
        level: Level,
        budget: Int = DEFAULT_BUDGET,
    ): Count {
        val search = Search(budget)
        search.run(Grid.fresh(level))
        val verdict =
            when {
                search.found >= 2 -> Verdict.MANY
                search.exhausted -> Verdict.UNKNOWN
                search.found == 1 -> Verdict.UNIQUE
                else -> Verdict.NONE
            }
        val water = search.first?.takeIf { verdict == Verdict.UNIQUE }?.let { g -> BooleanArray(level.size) { g[it] == Grid.WATER } }
        return Count(verdict, water, search.nodes)
    }

    /** La solution unique du niveau (eau = `true`), ou `null`. */
    fun solution(level: Level): BooleanArray? = count(level).water

    private class Search(
        private val budget: Int,
    ) {
        var nodes = 0
        var found = 0
        var exhausted = false
        var first: Grid? = null

        fun run(grid: Grid) {
            if (found >= 2 || exhausted) return
            if (++nodes > budget) {
                exhausted = true
                return
            }
            if (Deducer.propagate(grid) != null) return
            if (grid.unknowns == 0) {
                if (found++ == 0) first = grid
                return
            }
            val level = grid.level
            val cell =
                (0 until level.size)
                    .filter { grid[it] == Grid.UNKNOWN }
                    .maxBy { c -> level.neighbors(c).count { grid[it] != Grid.UNKNOWN } }
            for (guess in intArrayOf(Grid.WATER, Grid.LAND)) {
                val next = grid.copy()
                next[cell] = guess
                run(next)
            }
        }
    }
}
