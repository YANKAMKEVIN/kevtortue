package dev.kevin.kevtortue.scene

import dev.kevin.kevtortue.SMALL
import dev.kevin.kevtortue.domain.campaign.Campaign
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class BoardGeometryTest {
    @Test
    fun `la lagune est centree et ses cases carrees`() {
        val g = BoardGeometry(360f, 500f, SMALL)
        assertEquals(72f, g.cell)
        assertEquals(g.cell * 3, g.boardWidth)
        assertEquals((360f - g.boardWidth) / 2, g.left)
        assertEquals((500f - g.boardHeight) / 2, g.top)
        assertEquals(Pt(g.left + g.cell * 1.5f, g.top + g.cell * 2.5f), g.center(7))
    }

    @Test
    fun `on retrouve la case touchee et rien hors de la lagune`() {
        val g = BoardGeometry(360f, 500f, SMALL)
        for (i in 0 until SMALL.size) {
            val c = g.center(i)
            assertEquals(i, g.cellAt(c.x, c.y))
        }
        assertNull(g.cellAt(g.left - 1, g.top + 1))
        assertNull(g.cellAt(g.left + 1, g.top - 1))
        assertNull(g.cellAt(g.left + g.boardWidth + 1, g.top + 1))
        assertNull(g.cellAt(g.left + 1, g.top + g.boardHeight + 1))
    }

    @Test
    fun `sur un telephone de 360 dp les cases font au moins 44 dp`() {
        for (n in 1..Campaign.LEVELS + 1) {
            val level = Campaign.level(n)
            val g = BoardGeometry(PHONE_WIDTH, BOARD_HEIGHT, level)
            assertTrue(g.cell >= MIN_TARGET, "niveau $n : ${g.cell}")
        }
    }

    @Test
    fun `les courbes d'animation partent de 0 et arrivent a 1`() {
        assertEquals(0f, BoardGeometry.easeOut(0f))
        assertEquals(1f, BoardGeometry.easeOut(1f))
        assertEquals(1f, BoardGeometry.overshoot(1f), 1e-4f)
        assertEquals(0f, BoardGeometry.overshoot(0f), 1e-4f)
        assertTrue(BoardGeometry.overshoot(0.8f) > 1f)
    }

    private companion object {
        const val PHONE_WIDTH = 360f

        /** Hauteur laissée au plateau sur un écran de 800 dp (barres, bandeau, outils). */
        const val BOARD_HEIGHT = 560f
        const val MIN_TARGET = 44f
    }
}
