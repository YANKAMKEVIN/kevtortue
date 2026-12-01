package dev.kevin.kevtortue.domain

import dev.kevin.kevtortue.SMALL
import dev.kevin.kevtortue.domain.campaign.Campaign
import dev.kevin.kevtortue.domain.model.Level
import dev.kevin.kevtortue.domain.rules.Checker
import dev.kevin.kevtortue.domain.rules.Grid
import dev.kevin.kevtortue.domain.solver.Count
import dev.kevin.kevtortue.domain.solver.Deducer
import dev.kevin.kevtortue.domain.solver.Solver
import dev.kevin.kevtortue.domain.solver.Verdict
import dev.kevin.kevtortue.waterCells
import dev.kevin.kit.random.Mulberry32
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SolverTest {
    /** Toutes les façons de remplir la lagune, essayées une à une : la référence. */
    private fun bruteForce(level: Level): List<BooleanArray> {
        val free = (0 until level.size).filter { !level.isFixed(it) }
        val found = ArrayList<BooleanArray>()
        for (mask in 0 until (1 shl free.size)) {
            val g = Grid.fresh(level)
            free.forEachIndexed { k, c -> g[c] = if (mask and (1 shl k) != 0) Grid.WATER else Grid.LAND }
            if (Checker.solved(g)) found += BooleanArray(level.size) { g[it] == Grid.WATER }
        }
        return found
    }

    private fun randomLevel(rng: Mulberry32): Level {
        val w = 3 + rng.nextInt(2)
        val h = 3
        val clues = HashMap<Int, Int>()
        repeat(2 + rng.nextInt(2)) {
            val v = rng.nextInt(5)
            clues[rng.nextInt(w * h)] = v
        }
        return Level(w, h, clues)
    }

    @Test
    fun `la solution unique de SMALL est trouvee`() {
        val c = Solver.count(SMALL)
        assertEquals(Verdict.UNIQUE, c.verdict)
        assertEquals(listOf(1, 3, 4, 5, 6), assertNotNull(c.water).waterCells())
        assertContentEquals(c.water, Solver.solution(SMALL))
    }

    @Test
    fun `le solveur et les deductions s'accordent avec l'essai exhaustif`() {
        val rng = Mulberry32(42)
        val seen = HashSet<Verdict>()
        repeat(TRIALS) {
            val level = randomLevel(rng)
            val all = bruteForce(level)
            val c = Solver.count(level)
            val expected =
                when (all.size) {
                    0 -> Verdict.NONE
                    1 -> Verdict.UNIQUE
                    else -> Verdict.MANY
                }
            assertEquals(expected, c.verdict, "${level.encode()}")
            seen += c.verdict
            if (c.verdict == Verdict.UNIQUE) assertContentEquals(all[0], c.water)
            val d = Deducer.solve(level)
            if (d.complete && Checker.solved(d.grid)) {
                assertEquals(Verdict.UNIQUE, expected, "déduction fausse sur ${level.encode()}")
                assertContentEquals(all[0], BooleanArray(level.size) { d.grid[it] == Grid.WATER })
            }
        }
        assertEquals(setOf(Verdict.NONE, Verdict.UNIQUE, Verdict.MANY), seen)
    }

    @Test
    fun `une recherche trop longue le dit`() {
        val number = (1..Campaign.LEVELS).first { Deducer.solve(Campaign.level(it), maxHypotheses = 0).complete.not() }
        val c = Solver.count(Campaign.level(number), budget = 1)
        assertEquals(Verdict.UNKNOWN, c.verdict)
        assertNull(c.water)
        assertNull(Solver.solution(Level(2, 2, mapOf(0 to 1, 3 to 1))))
    }

    @Test
    fun `deux comptages identiques sont egaux`() {
        assertEquals(Solver.count(SMALL), Solver.count(SMALL))
        assertEquals(Solver.count(SMALL).hashCode(), Solver.count(SMALL).hashCode())
        assertNotEquals<Count>(Solver.count(SMALL), Count(Verdict.NONE))
        assertTrue(Solver.count(SMALL).nodes >= 1)
    }

    private companion object {
        const val TRIALS = 400
    }
}
