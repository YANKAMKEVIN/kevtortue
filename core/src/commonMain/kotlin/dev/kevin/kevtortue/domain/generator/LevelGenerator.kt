package dev.kevin.kevtortue.domain.generator

import dev.kevin.kevtortue.domain.model.Level
import dev.kevin.kevtortue.domain.solver.Deducer
import dev.kevin.kit.random.Mulberry32

/**
 * Paramètres d'une lagune générée. [land] est la part visée de terre ; [maxHypotheses] borne la finesse
 * du raisonnement exigé (0 : tout se déduit directement), [minHypotheses] l'exige au moins.
 */
data class GenParams(
    val width: Int,
    val height: Int,
    val maxIsland: Int,
    val land: Double = 0.42,
    val reefs: Int = 0,
    val mysteries: Int = 0,
    val minHypotheses: Int = 0,
    val maxHypotheses: Int = 0,
)

/**
 * Générateur reproductible (même graine, même lagune) : il dessine une solution au hasard, pose un nombre
 * par île, puis ne garde la lagune que si elle se résout entièrement par déductions sûres. La solution est
 * donc unique, et chaque case peut être expliquée par un indice.
 */
object LevelGenerator {
    private const val TRIES = 400

    fun generate(
        params: GenParams,
        seed: Long,
    ): Level {
        require(params.width >= 2 && params.height >= 2 && params.maxIsland >= 1) { "Lagune impossible : $params" }
        val rng = Mulberry32(seed)
        var fallback: Level? = null
        repeat(TRIES) {
            val water = Layout.draw(params, rng) ?: return@repeat
            val level = clues(params, water, rng)
            val result = Deducer.solve(level, params.maxHypotheses)
            if (!result.complete) return@repeat
            if (result.hypotheses >= params.minHypotheses) return level
            if (fallback == null) fallback = level
        }
        return fallback ?: error("Aucune lagune pour $params (graine $seed)")
    }

    /** Un nombre par île, à une case tirée au hasard ; quelques bouées mystère et récifs si demandé. */
    private fun clues(
        params: GenParams,
        water: BooleanArray,
        rng: Mulberry32,
    ): Level {
        val bare = Level(params.width, params.height, emptyMap())
        val islands = Layout.islands(bare, water)
        val clues = HashMap<Int, Int>()
        val mystery = shuffled(islands.indices.filter { islands[it].size > 1 }, rng).take(params.mysteries).toSet()
        islands.forEachIndexed { k, cells ->
            val at = cells[rng.nextInt(cells.size)]
            clues[at] = if (k in mystery) Level.MYSTERY else cells.size
        }
        val waterCells = water.indices.filter { water[it] }
        val reefs = shuffled(waterCells, rng).take(params.reefs).toSet()
        return Level(params.width, params.height, clues, reefs)
    }

    fun <T> shuffled(
        items: List<T>,
        rng: Mulberry32,
    ): List<T> {
        val list = items.toMutableList()
        for (i in list.lastIndex downTo 1) {
            val j = rng.nextInt(i + 1)
            val t = list[i]
            list[i] = list[j]
            list[j] = t
        }
        return list
    }
}
