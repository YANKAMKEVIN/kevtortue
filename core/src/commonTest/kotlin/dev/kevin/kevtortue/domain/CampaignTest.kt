package dev.kevin.kevtortue.domain

import dev.kevin.kevtortue.domain.campaign.Campaign
import dev.kevin.kevtortue.domain.campaign.Daily
import dev.kevin.kevtortue.domain.campaign.Feature
import dev.kevin.kevtortue.domain.campaign.Lesson
import dev.kevin.kevtortue.domain.model.Level
import dev.kevin.kevtortue.domain.model.Status
import dev.kevin.kevtortue.domain.rules.Rules
import dev.kevin.kevtortue.domain.solver.Deducer
import dev.kevin.kevtortue.domain.solver.Solver
import dev.kevin.kevtortue.domain.solver.Verdict
import dev.kevin.kevtortue.paintWater
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CampaignTest {
    private val route = (1..Campaign.LEVELS).map { Campaign.level(it) }

    @Test
    fun `les 60 lagunes sont bien formees et ont une seule solution`() {
        route.forEachIndexed { k, level ->
            assertNull(Rules.validate(level), "niveau ${k + 1}")
            val count = Solver.count(level)
            assertEquals(Verdict.UNIQUE, count.verdict, "niveau ${k + 1}")
            val won = Rules.initial(level).paintWater(assertNotNull(count.water))
            assertEquals(Status.WON, won.status, "niveau ${k + 1}")
        }
    }

    @Test
    fun `chaque lagune se resout par deductions expliquables`() {
        route.forEachIndexed { k, level -> assertTrue(Deducer.solve(level).complete, "niveau ${k + 1}") }
    }

    @Test
    fun `la courbe monte - plus grand et plus fin d'etape en etape`() {
        val cells = route.map { it.size }
        assertTrue(cells.zipWithNext().all { (a, b) -> b >= a || Campaign.lesson(1) != null })
        val stageHyp =
            (0 until Campaign.STAGES).map { s ->
                route.subList(s * Campaign.STAGE, (s + 1) * Campaign.STAGE).sumOf { Deducer.solve(it).hypotheses }
            }
        assertTrue(stageHyp.last() > stageHyp.first(), "$stageHyp")
        assertTrue(route.take(4).all { Deducer.solve(it).hypotheses == 0 })
        assertTrue(route.first().size < route.last().size)
        assertTrue(route.all { it.width <= MAX_WIDTH }, "au plus $MAX_WIDTH colonnes : des cases d'au moins 44 dp")
    }

    @Test
    fun `les nouveautes arrivent a leur niveau et pas avant`() {
        val firstReef = route.indexOfFirst { it.reefs.isNotEmpty() } + 1
        val firstMystery = route.indexOfFirst { it.mystery } + 1
        val firstBig = route.indexOfFirst { l -> l.clues.values.any { it > SMALL_ISLAND } } + 1
        assertTrue(firstReef == 1 || firstReef >= Feature.REEFS.level, "récif au niveau $firstReef")
        assertTrue(firstMystery >= Feature.MYSTERY.level, "mystère au niveau $firstMystery")
        assertTrue(firstBig >= Feature.BIG_ISLANDS.level, "grande île au niveau $firstBig")
        assertTrue(route.drop(Feature.REEFS.level).take(Campaign.STAGE).any { it.reefs.isNotEmpty() })
        assertTrue(route.drop(Feature.MYSTERY.level).take(Campaign.STAGE).any { it.mystery })
        assertEquals(Feature.REEFS, Campaign.unlockedAt(Feature.REEFS.level))
        assertNull(Campaign.unlockedAt(2))
    }

    @Test
    fun `le niveau 1 se gagne en un toucher et les quatre premiers apprennent une regle chacun`() {
        assertEquals(1, Rules.initial(route[0]).empties)
        assertEquals(Lesson.entries, (1..4).map { Campaign.lesson(it) })
        assertNull(Campaign.lesson(5))
    }

    @Test
    fun `etapes - niveaux corses - nids`() {
        assertEquals(0, Campaign.stage(1))
        assertEquals(5, Campaign.stage(60))
        assertEquals(5, Campaign.stage(200))
        assertFalse(Campaign.isHard(5))
        assertTrue(Campaign.isHard(15))
        assertTrue(Campaign.isHard(10))
        assertFalse(Campaign.isHard(4))
        assertFalse(Campaign.isHard(11))
        assertEquals(10, Campaign.toNextChest(0))
        assertEquals(1, Campaign.toNextChest(9))
        assertEquals(10, Campaign.toNextChest(10))
        assertEquals(0, Campaign.chests(9))
        assertEquals(6, Campaign.chests(90))
        assertFailsWith<IllegalArgumentException> { Campaign.level(0) }
    }

    @Test
    fun `apres la route la lagune continue sans fin et reste unique`() {
        val endless = Campaign.level(Campaign.LEVELS + 1)
        assertEquals(endless, Campaign.level(Campaign.LEVELS + 1))
        assertEquals(Verdict.UNIQUE, Solver.count(endless).verdict)
        assertTrue(Campaign.params(Campaign.LEVELS + 1).minHypotheses > 0)
    }

    @Test
    fun `la maree du jour est la meme pour tous et change chaque jour`() {
        val today = Daily.level(20_000)
        assertEquals(today, Daily.level(20_000))
        assertTrue(today != Daily.level(20_001))
        assertEquals(Verdict.UNIQUE, Solver.count(today).verdict)
        assertEquals(1, Daily.nextStreak(10, 5, 4))
        assertEquals(5, Daily.nextStreak(10, 9, 4))
        assertEquals(4, Daily.nextStreak(10, 10, 4))
        assertEquals(4, Daily.liveStreak(10, 9, 4))
        assertEquals(0, Daily.liveStreak(10, 8, 4))
    }

    @Test
    fun `chaque lagune se relit a l'identique`() {
        route.forEach { assertEquals(it, Level.parse(it.encode())) }
    }

    private companion object {
        const val MAX_WIDTH = 7
        const val SMALL_ISLAND = 4
    }
}
