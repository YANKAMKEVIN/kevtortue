package dev.kevin.kevtortue.domain.model

enum class Status { PLAYING, WON, LOST }

/** Les règles de la lagune, telles qu'on peut les enfreindre. */
enum class Breach {
    /** Quatre cases d'eau en carré. */
    POOL,

    /** L'eau n'est plus d'un seul tenant. */
    WATER_CUT,

    /** Une île dépasse son nombre. */
    ISLAND_TOO_BIG,

    /** Une île n'a plus la place d'atteindre son nombre. */
    ISLAND_TOO_SMALL,

    /** Deux nombres dans la même île. */
    TWO_NUMBERS,

    /** Du sable qui ne peut rejoindre aucun nombre. */
    NO_NUMBER,
}

/** Une règle enfreinte et les cases en faute (montrées au joueur). */
data class Violation(
    val breach: Breach,
    val cells: Set<Int>,
)

/**
 * État d'une partie : ce qui est peint sur chaque case ([marks], `EMPTY` sous les nombres, `WATER` sur
 * les récifs). Perdue quand une règle est enfreinte ([violation]), gagnée quand l'eau dessine la solution.
 */
data class GameState(
    val level: Level,
    val marks: List<Mark>,
    val status: Status,
    val violation: Violation? = null,
) {
    fun mark(i: Int): Mark = marks[i]

    /** Cases encore vides (hors nombres). */
    val empties: Int get() = marks.indices.count { marks[it] == Mark.EMPTY && !level.isClue(it) }

    /** Cases d'eau peintes (récifs compris). */
    val water: Int get() = marks.count { it == Mark.WATER }
}

/** Résultat d'un toucher sur une case. */
sealed interface MoveResult {
    /** La case a changé : nouvel état, et la peinture d'avant. */
    data class Marked(
        val state: GameState,
        val cell: Int,
        val from: Mark,
    ) : MoveResult

    /** Case fixe (un nombre ou un récif) : rien ne change, l'écran explique. */
    data class Fixed(
        val cell: Int,
    ) : MoveResult

    /** Toucher sans objet (partie finie, hors du plateau). */
    data object Ignored : MoveResult
}
