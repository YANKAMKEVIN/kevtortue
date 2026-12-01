package dev.kevin.kevtortue.domain.generator

import dev.kevin.kevtortue.domain.model.Level
import dev.kevin.kit.random.Mulberry32

/**
 * Dessine une solution valide au hasard : on part d'une lagune toute en eau et on fait pousser des îles
 * case par case (sans couper l'eau, sans coller deux îles), d'abord pour casser chaque carré d'eau, puis
 * jusqu'à la part de terre visée.
 */
internal object Layout {
    private const val GROW_TRIES = 6

    /** Eau (`true`) / terre ; `null` si un carré d'eau n'a pas pu être cassé. */
    fun draw(
        params: GenParams,
        rng: Mulberry32,
    ): BooleanArray? {
        val level = Level(params.width, params.height, emptyMap())
        val water = BooleanArray(level.size) { true }
        val island = IntArray(level.size) { -1 }
        val sizes = ArrayList<Int>()
        val targetLand = (level.size * params.land).toInt()
        var landCount = 0
        var guard = 0
        while (guard++ < level.size * GROW_TRIES) {
            val pools = level.squares().filter { sq -> sq.all { water[it] } }
            val candidates =
                if (pools.isNotEmpty()) {
                    pools[rng.nextInt(pools.size)].toList()
                } else if (landCount < targetLand) {
                    water.indices.filter { water[it] }
                } else {
                    return water
                }
            val cell = candidates[rng.nextInt(candidates.size)]
            if (tryLand(level, water, island, sizes, cell, params.maxIsland)) landCount++
        }
        return null
    }

    private fun tryLand(
        level: Level,
        water: BooleanArray,
        island: IntArray,
        sizes: MutableList<Int>,
        cell: Int,
        maxIsland: Int,
    ): Boolean {
        val near =
            level
                .neighbors(cell)
                .map { island[it] }
                .filter { it >= 0 }
                .distinct()
        if (near.size > 1) return false
        if (near.size == 1 && sizes[near[0]] >= maxIsland) return false
        water[cell] = false
        if (!connected(level, water)) {
            water[cell] = true
            return false
        }
        if (near.isEmpty()) {
            island[cell] = sizes.size
            sizes += 1
        } else {
            island[cell] = near[0]
            sizes[near[0]]++
        }
        return true
    }

    /** L'eau restante est-elle d'un seul tenant (et non vide) ? */
    private fun connected(
        level: Level,
        water: BooleanArray,
    ): Boolean {
        val start = water.indexOfFirst { it }
        if (start < 0) return false
        val seen = BooleanArray(level.size)
        val stack = ArrayList<Int>()
        stack += start
        seen[start] = true
        var count = 0
        while (stack.isNotEmpty()) {
            val c = stack.removeAt(stack.lastIndex)
            count++
            for (n in level.neighbors(c)) {
                if (water[n] && !seen[n]) {
                    seen[n] = true
                    stack += n
                }
            }
        }
        return count == water.count { it }
    }

    /** Les îles d'une solution, chacune par ses cases. */
    fun islands(
        level: Level,
        water: BooleanArray,
    ): List<List<Int>> {
        val seen = BooleanArray(level.size)
        val result = ArrayList<List<Int>>()
        for (start in 0 until level.size) {
            if (water[start] || seen[start]) continue
            val cells = ArrayList<Int>()
            val stack = arrayListOf(start)
            seen[start] = true
            while (stack.isNotEmpty()) {
                val c = stack.removeAt(stack.lastIndex)
                cells += c
                for (n in level.neighbors(c)) {
                    if (!water[n] && !seen[n]) {
                        seen[n] = true
                        stack += n
                    }
                }
            }
            result += cells.sorted()
        }
        return result
    }
}
