package dev.kevin.kevtortue.game

import dev.kevin.kevtortue.domain.campaign.Feature
import dev.kevin.kevtortue.domain.campaign.Lesson
import dev.kevin.kevtortue.domain.model.Breach
import dev.kevin.kevtortue.domain.model.GameState
import dev.kevin.kevtortue.domain.session.Hint

/** Ce qu'on joue : un niveau de la route, ou la marée du jour. */
sealed interface GameMode {
    data class Route(
        val number: Int,
    ) : GameMode

    data class Daily(
        val day: Long,
    ) : GameMode
}

/** Fenêtre affichée par-dessus le plateau (le plateau ne bouge jamais). */
sealed interface Overlay {
    data object None : Overlay

    data object Pause : Overlay

    data class Won(
        val stars: Int,
        /** Numéro du titre de victoire (ils changent à chaque fois). */
        val title: Int,
        /** Niveaux restants avant le prochain nid (route seulement). */
        val toChest: Int,
        /** Étape dont le nid vient d'éclore, ou -1. */
        val chest: Int,
        /** Nouveauté qui arrive au niveau suivant. */
        val unlocks: Feature?,
        /** Série de jours après cette marée du jour, ou 0 sur la route. */
        val streak: Int,
        /** Cases d'eau peintes : la phrase de victoire les nomme. */
        val water: Int = 0,
    ) : Overlay

    data class Lost(
        val breach: Breach,
    ) : Overlay
}

/** Une case fixe touchée (nombre ou récif) : l'écran explique ce qu'elle est. */
data class FixedTap(
    val cell: Int,
    /** Change à chaque toucher, pour rejouer l'effet. */
    val stamp: Int,
)

data class GameUiState(
    val mode: GameMode,
    val game: GameState,
    val canUndo: Boolean = false,
    /** La lagune est pleine mais une case est fausse : le bouton Annuler se signale. */
    val deadEnd: Boolean = false,
    val hint: Hint? = null,
    val touched: FixedTap? = null,
    val lesson: Lesson? = null,
    /** Case montrée par la main du tutoriel. */
    val pointAt: Int? = null,
    val overlay: Overlay = Overlay.None,
    /** Prochaine nouveauté de la route, annoncée sous le plateau. */
    val upcoming: Feature? = null,
)

sealed interface GameEvent {
    data class CellTapped(
        val cell: Int,
    ) : GameEvent

    data object UndoClicked : GameEvent

    data object HintClicked : GameEvent

    data object RestartClicked : GameEvent

    data object PauseClicked : GameEvent

    data object ResumeClicked : GameEvent

    data object HintDismissed : GameEvent

    /** Gérés par l'écran (navigation) : niveau suivant et retour à l'accueil. */
    data object NextClicked : GameEvent

    data object HomeClicked : GameEvent
}

/** Sons et vibrations du plateau (fournis par l'appli, muets en test). */
interface BoardFeedback {
    /** De l'eau est peinte ; [step] monte avec la taille de l'eau d'un seul tenant. */
    fun water(step: Int)

    fun sand()

    fun clear()

    /** Un nombre ou un récif a été touché : rien ne change. */
    fun fixed()

    fun undo()

    fun hint()

    fun win()

    fun lose()

    object Silent : BoardFeedback {
        override fun water(step: Int) = Unit

        override fun sand() = Unit

        override fun clear() = Unit

        override fun fixed() = Unit

        override fun undo() = Unit

        override fun hint() = Unit

        override fun win() = Unit

        override fun lose() = Unit
    }
}
