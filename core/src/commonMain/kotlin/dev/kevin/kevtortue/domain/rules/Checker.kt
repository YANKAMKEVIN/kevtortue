package dev.kevin.kevtortue.domain.rules

import dev.kevin.kevtortue.domain.model.Breach
import dev.kevin.kevtortue.domain.model.Level
import dev.kevin.kevtortue.domain.model.Violation

/**
 * Cherche une règle déjà enfreinte, quelle que soit la façon de remplir les cases inconnues.
 * Ne se trompe jamais : si une violation est signalée, aucune solution ne prolonge la grille.
 * Sur une grille sans case inconnue, « aucune violation » veut dire « lagune résolue ».
 */
object Checker {
    fun violation(grid: Grid): Violation? = violation(Analysis(grid))

    fun violation(a: Analysis): Violation? =
        pool(a.grid)
            ?: islands(a)
            ?: waterCut(a)
            ?: room(a)

    /** Vrai si la grille est complète et respecte toutes les règles. */
    fun solved(grid: Grid): Boolean = grid.unknowns == 0 && violation(grid) == null

    private fun pool(grid: Grid): Violation? =
        grid.level
            .squares()
            .firstOrNull { sq -> sq.all { grid[it] == Grid.WATER } }
            ?.let { Violation(Breach.POOL, it.toSet()) }

    private fun islands(a: Analysis): Violation? {
        val level = a.level
        a.land.firstOrNull { it.clues.size > 1 }?.let { return Violation(Breach.TWO_NUMBERS, it.cells.toSet()) }
        a.land
            .firstOrNull { g ->
                val v = g.value(level)
                v != null && v != Level.MYSTERY && g.size > v
            }?.let { return Violation(Breach.ISLAND_TOO_BIG, it.cells.toSet()) }
        return null
    }

    /** L'eau doit pouvoir se rejoindre (et, si son total est connu, avoir la place de l'atteindre). */
    private fun waterCut(a: Analysis): Violation? {
        if (a.water.isEmpty()) return null
        val comps = components(a.grid) { it != Grid.LAND }
        val byComp = a.water.groupBy { comps.label[it.cells[0]] }
        if (byComp.size > 1) {
            val smallest = byComp.values.minBy { groups -> groups.sumOf { it.size } }
            return Violation(Breach.WATER_CUT, smallest.flatMap { it.cells.asIterable() }.toSet())
        }
        val total = a.level.waterCount ?: return null
        val comp = byComp.keys.first()
        if (comps.sizes[comp] < total) {
            return Violation(Breach.WATER_CUT, a.water.flatMap { it.cells.asIterable() }.toSet())
        }
        return null
    }

    /** Chaque terre doit pouvoir rejoindre un nombre, et chaque île avoir la place de sa taille. */
    private fun room(a: Analysis): Violation? {
        val level = a.level
        val grid = a.grid
        val comps = components(grid) { it != Grid.WATER }
        val need = IntArray(comps.sizes.size)
        val clued = BooleanArray(comps.sizes.size)
        for ((cell, value) in level.clues) {
            val c = comps.label[cell]
            need[c] += maxOf(value, 1)
            clued[c] = true
        }
        for (c in comps.sizes.indices) {
            val members = comps.members(c)
            val landCells = members.filter { grid[it] == Grid.LAND }.toSet()
            if (landCells.isNotEmpty() && !clued[c]) return Violation(Breach.NO_NUMBER, landCells)
            if (comps.sizes[c] < need[c]) return Violation(Breach.ISLAND_TOO_SMALL, landCells)
        }
        return null
    }

    /** Composantes connexes des cases qui vérifient [passable]. */
    class Components(
        val label: IntArray,
        val sizes: IntArray,
    ) {
        fun members(c: Int): List<Int> = label.indices.filter { label[it] == c }
    }

    fun components(
        grid: Grid,
        passable: (Int) -> Boolean,
    ): Components {
        val level = grid.level
        val label = IntArray(level.size) { -1 }
        val sizes = ArrayList<Int>()
        val stack = IntArray(level.size)
        for (start in 0 until level.size) {
            if (label[start] >= 0 || !passable(grid[start])) continue
            val id = sizes.size
            var count = 0
            var top = 0
            stack[top++] = start
            label[start] = id
            while (top > 0) {
                val c = stack[--top]
                count++
                for (n in level.neighbors(c)) {
                    if (label[n] < 0 && passable(grid[n])) {
                        label[n] = id
                        stack[top++] = n
                    }
                }
            }
            sizes += count
        }
        return Components(label, sizes.toIntArray())
    }
}
