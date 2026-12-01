package dev.kevin.kevtortue.domain

import dev.kevin.kevtortue.domain.model.Level
import dev.kevin.kevtortue.lagoon
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LevelTest {
    @Test
    fun `une lagune se relit telle qu'elle s'ecrit`() {
        val rows = listOf("1.~", "?.A", "..9")
        val level = Level.parse(rows)
        assertEquals(rows, level.encode())
        assertEquals(3, level.width)
        assertEquals(3, level.height)
        assertEquals(1, level.clues[0])
        assertEquals(Level.MYSTERY, level.clues[3])
        assertEquals(10, level.clues[5])
        assertEquals(setOf(2), level.reefs)
        assertTrue(level.mystery)
        assertNull(level.waterCount)
    }

    @Test
    fun `les voisines et les carres suivent la grille`() {
        val level = lagoon("..../..../....")
        assertContentEquals(intArrayOf(1, 4), level.neighbors(0))
        assertContentEquals(intArrayOf(1, 4, 6, 9), level.neighbors(5))
        assertContentEquals(intArrayOf(7, 10), level.neighbors(11))
        assertEquals(6, level.squares().size)
        assertContentEquals(intArrayOf(5, 6, 9, 10), level.squares()[4])
        assertEquals(6, level.index(2, 1))
        assertEquals(2, level.x(6))
        assertEquals(1, level.y(6))
    }

    @Test
    fun `l'eau a trouver se deduit des nombres`() {
        val level = lagoon("2../..1")
        assertEquals(3, level.waterCount)
        assertFalse(level.mystery)
        assertTrue(level.isFixed(0))
        assertFalse(level.isFixed(1))
    }

    @Test
    fun `les nombres au-dela de 9 s'ecrivent en lettres`() {
        assertEquals('9', Level.clueChar(9))
        assertEquals('A', Level.clueChar(10))
        assertEquals('F', Level.clueChar(15))
    }

    @Test
    fun `une lagune mal ecrite est refusee`() {
        assertFailsWith<IllegalArgumentException> { Level.parse(listOf("1.", "...")) }
        assertFailsWith<IllegalArgumentException> { Level.parse(listOf("1x")) }
        assertFailsWith<IllegalArgumentException> { Level.parse(emptyList()) }
    }
}
