package dev.kevin.kevtortue.domain

import dev.kevin.kevtortue.CROSS
import dev.kevin.kevtortue.SMALL
import dev.kevin.kevtortue.domain.model.Breach
import dev.kevin.kevtortue.domain.model.Level
import dev.kevin.kevtortue.domain.model.Mark
import dev.kevin.kevtortue.domain.model.MoveResult
import dev.kevin.kevtortue.domain.model.Status
import dev.kevin.kevtortue.domain.rules.Checker
import dev.kevin.kevtortue.domain.rules.Grid
import dev.kevin.kevtortue.domain.rules.Rules
import dev.kevin.kevtortue.grid
import dev.kevin.kevtortue.lagoon
import dev.kevin.kevtortue.tap
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RulesTest {
    @Test
    fun `au depart seuls les recifs sont peints`() {
        val s = Rules.initial(CROSS)
        assertEquals(Status.PLAYING, s.status)
        assertEquals(4, s.water)
        assertEquals(1, s.empties)
        assertEquals(Mark.EMPTY, s.mark(4))
    }

    @Test
    fun `le niveau 1 se gagne en un toucher`() {
        val s = Rules.initial(CROSS).tap(4)
        assertEquals(Status.WON, s.status)
        assertNull(s.violation)
    }

    @Test
    fun `un toucher fait tourner la case - vide eau sable vide`() {
        val s0 = Rules.initial(SMALL)
        val s1 = s0.tap(4)
        assertEquals(Mark.WATER, s1.mark(4))
        val r = Rules.tap(s1, 4)
        assertIs<MoveResult.Marked>(r)
        assertEquals(Mark.WATER, r.from)
        assertEquals(Mark.SAND, r.state.mark(4))
        assertEquals(Mark.EMPTY, r.state.tap(4).mark(4))
        assertEquals(Mark.WATER, Rules.next(Mark.EMPTY))
    }

    @Test
    fun `nombres et recifs ne bougent pas et le hors-jeu est ignore`() {
        val s = Rules.initial(CROSS)
        assertEquals(MoveResult.Fixed(0), Rules.tap(s, 0))
        assertEquals(MoveResult.Fixed(1), Rules.tap(s, 1))
        assertEquals(MoveResult.Ignored, Rules.tap(s, -1))
        assertEquals(MoveResult.Ignored, Rules.tap(s, 99))
        assertEquals(MoveResult.Ignored, Rules.paint(s, 4, Mark.EMPTY))
        assertEquals(MoveResult.Fixed(0), Rules.paint(s, 0, Mark.WATER))
        assertEquals(MoveResult.Ignored, Rules.paint(s, 99, Mark.WATER))
        val won = s.tap(4)
        assertEquals(MoveResult.Ignored, Rules.tap(won, 4))
        assertEquals(MoveResult.Ignored, Rules.paint(won, 4, Mark.SAND))
    }

    @Test
    fun `la solution de SMALL gagne meme sans sable`() {
        val s = Rules.initial(SMALL).tap(1, 3, 4, 5, 6)
        assertEquals(Status.WON, s.status)
        val withSand = Rules.initial(SMALL).tap(7, 7, 1, 3, 4, 5, 6)
        assertEquals(Status.WON, withSand.status)
    }

    @Test
    fun `un carre d'eau fait perdre et montre ses quatre cases`() {
        val s = Rules.initial(lagoon("3..../...../...../....1")).tap(6, 7, 11, 12)
        assertEquals(Status.LOST, s.status)
        assertEquals(Breach.POOL, s.violation?.breach)
        assertEquals(setOf(6, 7, 11, 12), s.violation?.cells)
    }

    @Test
    fun `une ile trop grande fait perdre`() {
        val s = Rules.initial(lagoon("2.../..../...1")).tap(1, 1, 2, 2)
        assertEquals(Breach.ISLAND_TOO_BIG, s.violation?.breach)
        assertEquals(setOf(0, 1, 2), s.violation?.cells)
    }

    @Test
    fun `du sable qui relie deux nombres fait perdre`() {
        val s = Rules.initial(lagoon("3.3/.../...")).tap(1, 1)
        assertEquals(Breach.TWO_NUMBERS, s.violation?.breach)
    }

    @Test
    fun `de l'eau enfermee fait perdre`() {
        // L'eau du coin est murée par le sable : elle ne rejoindra jamais l'autre eau.
        val s = Rules.initial(lagoon("...../...../....3")).tap(0, 1, 1, 5, 5)
        assertEquals(Breach.WATER_CUT, s.violation?.breach)
        assertEquals(setOf(0), s.violation?.cells)
    }

    @Test
    fun `de l'eau sans la place d'atteindre son total fait perdre`() {
        // Total d'eau connu : 9 - 2 = 7 cases, mais l'eau du coin est murée par le sable.
        val s = Rules.initial(lagoon("2../.../...")).tap(8, 5, 5, 7, 7)
        assertEquals(Breach.WATER_CUT, s.violation?.breach)
    }

    @Test
    fun `une ile sans la place de sa taille fait perdre`() {
        val s = Rules.initial(lagoon("3../.../...")).tap(1, 3)
        assertEquals(Breach.ISLAND_TOO_SMALL, s.violation?.breach)
    }

    @Test
    fun `du sable enferme sans nombre fait perdre`() {
        val s = Rules.initial(lagoon("1.../..../...2")).tap(6, 6, 2, 5, 7, 10)
        assertEquals(Breach.NO_NUMBER, s.violation?.breach)
        assertEquals(setOf(6), s.violation?.cells)
    }

    @Test
    fun `le verificateur ne voit rien sur une grille saine et reconnait une lagune resolue`() {
        assertNull(Checker.violation(Grid.fresh(SMALL)))
        val solved = grid("1~1/~~~/~#2")
        assertTrue(Checker.solved(solved))
        assertFalse(Checker.solved(grid("1~1/~~~/~.2")))
        assertNotNull(Checker.violation(grid("1~1/~~~/~~2")))
    }

    @Test
    fun `une bouee mystere accepte toute taille`() {
        val g = grid("?#~/~~~/1~#")
        assertEquals(Breach.NO_NUMBER, Checker.violation(g)?.breach)
        assertTrue(Checker.solved(grid("?#~/~~~/1~?")))
    }

    @Test
    fun `un niveau mal forme est signale`() {
        assertNull(Rules.validate(SMALL))
        assertNotNull(Rules.validate(Level(1, 3, mapOf(0 to 1))))
        assertNotNull(Rules.validate(Level(3, 3, emptyMap())))
        assertNotNull(Rules.validate(Level(3, 3, mapOf(12 to 1))))
        assertNotNull(Rules.validate(Level(3, 3, mapOf(0 to 1), setOf(0))))
        assertNotNull(Rules.validate(Level(3, 3, mapOf(0 to 40))))
    }
}
