package dev.kevin.kevtortue

import dev.kevin.kevtortue.domain.model.GameState
import dev.kevin.kevtortue.domain.model.Level
import dev.kevin.kevtortue.domain.model.Mark
import dev.kevin.kevtortue.domain.model.MoveResult
import dev.kevin.kevtortue.domain.model.Progress
import dev.kevin.kevtortue.domain.repository.ProgressRepository
import dev.kevin.kevtortue.domain.rules.Grid
import dev.kevin.kevtortue.domain.rules.Rules
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Progression en mémoire pour les tests ; [fail] simule un stockage plein. */
class FakeProgressRepository(
    start: Progress = Progress(),
    var fail: Boolean = false,
) : ProgressRepository {
    private val state = MutableStateFlow(start)
    override val progress: StateFlow<Progress> = state

    override fun update(transform: (Progress) -> Progress): Boolean {
        state.value = transform(state.value).let { it.copy(writes = it.writes + 1) }
        return !fail
    }

    override fun reset() {
        state.value = Progress()
    }
}

/** Lagune écrite en lignes (`/` entre les rangées). */
fun lagoon(rows: String): Level = Level.parse(rows.split('/'))

/**
 * Grille logique écrite en lignes : `~` eau, `#` terre, `.` inconnu, chiffre = nombre (terre).
 * Le niveau sous-jacent garde les nombres.
 */
fun grid(rows: String): Grid {
    val lines = rows.split('/')
    val level = Level.parse(lines.map { line -> line.map { if (it == '#' || it == '~') '.' else it }.joinToString("") })
    val g = Grid.fresh(level)
    lines.forEachIndexed { y, line ->
        line.forEachIndexed { x, c ->
            val i = level.index(x, y)
            when (c) {
                '~' -> g[i] = Grid.WATER
                '#' -> g[i] = Grid.LAND
            }
        }
    }
    return g
}

/** Touche les cases données, dans l'ordre (chaque toucher doit peindre). */
fun GameState.tap(vararg cells: Int): GameState = cells.fold(this) { s, c -> (Rules.tap(s, c) as MoveResult.Marked).state }

/** Peint de l'eau sur toutes les cases de [water] (eau = `true`). */
fun GameState.paintWater(water: BooleanArray): GameState =
    water.indices.fold(this) { s, i ->
        if (water[i] && s.marks[i] != Mark.WATER && !s.level.isFixed(i)) (Rules.paint(s, i, Mark.WATER) as MoveResult.Marked).state else s
    }

/** Les cases d'eau de la solution, dans l'ordre. */
fun BooleanArray.waterCells(): List<Int> = indices.filter { this[it] }

/** « 1~1/~.~/1~1 » : le niveau 1, gagné en peignant la case du milieu. */
val CROSS = lagoon("1~1/~.~/1~1")

/** Lagune 3 x 3 : deux îles de 1 en haut, une île de 2 en bas à droite. */
val SMALL = lagoon("1.1/.../..2")
