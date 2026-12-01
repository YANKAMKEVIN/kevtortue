package dev.kevin.kevtortue.game

import dev.kevin.kevtortue.domain.campaign.Campaign
import dev.kevin.kevtortue.domain.campaign.Daily
import dev.kevin.kevtortue.domain.campaign.Feature
import dev.kevin.kevtortue.domain.campaign.Lesson
import dev.kevin.kevtortue.domain.model.Breach
import dev.kevin.kevtortue.domain.model.Level
import dev.kevin.kevtortue.domain.model.MoveResult
import dev.kevin.kevtortue.domain.model.Status
import dev.kevin.kevtortue.domain.session.GameSession
import dev.kevin.kevtortue.domain.session.Hints
import dev.kevin.kevtortue.domain.session.SavedRun
import dev.kevin.kevtortue.domain.usecase.ObserveProgressUseCase
import dev.kevin.kevtortue.domain.usecase.RecordDailyWinUseCase
import dev.kevin.kevtortue.domain.usecase.RecordWinUseCase
import dev.kevin.kevtortue.domain.usecase.SaveDailyRunUseCase
import dev.kevin.kevtortue.domain.usecase.SaveRunUseCase
import dev.kevin.kevtortue.scene.BoardScene
import dev.kevin.kevtortue.scene.Cue
import dev.kevin.kevtortue.scene.CueKind
import dev.kevin.kevtortue.scene.Timing
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Ce dont une partie a besoin, fourni par l'appli. */
class GameDeps(
    val observeProgress: ObserveProgressUseCase,
    val saveRun: SaveRunUseCase,
    val saveDailyRun: SaveDailyRunUseCase,
    val recordWin: RecordWinUseCase,
    val recordDailyWin: RecordDailyWinUseCase,
    val feedback: BoardFeedback,
    val timing: Timing,
    /** Horloge monotone en millisecondes, partagée avec l'écran qui dessine la scène. */
    val clock: () -> Long,
    /** Fil de calcul des déductions (indices, main du tutoriel). */
    val solver: CoroutineDispatcher,
)

/**
 * Le déroulé d'une partie, en Kotlin pur : il applique les touchers aux règles, programme la scène
 * animée et les sons, sauvegarde à chaque coup, guide le tutoriel et présente victoire ou échec
 * une fois les animations finies.
 */
