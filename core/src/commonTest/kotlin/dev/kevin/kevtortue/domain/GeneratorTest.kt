package dev.kevin.kevtortue.domain

import dev.kevin.kevtortue.domain.generator.GenParams
import dev.kevin.kevtortue.domain.generator.LevelGenerator
import dev.kevin.kevtortue.domain.model.Level
import dev.kevin.kevtortue.domain.solver.Deducer
import dev.kevin.kevtortue.domain.solver.Solver
import dev.kevin.kevtortue.domain.solver.Verdict
import dev.kevin.kit.random.Mulberry32
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class GeneratorTest {
    @Test
    fun `meme graine meme lagune - graine differente lagune differente`() {
        val p = GenParams(5, 5, maxIsland = 4)
        assertEquals(LevelGenerator.generate(p, 12), LevelGenerator.generate(p, 12))
        assertTrue(LevelGenerator.generate(p, 12) != LevelGenerator.generate(p, 13))
    }

    @Test
    fun `les lagunes generees ont une solution unique et respectent leurs parametres`() {
        val p = GenParams(6, 6, maxIsland = 5, reefs = 2, mysteries = 1, maxHypotheses = 2)
        repeat(SAMPLES) { seed ->
            val level = LevelGenerator.generate(p, seed * 31L)
            assertEquals(6, level.width)
            assertEquals(2, level.reefs.size)
            assertEquals(1, level.clues.values.count { it == Level.MYSTERY })
            assertTrue(level.clues.values.all { it <= p.maxIsland })
            assertEquals(Verdict.UNIQUE, Solver.count(level).verdict)
            assertTrue(Deducer.solve(level, p.maxHypotheses).complete)
        }
    }

    @Test
    fun `une exigence d'hypotheses est tenue quand c'est possible`() {
        val p = GenParams(7, 7, maxIsland = 7, minHypotheses = 1, maxHypotheses = 3)
        val level = LevelGenerator.generate(p, 3)
        assertTrue(Deducer.solve(level).hypotheses >= 1)
    }

    @Test
    fun `des parametres impossibles sont refuses`() {
        assertFailsWith<IllegalArgumentException> { LevelGenerator.generate(GenParams(1, 4, maxIsland = 1), 1) }
        assertFailsWith<IllegalArgumentException> { LevelGenerator.generate(GenParams(4, 4, maxIsland = 0), 1) }
    }

    @Test
    fun `le melange garde les memes elements`() {
        val list = (1..10).toList()
        assertEquals(list, LevelGenerator.shuffled(list, Mulberry32(5)).sorted())
    }

    private companion object {
        const val SAMPLES = 8
    }
}
