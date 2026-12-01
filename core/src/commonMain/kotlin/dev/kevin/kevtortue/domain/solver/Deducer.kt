package dev.kevin.kevtortue.domain.solver

import dev.kevin.kevtortue.domain.model.Breach
import dev.kevin.kevtortue.domain.model.Level
import dev.kevin.kevtortue.domain.rules.Analysis
import dev.kevin.kevtortue.domain.rules.Checker
import dev.kevin.kevtortue.domain.rules.Grid

/** Les raisonnements qu'un joueur peut suivre, du plus simple au plus fin. */
enum class Technique {
    /** L'île a atteint sa taille : tout autour, c'est l'eau. */
    ISLAND_FULL,

    /** La case toucherait deux îles numérotées : c'est de l'eau. */
    SEPARATE,

    /** La case rendrait une île trop grande en la reliant à du sable : c'est de l'eau. */
    OVERFLOW,

    /** Trois cases d'eau en carré : la quatrième est une île. */
    POOL,

    /** Aucune île n'a la place d'atteindre la case : c'est de l'eau. */
    UNREACHABLE,

    /** L'île doit grandir et n'a qu'une sortie. */
    ISLAND_EXIT,

    /** L'eau doit rejoindre le reste et n'a qu'une sortie. */
    WATER_EXIT,

    /** Du sable sans nombre doit rejoindre une île et n'a qu'une sortie. */
    SAND_EXIT,

    /** En essayant l'autre choix, une règle finit par casser. */
    HYPOTHESIS,
}

/** Une case déduite : sa nature, le raisonnement, les cases qui l'expliquent, et la règle qui casserait sinon. */
data class Deduction(
    val cell: Int,
    val value: Int,
    val technique: Technique,
    val focus: Set<Int> = emptySet(),
    val breach: Breach? = null,
)

/** Résultat d'une résolution pas à pas : la grille atteinte et le nombre d'hypothèses qu'il a fallu. */
data class Deduced(
    val grid: Grid,
    val steps: Int,
    val hypotheses: Int,
) {
    /** Toutes les cases sont trouvées et la lagune respecte les règles. */
    val complete: Boolean get() = Checker.solved(grid)
}

/**
 * Résolution humaine : chaque déduction est sûre (vraie dans toute solution de la grille actuelle).
 * Sert aux indices qui s'expliquent, à vérifier qu'un niveau se résout sans deviner, et à le noter.
 */
object Deducer {
    /** Prochaine déduction, la plus simple d'abord ; `null` si plus rien ne se déduit. */
    fun next(grid: Grid): Deduction? {
        val a = Analysis(grid)
        return simple(a, all = false).firstOrNull() ?: hypothesis(grid)
    }

    /** Résout autant que possible ; [maxHypotheses] borne le nombre d'hypothèses (difficulté). */
    fun solve(
        level: Level,
        maxHypotheses: Int = Int.MAX_VALUE,
    ): Deduced = solve(Grid.fresh(level), maxHypotheses)

    fun solve(
        start: Grid,
        maxHypotheses: Int = Int.MAX_VALUE,
    ): Deduced {
        val grid = start.copy()
        var steps = 0
        var hypotheses = 0
        var going = true
        while (going && grid.unknowns > 0) {
            val a = Analysis(grid)
            val found = if (Checker.violation(a) == null) simple(a, all = true) else null
            when {
                found == null -> going = false
                found.isNotEmpty() -> {
                    going = applyAll(grid, found)
                    steps += found.size
                }
                else -> {
                    val h = if (hypotheses < maxHypotheses) hypothesis(grid) else null
                    if (h == null) {
                        going = false
                    } else {
                        grid[h.cell] = h.value
                        hypotheses++
                        steps++
                    }
                }
            }
        }
        return Deduced(grid, steps, hypotheses)
    }

    /**
     * Applique les déductions simples jusqu'à ce que plus rien ne bouge. Renvoie la règle enfreinte si la
     * grille se contredit, ou `null` si elle tient.
     */
    fun propagate(grid: Grid): Breach? {
        while (true) {
            val a = Analysis(grid)
            Checker.violation(a)?.let { return it.breach }
            val found = simple(a, all = true)
            if (found.isEmpty()) return null
            for (d in found) {
                val current = grid[d.cell]
                if (current == Grid.UNKNOWN) {
                    grid[d.cell] = d.value
                } else if (current != d.value) {
                    return breachOf(d.technique)
                }
            }
        }
    }

    private fun applyAll(
        grid: Grid,
        found: List<Deduction>,
    ): Boolean {
        for (d in found) {
            val current = grid[d.cell]
            if (current == Grid.UNKNOWN) {
                grid[d.cell] = d.value
            } else if (current != d.value) {
                return false
            }
        }
        return true
    }

    /** La règle que protège chaque raisonnement (ce qui casserait si on l'ignorait). */
    fun breachOf(t: Technique): Breach =
        when (t) {
            Technique.ISLAND_FULL, Technique.OVERFLOW -> Breach.ISLAND_TOO_BIG
            Technique.SEPARATE -> Breach.TWO_NUMBERS
            Technique.POOL -> Breach.POOL
            Technique.UNREACHABLE, Technique.SAND_EXIT -> Breach.NO_NUMBER
            Technique.ISLAND_EXIT -> Breach.ISLAND_TOO_SMALL
            Technique.WATER_EXIT, Technique.HYPOTHESIS -> Breach.WATER_CUT
        }

    /** Déductions directes, par ordre de simplicité ; toutes si [all], sinon la première trouvée. */
    private fun simple(
        a: Analysis,
        all: Boolean,
    ): List<Deduction> {
        val out = ArrayList<Deduction>()
        val passes: List<(Analysis, MutableList<Deduction>) -> Unit> =
            listOf(Techniques::islandFull, Techniques::separate, Techniques::pool, Techniques::unreachable, Techniques::exits)
        for (pass in passes) {
            pass(a, out)
            if (!all && out.isNotEmpty()) return out.take(1)
        }
        return out
    }

    /** Essaie chaque case inconnue dans les deux sens ; garde la première qui mène à une contradiction. */
    private fun hypothesis(grid: Grid): Deduction? {
        val level = grid.level
        val order =
            (0 until level.size)
                .filter { grid[it] == Grid.UNKNOWN }
                .sortedByDescending { c -> level.neighbors(c).count { grid[it] != Grid.UNKNOWN } }
        for (cell in order) {
            for (guess in intArrayOf(Grid.WATER, Grid.LAND)) {
                val trial = grid.copy()
                trial[cell] = guess
                val breach = propagate(trial) ?: continue
                val value = if (guess == Grid.WATER) Grid.LAND else Grid.WATER
                return Deduction(cell, value, Technique.HYPOTHESIS, setOf(cell), breach)
            }
        }
        return null
    }
}
