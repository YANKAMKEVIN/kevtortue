package dev.kevin.kevtortue.domain

import dev.kevin.kevtortue.SMALL
import dev.kevin.kevtortue.domain.campaign.Campaign
import dev.kevin.kevtortue.domain.model.Breach
import dev.kevin.kevtortue.domain.rules.Grid
import dev.kevin.kevtortue.domain.solver.Deducer
import dev.kevin.kevtortue.domain.solver.Technique
import dev.kevin.kevtortue.grid
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DeducerTest {
    @Test
    fun `une ile complete s'entoure d'eau`() {
        val d = assertNotNull(Deducer.next(grid("1.../..../...2")))
        assertEquals(Technique.ISLAND_FULL, d.technique)
        assertEquals(1, d.cell)
        assertEquals(Grid.WATER, d.value)
        assertEquals(setOf(0), d.focus)
    }

    @Test
    fun `une case entre deux nombres est de l'eau`() {
        val d = assertNotNull(Deducer.next(grid("2.2/.../...")))
        assertEquals(Technique.SEPARATE, d.technique)
        assertEquals(1, d.cell)
        assertEquals(Grid.WATER, d.value)
    }

    @Test
    fun `une case qui ferait deborder une ile est de l'eau`() {
        val d = assertNotNull(Deducer.next(grid("3#./..#/...")))
        assertEquals(Technique.OVERFLOW, d.technique)
        assertEquals(2, d.cell)
    }

    @Test
    fun `trois cases d'eau en carre - la quatrieme est une ile`() {
        val d = assertNotNull(Deducer.next(grid("~~../~.../..../...4")))
        assertEquals(Technique.POOL, d.technique)
        assertEquals(5, d.cell)
        assertEquals(Grid.LAND, d.value)
        assertEquals(setOf(0, 1, 4), d.focus)
    }

    @Test
    fun `une case hors de portee de toute ile est de l'eau`() {
        val d = assertNotNull(Deducer.next(grid("2..../...../.....")))
        assertEquals(Technique.UNREACHABLE, d.technique)
        assertEquals(2, d.cell)
    }

    @Test
    fun `une ile sans autre sortie la prend`() {
        val d = assertNotNull(Deducer.next(grid("3~~/.~~/#~#")))
        assertEquals(Technique.ISLAND_EXIT, d.technique)
        assertEquals(3, d.cell)
        assertEquals(Grid.LAND, d.value)
    }

    @Test
    fun `du sable sans nombre et sans autre sortie la prend`() {
        val d = assertNotNull(Deducer.next(grid("?#~/#.#/~#~")))
        assertEquals(Technique.SAND_EXIT, d.technique)
        assertEquals(4, d.cell)
    }

    @Test
    fun `la lagune SMALL se resout sans hypothese`() {
        val d = Deducer.solve(SMALL)
        assertTrue(d.complete)
        assertEquals(0, d.hypotheses)
        assertEquals(listOf(1, 3, 4, 5, 6), (0 until 9).filter { d.grid[it] == Grid.WATER })
    }

    @Test
    fun `une contradiction est reconnue et nommee`() {
        assertEquals(Breach.ISLAND_TOO_BIG, Deducer.propagate(grid("1#./.../...")))
        assertNull(Deducer.propagate(grid("1.1/.../..2")))
        assertNotNull(Deducer.propagate(grid("1../.../..2")))
        Technique.entries.forEach { assertNotNull(Deducer.breachOf(it)) }
        assertEquals(Breach.POOL, Deducer.breachOf(Technique.POOL))
    }

    @Test
    fun `une hypothese s'explique par la regle qui casserait`() {
        val number = (1..Campaign.LEVELS).first { Deducer.solve(Campaign.level(it)).hypotheses > 0 }
        val g = Grid.fresh(Campaign.level(number))
        var found = false
        while (!found) {
            val d = assertNotNull(Deducer.next(g))
            if (d.technique == Technique.HYPOTHESIS) {
                assertNotNull(d.breach)
                assertEquals(setOf(d.cell), d.focus)
                found = true
            }
            g[d.cell] = d.value
        }
        assertTrue(found)
    }

    @Test
    fun `chaque raisonnement sert quelque part sur la route`() {
        val used = HashSet<Technique>()
        for (n in 1..Campaign.LEVELS) {
            val g = Grid.fresh(Campaign.level(n))
            while (true) {
                val d = Deducer.next(g) ?: break
                used += d.technique
                g[d.cell] = d.value
            }
        }
        assertEquals(Technique.entries.toSet(), used)
    }

    @Test
    fun `sans hypothese permise la resolution s'arrete`() {
        val number = (1..Campaign.LEVELS).first { Deducer.solve(Campaign.level(it)).hypotheses > 0 }
        assertFalse(Deducer.solve(Campaign.level(number), maxHypotheses = 0).complete)
    }
}
