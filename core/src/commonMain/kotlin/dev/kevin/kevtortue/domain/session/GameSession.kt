package dev.kevin.kevtortue.domain.session

import dev.kevin.kevtortue.domain.model.GameState
import dev.kevin.kevtortue.domain.model.Level
import dev.kevin.kevtortue.domain.model.MoveResult
import dev.kevin.kevtortue.domain.model.Status
import dev.kevin.kevtortue.domain.rules.Rules

/** Partie en cours, telle qu'on la sauvegarde : les cases touchées dans l'ordre et l'aide utilisée. */
data class SavedRun(
    val moves: List<Int> = emptyList(),
    val undos: Int = 0,
    val hints: Int = 0,
)

/**
 * Une partie sur une lagune : état courant, historique pour annuler (gratuit et illimité, même après
 * un échec), et décompte de l'aide utilisée pour les étoiles. Les indices sont calculés par [Hints].
 */
class GameSession(
    val level: Level,
    saved: SavedRun = SavedRun(),
) {
    private val history = ArrayList<GameState>()
    private val played = ArrayList<Int>()

    var state: GameState = Rules.initial(level)
        private set

    var undos: Int = saved.undos
        private set

    var hints: Int = saved.hints
        private set

    val moves: List<Int> get() = played.toList()

    val canUndo: Boolean get() = history.isNotEmpty() && state.status != Status.WON

    /** La solution (eau = `true`), calculée une fois. */
    val solution: BooleanArray by lazy { Hints.solve(level) }

    init {
        // Une sauvegarde abîmée s'arrête au premier toucher impossible : la partie reste jouable.
        for (cell in saved.moves) {
            if (tap(cell) !is MoveResult.Marked) break
        }
    }

    fun tap(cell: Int): MoveResult {
        val result = Rules.tap(state, cell)
        if (result is MoveResult.Marked) {
            history += state
            played += cell
            state = result.state
        }
        return result
    }

    fun undo(): Boolean {
        if (!canUndo) return false
        state = history.removeAt(history.lastIndex)
        played.removeAt(played.lastIndex)
        undos++
        return true
    }

    fun restart() {
        history.clear()
        played.clear()
        state = Rules.initial(level)
        undos = 0
        hints = 0
    }

    fun snapshot(): SavedRun = SavedRun(moves, undos, hints)

    /** Compte un indice demandé (il coûte une étoile). */
    fun useHint() {
        hints++
    }

    /** Demande un indice sur la position actuelle. */
    fun hint(): Hint {
        if (state.status != Status.PLAYING) return Hint.None
        useHint()
        return Hints.forState(state, solution)
    }

    /** Étoiles d'une victoire : 3 sans aucune aide, 2 sans indice, 1 sinon. */
    fun stars(): Int =
        when {
            hints == 0 && undos == 0 -> 3
            hints == 0 -> 2
            else -> 1
        }
}
