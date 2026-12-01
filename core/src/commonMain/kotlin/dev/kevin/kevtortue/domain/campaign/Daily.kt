package dev.kevin.kevtortue.domain.campaign

import dev.kevin.kevtortue.domain.generator.GenParams
import dev.kevin.kevtortue.domain.generator.LevelGenerator
import dev.kevin.kevtortue.domain.model.Level

/** La marée du jour : une lagune par jour, la même pour tout le monde (la graine est le jour). */
object Daily {
    private val PARAMS = GenParams(7, 7, maxIsland = 7, land = 0.42, reefs = 2, minHypotheses = 1, maxHypotheses = 3)

    fun level(day: Long): Level = LevelGenerator.generate(PARAMS, DAY_SEED + day * DAY_STEP)

    /** Série après une victoire le jour [day], sachant la dernière victoire [lastDay] et la série [streak]. */
    fun nextStreak(
        day: Long,
        lastDay: Long,
        streak: Int,
    ): Int =
        when (day) {
            lastDay -> streak
            lastDay + 1 -> streak + 1
            else -> 1
        }

    /** Série encore vivante le jour [day] (elle tombe si un jour entier a été sauté). */
    fun liveStreak(
        day: Long,
        lastDay: Long,
        streak: Int,
    ): Int = if (day - lastDay <= 1) streak else 0

    private const val DAY_SEED = 500_000L
    private const val DAY_STEP = 104_729L
}
