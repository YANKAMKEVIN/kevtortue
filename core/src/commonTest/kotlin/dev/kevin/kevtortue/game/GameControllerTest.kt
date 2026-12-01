package dev.kevin.kevtortue.game

import dev.kevin.kevtortue.FakeProgressRepository
import dev.kevin.kevtortue.domain.campaign.Campaign
import dev.kevin.kevtortue.domain.campaign.Daily
import dev.kevin.kevtortue.domain.campaign.Feature
import dev.kevin.kevtortue.domain.campaign.Lesson
import dev.kevin.kevtortue.domain.model.Breach
import dev.kevin.kevtortue.domain.model.DailyProgress
import dev.kevin.kevtortue.domain.model.Mark
import dev.kevin.kevtortue.domain.model.Progress
import dev.kevin.kevtortue.domain.model.Status
import dev.kevin.kevtortue.domain.session.Hint
import dev.kevin.kevtortue.domain.session.SavedRun
import dev.kevin.kevtortue.domain.solver.Solver
import dev.kevin.kevtortue.domain.usecase.ObserveProgressUseCase
import dev.kevin.kevtortue.domain.usecase.RecordDailyWinUseCase
import dev.kevin.kevtortue.domain.usecase.RecordWinUseCase
import dev.kevin.kevtortue.domain.usecase.SaveDailyRunUseCase
import dev.kevin.kevtortue.domain.usecase.SaveRunUseCase
import dev.kevin.kevtortue.scene.Timing
import dev.kevin.kevtortue.waterCells
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Enregistre les sons demandés, dans l'ordre. */
private class RecordingFeedback : BoardFeedback {
    val log = ArrayList<String>()

    override fun water(step: Int) = log.add("water$step").let { }

    override fun sand() = log.add("sand").let { }

    override fun clear() = log.add("clear").let { }

    override fun fixed() = log.add("fixed").let { }

    override fun undo() = log.add("undo").let { }

    override fun hint() = log.add("hint").let { }

    override fun win() = log.add("win").let { }

    override fun lose() = log.add("lose").let { }
}

@OptIn(ExperimentalCoroutinesApi::class)
class GameControllerTest {
    private val feedback = RecordingFeedback()

    private fun TestScope.controller(
        mode: GameMode,
        repo: FakeProgressRepository = FakeProgressRepository(),
        timing: Timing = Timing.INSTANT,
    ): GameController {
        val deps =
            GameDeps(
                ObserveProgressUseCase(repo),
                SaveRunUseCase(repo),
                SaveDailyRunUseCase(repo),
                RecordWinUseCase(repo),
                RecordDailyWinUseCase(repo),
                feedback,
                timing,
                clock = { currentTime },
                solver = StandardTestDispatcher(testScheduler),
            )
        return GameController(mode, deps, backgroundScope).also { settle() }
    }

    /** Laisse passer assez de temps pour toutes les animations et recherches (y compris en tâche de fond). */
    private fun TestScope.settle() {
        advanceTimeBy(60_000)
        runCurrent()
    }

    private fun TestScope.tap(
        c: GameController,
        vararg cells: Int,
    ) {
        cells.forEach { c.onEvent(GameEvent.CellTapped(it)) }
        settle()
    }

    @Test
    fun `le premier niveau montre la case a toucher et se gagne en un geste`() =
        runTest {
            val repo = FakeProgressRepository()
            val c = controller(GameMode.Route(1), repo)
            assertEquals(Lesson.WATER, c.state.value.lesson)
            assertEquals(4, c.state.value.pointAt)
            assertEquals(Feature.BIG_ISLANDS, c.state.value.upcoming)
            tap(c, 4)
            val won = assertIs<Overlay.Won>(c.state.value.overlay)
            assertEquals(3, won.stars)
            assertEquals(9, won.toChest)
            assertEquals(-1, won.chest)
            assertEquals(5, won.water)
            assertEquals(2, repo.progress.value.level)
            assertNull(repo.progress.value.run)
            assertEquals(listOf("water1", "win"), feedback.log)
        }

    @Test
    fun `toucher un nombre l'explique et rien ne change`() =
        runTest {
            val c = controller(GameMode.Route(2))
            tap(c, 0)
            assertEquals(FixedTap(0, 1), c.state.value.touched)
            assertEquals(listOf("fixed"), feedback.log)
            assertFalse(c.state.value.canUndo)
            tap(c, 0)
            assertEquals(
                2,
                c.state.value.touched
                    ?.stamp,
            )
        }

    @Test
    fun `une regle enfreinte fait perdre - un toucher annule et rien n'est perdu`() =
        runTest {
            val repo = FakeProgressRepository(Progress(level = 2, stars = listOf(3)))
            val c = controller(GameMode.Route(2), repo)
            tap(c, 1, 1)
            assertEquals(Overlay.Lost(Breach.TWO_NUMBERS), c.state.value.overlay)
            assertEquals(Status.LOST, c.state.value.game.status)
            assertEquals(listOf("water0", "sand", "lose"), feedback.log)
            c.onEvent(GameEvent.UndoClicked)
            settle()
            assertEquals(Overlay.None, c.state.value.overlay)
            assertEquals(
                Mark.WATER,
                c.state.value.game
                    .mark(1),
            )
            assertEquals(SavedRun(listOf(1), undos = 1), repo.progress.value.run)
            assertEquals("undo", feedback.log.last())
        }