class GameController(
    val mode: GameMode,
    private val deps: GameDeps,
    private val scope: CoroutineScope,
) {
    val level: Level
    private val session: GameSession
    val scene: BoardScene
    private val mutable: MutableStateFlow<GameUiState>
    private var touchStamp = 0
    private var outcome: Job? = null
    private var analysis: Job? = null

    val state: StateFlow<GameUiState>

    init {
        val progress = deps.observeProgress().value
        val saved: SavedRun?
        when (mode) {
            is GameMode.Route -> {
                level = Campaign.level(mode.number)
                saved = progress.run.takeIf { mode.number == progress.level }
            }
            is GameMode.Daily -> {
                level = Daily.level(mode.day)
                saved = progress.daily.run.takeIf { progress.daily.runDay == mode.day }
            }
        }
        session = GameSession(level, saved ?: SavedRun())
        scene = BoardScene(level, deps.timing)
        mutable = MutableStateFlow(snapshot(GameUiState(mode, session.state)))
        state = mutable.asStateFlow()
        if (session.state.status == Status.LOST) mutable.update { it.copy(overlay = lostOverlay()) }
        analyse()
    }

    fun onEvent(event: GameEvent) {
        when (event) {
            is GameEvent.CellTapped -> tap(event.cell)
            GameEvent.UndoClicked -> undo()
            GameEvent.HintClicked -> hint()
            GameEvent.RestartClicked -> restart()
            GameEvent.PauseClicked -> if (state.value.overlay == Overlay.None) mutable.update { it.copy(overlay = Overlay.Pause) }
            GameEvent.ResumeClicked -> if (state.value.overlay == Overlay.Pause) mutable.update { it.copy(overlay = Overlay.None) }
            GameEvent.HintDismissed -> mutable.update { it.copy(hint = null) }
            GameEvent.NextClicked, GameEvent.HomeClicked -> Unit
        }
    }

    private fun tap(cell: Int) {
        if (state.value.overlay != Overlay.None) return
        when (val result = session.tap(cell)) {
            is MoveResult.Marked -> {
                play(scene.apply(result, deps.clock()))
                save()
                mutable.update { snapshot(it).copy(hint = null, touched = null) }
                when (result.state.status) {
                    Status.WON -> won()
                    Status.LOST -> lost()
                    Status.PLAYING -> analyse()
                }
            }
            is MoveResult.Fixed -> {
                scene.bump(cell, deps.clock())
                deps.feedback.fixed()
                mutable.update { it.copy(touched = FixedTap(cell, ++touchStamp)) }
            }
            MoveResult.Ignored -> Unit
        }
    }

    private fun undo() {
        if (!session.undo()) return
        outcome?.cancel()
        scene.reset()
        deps.feedback.undo()
        save()
        mutable.update { snapshot(it).copy(overlay = Overlay.None, hint = null, touched = null) }
        analyse()
    }

    private fun restart() {
        outcome?.cancel()
        session.restart()
        scene.reset()
        save()
        mutable.update { snapshot(it).copy(overlay = Overlay.None, hint = null, touched = null) }
        analyse()
    }

    private fun hint() {
        if (state.value.overlay != Overlay.None || session.state.status != Status.PLAYING) return
        deps.feedback.hint()
        session.useHint()
        save()
        val current = session.state
        scope.launch {
            val hint = withContext(deps.solver) { Hints.forState(current, session.solution) }
            if (session.state !== current) return@launch
            mutable.update { it.copy(hint = hint, touched = null) }
        }
    }

    /** Cherche en arrière-plan la case que montre la main du tutoriel, et si la lagune pleine cache une erreur. */
    private fun analyse() {
        analysis?.cancel()
        if (session.state.status != Status.PLAYING) return
        val current = session.state
        val lesson = lesson()
        analysis =
            scope.launch {
                val (point, dead) =
                    withContext(deps.solver) {
                        val solution = session.solution
                        val point = lesson?.let { Hints.pointer(current, solution, sand = it == Lesson.SAND) }
                        point to (current.empties == 0 && Hints.wrongCell(current, solution) != null)
                    }
                if (session.state !== current) return@launch
                mutable.update { it.copy(pointAt = point, deadEnd = dead) }
            }
    }

    private fun won() {
        val stars = session.stars()
        val water = session.state.water
        val overlay =
            when (mode) {
                is GameMode.Route -> {
                    deps.recordWin(mode.number, stars)
                    val onRoute = mode.number <= Campaign.LEVELS
                    Overlay.Won(
                        stars = stars,
                        title = (mode.number * TITLE_STEP + stars) % VICTORY_TITLES,
                        toChest = if (onRoute) Campaign.toNextChest(mode.number) % Campaign.STAGE else 0,
                        chest = if (onRoute && mode.number % Campaign.STAGE == 0) mode.number / Campaign.STAGE - 1 else -1,
                        unlocks = Campaign.unlockedAt(mode.number + 1),
                        streak = 0,
                        water = water,
                    )
                }
                is GameMode.Daily -> {
                    deps.recordDailyWin(mode.day)
                    val streak =
                        deps
                            .observeProgress()
                            .value.daily.streak
                    val title = ((mode.day % VICTORY_TITLES).toInt() + stars) % VICTORY_TITLES
                    Overlay.Won(stars, title, 0, -1, null, streak, water)
                }
            }
        conclude(overlay) { deps.feedback.win() }
    }

    private fun lost() = conclude(lostOverlay()) { deps.feedback.lose() }

    private fun lostOverlay(): Overlay = Overlay.Lost(session.state.violation?.breach ?: Breach.POOL)

    /** Présente l'issue une fois les animations du dernier coup terminées. */
    private fun conclude(
        overlay: Overlay,
        cue: () -> Unit,
    ) {
        outcome?.cancel()
        outcome =
            scope.launch {
                delay((scene.settleAt - deps.clock()).coerceAtLeast(0).coerceAtMost(MAX_DELAY))
                cue()
                mutable.update { it.copy(overlay = overlay) }
            }
    }

    private fun play(cue: Cue) {
        when (cue.kind) {
            CueKind.WATER -> deps.feedback.water(cue.step)
            CueKind.SAND -> deps.feedback.sand()
            CueKind.CLEAR -> deps.feedback.clear()
        }
    }

    private fun save() {
        val run = session.snapshot().takeIf { session.state.status != Status.WON }
        when (mode) {
            is GameMode.Route -> deps.saveRun(run)
            is GameMode.Daily -> deps.saveDailyRun(mode.day, run)
        }
    }

    private fun lesson(): Lesson? = (mode as? GameMode.Route)?.let { Campaign.lesson(it.number) }

    private fun upcoming(): Feature? {
        val number = (mode as? GameMode.Route)?.number ?: return null
        return Feature.entries.firstOrNull { it.level > number }
    }

    private fun snapshot(previous: GameUiState): GameUiState =
        previous.copy(
            game = session.state,
            canUndo = session.canUndo,
            lesson = lesson(),
            upcoming = upcoming(),
            pointAt = null,
            deadEnd = false,
        )

    companion object {
        /** Nombre de titres de victoire différents. */
        const val VICTORY_TITLES = 8
        private const val TITLE_STEP = 3
        private const val MAX_DELAY = 5_000L
    }
}
