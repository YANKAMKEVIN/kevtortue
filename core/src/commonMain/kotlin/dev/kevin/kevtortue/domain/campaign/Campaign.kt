package dev.kevin.kevtortue.domain.campaign

import dev.kevin.kevtortue.domain.generator.GenParams
import dev.kevin.kevtortue.domain.generator.LevelGenerator
import dev.kevin.kevtortue.domain.model.Level

/** Une nouveauté de la route, annoncée à l'avance puis débloquée à son niveau. */
enum class Feature(
    val level: Int,
) {
    /** Les grandes îles, jusqu'à six cases et plus. */
    BIG_ISLANDS(11),

    /** Les récifs : de l'eau déjà posée, qu'on ne change pas. */
    REEFS(21),

    /** Les bouées mystère : une île dont la taille est à trouver. */
    MYSTERY(31),
}

/** Ce que le premier passage d'un niveau apprend au joueur (une règle à la fois, par l'action). */
enum class Lesson { WATER, ISLAND, POOL, SAND }

/**
 * La route : 60 lagunes en 6 étapes de 10. Les quatre premières sont faites main (elles apprennent les
 * règles), les autres sont sorties du générateur puis figées ([CampaignLevels]) pour suivre la courbe de
 * difficulté. Après la 60e, la route continue sans fin avec des lagunes générées : pas de mur.
 */
object Campaign {
    const val LEVELS = 60
    const val STAGE = 10
    const val STAGES = LEVELS / STAGE

    fun level(number: Int): Level {
        require(number >= 1) { "Les niveaux commencent à 1" }
        if (number <= LEVELS) return Level.parse(CampaignLevels.ROWS[number - 1].split('/'))
        return LevelGenerator.generate(params(number), seed(number))
    }

    fun lesson(number: Int): Lesson? = Lesson.entries.getOrNull(number - 1)

    /** Étape (0..5) du niveau ; au-delà de la route, la dernière. */
    fun stage(number: Int): Int = ((number - 1) / STAGE).coerceIn(0, STAGES - 1)

    /** Niveaux corsés : le 5e et le 10e de chaque étape. */
    fun isHard(number: Int): Boolean = number > STAGE / 2 && number % (STAGE / 2) == 0

    /** Nouveauté qui apparaît exactement à ce niveau. */
    fun unlockedAt(number: Int): Feature? = Feature.entries.firstOrNull { it.level == number }

    /** Niveaux qu'il reste à gagner avant le prochain nid, une fois [won] niveaux gagnés (1..10). */
    fun toNextChest(won: Int): Int = STAGE - won % STAGE

    /** Nids éclos après [won] niveaux gagnés. */
    fun chests(won: Int): Int = (won / STAGE).coerceAtMost(STAGES)

    /** Graine d'un niveau généré (au-delà de la route, et pour l'outil qui fige la route). */
    fun seed(number: Int): Long = ENDLESS_SEED + number * SEED_STEP

    /** Paramètres du générateur : la lagune grandit d'étape en étape, avec un répit après chaque niveau corsé. */
    fun params(number: Int): GenParams {
        val base = STAGE_PARAMS[stage(number)]
        val hard = isHard(number) || number > LEVELS
        val step = if (number > LEVELS) STAGE - 1 else (number - 1) % STAGE
        val bonus = (if (hard) 1 else 0) + step / GROWTH
        return base.copy(
            minHypotheses = if (hard) base.maxHypotheses else base.minHypotheses,
            maxHypotheses = base.maxHypotheses + bonus,
        )
    }

    private const val GROWTH = 4
    private const val ENDLESS_SEED = 9_000L
    private const val SEED_STEP = 7_919L

    private val STAGE_PARAMS =
        listOf(
            GenParams(5, 5, maxIsland = 4, land = 0.4, maxHypotheses = 0),
            GenParams(5, 6, maxIsland = 6, land = 0.42, maxHypotheses = 0),
            GenParams(6, 6, maxIsland = 6, land = 0.42, reefs = 3, minHypotheses = 0, maxHypotheses = 1),
            GenParams(6, 7, maxIsland = 7, land = 0.42, reefs = 2, mysteries = 1, minHypotheses = 1, maxHypotheses = 2),
            GenParams(7, 7, maxIsland = 8, land = 0.42, reefs = 2, mysteries = 1, minHypotheses = 1, maxHypotheses = 3),
            GenParams(7, 8, maxIsland = 9, land = 0.42, reefs = 2, mysteries = 1, minHypotheses = 2, maxHypotheses = 4),
        )
}