    @Test
    fun `l'indice s'explique - coute une etoile et s'efface au coup suivant`() =
        runTest {
            val repo = FakeProgressRepository(Progress(level = 2, stars = listOf(3)))
            val c = controller(GameMode.Route(2), repo)
            c.onEvent(GameEvent.HintClicked)
            settle()
            val hint = assertIs<Hint.Step>(c.state.value.hint)
            assertEquals(1, hint.cell)
            c.onEvent(GameEvent.HintDismissed)
            assertNull(c.state.value.hint)
            tap(c, 4, 4)
            c.onEvent(GameEvent.HintClicked)
            settle()
            assertEquals(Hint.Wrong(4), c.state.value.hint)
            assertEquals(
                2,
                repo.progress.value.run
                    ?.hints,
            )
            tap(c, 4)
            assertNull(c.state.value.hint)
            tap(c, 1, 3, 4, 5, 6)
            assertEquals(1, assertIs<Overlay.Won>(c.state.value.overlay).stars)
        }

    @Test
    fun `pause - reprise - recommencer`() =
        runTest {
            val repo = FakeProgressRepository(Progress(level = 2, stars = listOf(3)))
            val c = controller(GameMode.Route(2), repo)
            tap(c, 1)
            c.onEvent(GameEvent.PauseClicked)
            assertEquals(Overlay.Pause, c.state.value.overlay)
            tap(c, 3)
            assertEquals(
                Mark.EMPTY,
                c.state.value.game
                    .mark(3),
            )
            c.onEvent(GameEvent.HintClicked)
            assertEquals(Overlay.Pause, c.state.value.overlay)
            c.onEvent(GameEvent.ResumeClicked)
            assertEquals(Overlay.None, c.state.value.overlay)
            c.onEvent(GameEvent.ResumeClicked)
            c.onEvent(GameEvent.NextClicked)
            c.onEvent(GameEvent.HomeClicked)
            c.onEvent(GameEvent.RestartClicked)
            settle()
            assertEquals(
                Mark.EMPTY,
                c.state.value.game
                    .mark(1),
            )
            assertFalse(c.state.value.canUndo)
            assertNull(repo.progress.value.run)
        }

    @Test
    fun `une partie gardee reprend la ou elle en etait - meme perdue`() =
        runTest {
            val going = controller(GameMode.Route(2), FakeProgressRepository(Progress(level = 2, run = SavedRun(listOf(1)))))
            assertEquals(
                Mark.WATER,
                going.state.value.game
                    .mark(1),
            )
            assertTrue(going.state.value.canUndo)
            val lost = controller(GameMode.Route(2), FakeProgressRepository(Progress(level = 2, run = SavedRun(listOf(1, 1)))))
            assertIs<Overlay.Lost>(lost.state.value.overlay)
            val other = controller(GameMode.Route(3), FakeProgressRepository(Progress(level = 2, run = SavedRun(listOf(1)))))
            assertFalse(other.state.value.canUndo)
        }

    @Test
    fun `la victoire attend la fin de la vague sans bloquer`() =
        runTest {
            val c = controller(GameMode.Route(1), timing = Timing())
            c.onEvent(GameEvent.CellTapped(4))
            runCurrent()
            assertEquals(Overlay.None, c.state.value.overlay)
            assertTrue(c.scene.animating(currentTime))
            settle()
            assertIs<Overlay.Won>(c.state.value.overlay)
            assertEquals(c.level, Campaign.level(1))
        }

    @Test
    fun `le dixieme niveau fait eclore le nid et annonce la suite`() =
        runTest {
            val repo = FakeProgressRepository(Progress(level = 10, stars = List(9) { 3 }))
            val c = controller(GameMode.Route(10), repo)
            assertNull(c.state.value.lesson)
            tap(
                c,
                *Solver
                    .solution(c.level)!!
                    .waterCells()
                    .filter { !c.level.isFixed(it) }
                    .toIntArray(),
            )
            val won = assertIs<Overlay.Won>(c.state.value.overlay)
            assertEquals(0, won.chest)
            assertEquals(0, won.toChest)
            assertEquals(Feature.BIG_ISLANDS, won.unlocks)
        }

    @Test
    fun `au-dela de la route ni nid ni nouveaute`() =
        runTest {
            val c = controller(GameMode.Route(Campaign.LEVELS + 1), FakeProgressRepository(Progress(level = Campaign.LEVELS + 1)))
            assertNull(c.state.value.upcoming)
            tap(
                c,
                *Solver
                    .solution(c.level)!!
                    .waterCells()
                    .filter { !c.level.isFixed(it) }
                    .toIntArray(),
            )
            val won = assertIs<Overlay.Won>(c.state.value.overlay)
            assertEquals(-1, won.chest)
            assertEquals(0, won.toChest)
        }

    @Test
    fun `la maree du jour fait grandir la serie et se garde a part`() =
        runTest {
            val day = 20_000L
            val repo = FakeProgressRepository(Progress(level = 9, daily = DailyProgress(lastWin = day - 1, streak = 2)))
            val c = controller(GameMode.Daily(day), repo)
            assertNull(c.state.value.upcoming)
            val water = assertNotNull(Solver.solution(Daily.level(day))).waterCells().filter { !c.level.isFixed(it) }
            tap(c, water.first())
            assertEquals(SavedRun(listOf(water.first())), repo.progress.value.daily.run)
            val again = controller(GameMode.Daily(day), repo)
            assertEquals(
                Mark.WATER,
                again.state.value.game
                    .mark(water.first()),
            )
            tap(again, *water.drop(1).toIntArray())
            val won = assertIs<Overlay.Won>(again.state.value.overlay)
            assertEquals(3, won.streak)
            assertEquals(day, repo.progress.value.daily.lastWin)
            assertNull(repo.progress.value.daily.run)
        }
}
