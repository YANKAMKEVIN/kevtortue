package dev.kevin.kevtortue.domain.solver

import dev.kevin.kevtortue.domain.model.Level
import dev.kevin.kevtortue.domain.rules.Analysis
import dev.kevin.kevtortue.domain.rules.Grid

/** Les raisonnements directs du [Deducer], chacun sûr à lui seul. */
internal object Techniques {
    private const val FAR = Int.MAX_VALUE / 2

    /** Île complète : ses voisines inconnues sont de l'eau. */
    fun islandFull(
        a: Analysis,
        out: MutableList<Deduction>,
    ) {
        val level = a.level
        for (g in a.land) {
            val v = g.value(level) ?: continue
            if (v == Level.MYSTERY || g.size != v) continue
            val focus = g.cells.toSet()
            g.liberties.forEach { out += Deduction(it, Grid.WATER, Technique.ISLAND_FULL, focus) }
        }
    }

    /** Une case qui relierait deux nombres, ou ferait déborder une île : de l'eau. */
    fun separate(
        a: Analysis,
        out: MutableList<Deduction>,
    ) {
        for (c in 0 until a.level.size) {
            if (a.grid[c] == Grid.UNKNOWN) separating(a, c)?.let { out += it }
        }
    }

    private fun separating(
        a: Analysis,
        c: Int,
    ): Deduction? {
        val level = a.level
        val touching =
            level
                .neighbors(c)
                .map { a.landOf[it] }
                .filter { it >= 0 }
                .distinct()
                .map { a.land[it] }
        if (touching.size < 2) return null
        val clued = touching.filter { it.clues.isNotEmpty() }
        val focus = touching.flatMap { it.cells.asIterable() }.toSet()
        if (clued.sumOf { it.clues.size } >= 2) return Deduction(c, Grid.WATER, Technique.SEPARATE, focus)
        val v = clued.singleOrNull()?.value(level) ?: return null
        val overflow = v != Level.MYSTERY && 1 + touching.sumOf { it.size } > v
        return if (overflow) Deduction(c, Grid.WATER, Technique.OVERFLOW, focus) else null
    }

    /** Trois cases d'eau en carré : la quatrième est de la terre. */
    fun pool(
        a: Analysis,
        out: MutableList<Deduction>,
    ) {
        val grid = a.grid
        for (sq in a.level.squares()) {
            val unknown = sq.filter { grid[it] == Grid.UNKNOWN }
            if (unknown.size == 1 && sq.count { grid[it] == Grid.WATER } == 3) {
                out += Deduction(unknown[0], Grid.LAND, Technique.POOL, sq.filter { it != unknown[0] }.toSet())
            }
        }
    }

    /** Cases qu'aucune île numérotée ne peut atteindre avec les cases qu'il lui reste : de l'eau. */
    fun unreachable(
        a: Analysis,
        out: MutableList<Deduction>,
    ) {
        val level = a.level
        val reached = BooleanArray(level.size)
        for (gi in a.land.indices) reach(a, gi, reached)
        for (c in 0 until level.size) {
            if (a.grid[c] == Grid.UNKNOWN && !reached[c]) out += Deduction(c, Grid.WATER, Technique.UNREACHABLE)
        }
    }

    /** Marque dans [reached] les cases que l'île du groupe [gi] peut atteindre (parcours en largeur borné). */
    private fun reach(
        a: Analysis,
        gi: Int,
        reached: BooleanArray,
    ) {
        val level = a.level
        val g = a.land[gi]
        val v = g.value(level) ?: return
        val budget = if (v == Level.MYSTERY) FAR else v - g.size
        if (budget <= 0) return
        val dist = IntArray(level.size) { -1 }
        val queue = IntArray(level.size)
        var head = 0
        var tail = 0
        g.cells.forEach {
            dist[it] = 0
            queue[tail++] = it
        }
        while (head < tail) {
            val c = queue[head++]
            if (dist[c] >= budget) continue
            for (n in level.neighbors(c)) {
                if (dist[n] < 0 && a.grid[n] != Grid.WATER && canJoin(a, gi, n)) {
                    dist[n] = dist[c] + 1
                    reached[n] = true
                    queue[tail++] = n
                }
            }
        }
    }

    /** La case [c] peut-elle appartenir à l'île du groupe [gi] sans toucher une autre île numérotée ? */
    private fun canJoin(
        a: Analysis,
        gi: Int,
        c: Int,
    ): Boolean {
        val own = a.landOf[c]
        if (own >= 0 && own != gi && a.land[own].clues.isNotEmpty()) return false
        return a.level.neighbors(c).none { n ->
            val g = a.landOf[n]
            g >= 0 && g != gi && a.land[g].clues.isNotEmpty()
        }
    }

    /** Une île qui doit grandir, une eau qui doit se rejoindre, un sable sans nombre : s'il n'y a qu'une sortie, on la prend. */
    fun exits(
        a: Analysis,
        out: MutableList<Deduction>,
    ) {
        val level = a.level
        for (g in a.land) {
            if (g.liberties.size != 1) continue
            val v = g.value(level)
            val focus = g.cells.toSet()
            when {
                g.clues.isEmpty() -> out += Deduction(g.liberties[0], Grid.LAND, Technique.SAND_EXIT, focus)
                v != null && v != Level.MYSTERY && g.size < v -> out += Deduction(g.liberties[0], Grid.LAND, Technique.ISLAND_EXIT, focus)
            }
        }
        val total = level.waterCount
        for (g in a.water) {
            if (g.liberties.size != 1) continue
            val more = a.water.size > 1 || (total != null && g.size < total)
            if (more) out += Deduction(g.liberties[0], Grid.WATER, Technique.WATER_EXIT, g.cells.toSet())
        }
    }
}
