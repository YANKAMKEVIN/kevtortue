package dev.kevin.kevtortue.scene

import dev.kevin.kevtortue.CROSS
import dev.kevin.kevtortue.SMALL
import dev.kevin.kevtortue.domain.model.Mark
import dev.kevin.kevtortue.domain.model.MoveResult
import dev.kevin.kevtortue.domain.rules.Rules
import dev.kevin.kevtortue.tap
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

class BoardSceneTest {
    private val timing = Timing()

    private fun marked(
        state: dev.kevin.kevtortue.domain.model.GameState,
        cell: Int,
    ) = assertIs<MoveResult.Marked>(Rules.tap(state, cell))

    @Test
    fun `au repos rien ne bouge`() {
        val scene = BoardScene(SMALL, timing)
        assertFalse(scene.animating(0))
        assertEquals(1f, scene.paint(1, 0))
        assertEquals(-1f, scene.bounce(0, 0))
        assertEquals(0f, scene.breach(0))
        assertEquals(0f, scene.wave(4, 0))
        assertFalse(scene.won(0))
    }

    @Test
    fun `une case peinte se pose en douceur et sonne`() {
        val scene = BoardScene(SMALL, timing)
        val cue = scene.apply(marked(Rules.initial(SMALL), 1), 1_000)
        assertEquals(Cue(1_000, CueKind.WATER, 0), cue)
        assertTrue(scene.animating(1_100))
        assertEquals(0.5f, scene.paint(1, 1_000 + timing.paintMs / 2), 0.01f)
        assertEquals(Mark.EMPTY, scene.previous(1))
        assertFalse(scene.animating(1_000 + timing.paintMs))
        val sand = scene.apply(marked(Rules.initial(SMALL).tap(4), 4), 2_000)
        assertEquals(CueKind.SAND, sand.kind)
        assertEquals(Mark.WATER, scene.previous(4))
        val clear = scene.apply(marked(Rules.initial(SMALL).tap(4, 4), 4), 3_000)
        assertEquals(CueKind.CLEAR, clear.kind)
    }

    @Test
    fun `le son de l'eau monte quand l'eau grandit`() {
        val scene = BoardScene(SMALL, timing)
        val grown = Rules.initial(SMALL).tap(1, 3, 4, 6)
        val cue = scene.apply(marked(grown, 5), 0)
        assertEquals(1, cue.step)
    }

    @Test
    fun `un nombre touche sursaute`() {
        val scene = BoardScene(SMALL, timing)
        scene.bump(0, 500)
        assertEquals(0f, scene.bounce(0, 500))
        assertTrue(scene.bounce(0, 600) in 0f..1f)
        assertEquals(-1f, scene.bounce(0, 500 + timing.bumpMs))
        assertTrue(scene.animating(600))
    }

    @Test
    fun `un echec fait clignoter les cases en faute apres la peinture`() {
        val scene = BoardScene(SMALL, timing)
        val lost = marked(Rules.initial(SMALL).tap(1), 1)
        assertEquals(dev.kevin.kevtortue.domain.model.Status.LOST, lost.state.status)
        scene.apply(lost, 0)
        assertEquals(0f, scene.breach(timing.paintMs - 1))
        assertEquals(1f, scene.breach(timing.paintMs + timing.breachMs))
        assertTrue(scene.animating(timing.paintMs + 1))
    }

    @Test
    fun `la victoire lance une vague en diagonale`() {
        val scene = BoardScene(CROSS, timing)
        scene.apply(marked(Rules.initial(CROSS), 4), 0)
        val start = timing.paintMs
        assertTrue(scene.won(start))
        assertEquals(0f, scene.wave(0, start - 1))
        assertEquals(1f, scene.wave(0, start + timing.waveMs / 2), 0.01f)
        assertTrue(scene.wave(8, start + timing.waveMs / 2) < scene.wave(0, start + timing.waveMs / 2))
        assertEquals(0f, scene.wave(0, start + timing.waveMs))
        assertTrue(scene.settleAt >= start + timing.waveMs)
        scene.reset()
        assertFalse(scene.won(start))
        assertFalse(scene.animating(0))
    }

    @Test
    fun `en mode rapide tout est instantane`() {
        val scene = BoardScene(CROSS, Timing.INSTANT)
        scene.apply(marked(Rules.initial(CROSS), 4), 0)
        assertEquals(1f, scene.paint(4, 0))
        assertEquals(0f, scene.wave(4, 0))
        assertFalse(scene.animating(0))
    }
}
