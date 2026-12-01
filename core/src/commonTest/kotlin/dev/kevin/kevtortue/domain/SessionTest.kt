package dev.kevin.kevtortue.domain

import dev.kevin.kevtortue.CROSS
import dev.kevin.kevtortue.SMALL
import dev.kevin.kevtortue.domain.campaign.Campaign
import dev.kevin.kevtortue.domain.model.Level
import dev.kevin.kevtortue.domain.model.Mark
import dev.kevin.kevtortue.domain.model.MoveResult
import dev.kevin.kevtortue.domain.model.Status
import dev.kevin.kevtortue.domain.rules.Rules
import dev.kevin.kevtortue.domain.session.GameSession
import dev.kevin.kevtortue.domain.session.Hint
import dev.kevin.kevtortue.domain.session.Hints
import dev.kevin.kevtortue.domain.session.SavedRun
import dev.kevin.kevtortue.domain.solver.Technique
import dev.kevin.kevtortue.lagoon
import dev.kevin.kevtortue.tap
import dev.kevin.kevtortue.waterCells
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SessionTest {
    @Test
    fun `annuler revient au coup precedent et se compte`() {
        val s = GameSession(SMALL)
        assertFalse(s.canUndo)
        assertFalse(s.undo())
        assertIs<MoveResult.Marked>(s.tap(1))
        assertEquals(listOf(1), s.moves)
        assertTrue(s.undo())
        assertEquals(emptyList(), s.moves)
        assertEquals(Mark.EMPTY, s.state.mark(1))
        assertEquals(1, s.undos)
    }

    @Test
    fun `toucher un nombre ne change rien`() {
        val s = GameSession(SMALL)
        assertEquals(MoveResult.Fixed(0), s.tap(0))
        assertEquals(emptyList(), s.moves)
        assertFalse(s.canUndo)
    }

    @Test
    fun `on peut annuler apres un echec mais pas apres une victoire`() {
        val lost = GameSession(SMALL).apply { repeat(2) { tap(1) } }
        assertEquals(Status.LOST, lost.state.status)
        assertTrue(lost.undo())
        assertEquals(Status.PLAYING, lost.state.status)
        val won = GameSession(CROSS).apply { tap(4) }
        assertEquals(Status.WON, won.state.status)
        assertFalse(won.canUndo)
        assertFalse(won.undo())
    }

    @Test
    fun `une partie gardee reprend coup par coup et une sauvegarde abimee s'arrete au premier coup impossible`() {
        val s = GameSession(SMALL, SavedRun(listOf(1, 3, 0, 4), undos = 2, hints = 1))
        assertEquals(listOf(1, 3), s.moves)
        assertEquals(SavedRun(listOf(1, 3), 2, 1), s.snapshot())
        s.restart()
        assertEquals(SavedRun(), s.snapshot())
        assertEquals(Rules.initial(SMALL), s.state)
    }

    @Test
    fun `les etoiles comptent l'aide utilisee`() {
        val clean = GameSession(CROSS).apply { tap(4) }
        assertEquals(3, clean.stars())
        val retried =
            GameSession(SMALL).apply {
                tap(1)
                undo()
            }
        assertEquals(2, retried.stars())
        val helped = GameSession(SMALL).apply { hint() }
        assertEquals(1, helped.hints)
        assertEquals(1, helped.stars())
    }

    @Test
    fun `l'indice explique la prochaine case sans la jouer`() {
        val s = GameSession(SMALL)
        val hint = assertIs<Hint.Step>(s.hint())
        assertEquals(1, hint.cell)
        assertTrue(hint.water)
        assertEquals(Technique.ISLAND_FULL, hint.deduction.technique)
        assertEquals(Mark.EMPTY, s.state.mark(1))
    }

    @Test
    fun `l'indice montre une case fausse avant tout`() {
        val s = GameSession(SMALL)
        s.tap(7)
        assertEquals(Hint.Wrong(7), s.hint())
        s.undo()
        s.tap(4)
        s.tap(4)
        assertEquals(Hint.Wrong(4), s.hint())
        assertEquals(4, Hints.wrongCell(s.state, s.solution))
    }

    @Test
    fun `pas d'indice sur une partie finie`() {
        val s = GameSession(CROSS).apply { tap(4) }
        assertEquals(Hint.None, s.hint())
        assertEquals(0, s.hints)
        assertEquals(Hint.None, Hints.forState(Rules.initial(SMALL).tap(1, 3, 4, 5, 6), BooleanArray(9)))
    }

    @Test
    fun `la solution est celle des deductions et la main du tutoriel suit l'ordre des deductions`() {
        val s = GameSession(SMALL)
        assertEquals(listOf(1, 3, 4, 5, 6), s.solution.waterCells())
        assertEquals(1, Hints.pointer(s.state, s.solution))
        assertEquals(3, Hints.pointer(s.state.tap(1), s.solution))
        assertNull(Hints.pointer(s.state.tap(7), s.solution))
        assertEquals(6, Hints.pointer(s.state.tap(1, 3, 4, 5), s.solution))
        val beforeSand = s.state.tap(1, 3, 4, 6)
        assertEquals(5, Hints.pointer(beforeSand, s.solution, sand = true))
        assertEquals(5, Hints.pointer(beforeSand, s.solution))
    }

    @Test
    fun `sans deduction possible la solution vient du solveur exhaustif`() {
        val level = Campaign.level(1)
        assertContentEquals(GameSession(level).solution, Hints.solve(level))
        val ambiguous = Level(2, 2, mapOf(0 to 1, 3 to 1))
        assertTrue(Hints.solve(ambiguous).none { it })
        assertEquals(Hint.None, Hints.forState(Rules.initial(lagoon("?../.../...")), BooleanArray(9)))
    }
}
