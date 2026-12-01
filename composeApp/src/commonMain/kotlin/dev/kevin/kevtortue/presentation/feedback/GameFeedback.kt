package dev.kevin.kevtortue.presentation.feedback

import dev.kevin.kevtortue.domain.model.GameSettings
import dev.kevin.kevtortue.game.BoardFeedback
import dev.kevin.kit.ui.Haptics
import dev.kevin.kit.ui.SoundPlayer

/** Noms des sons de la banque (synthétisés par `outils/sons.py`). */
object Sounds {
    /** Gouttes de plus en plus hautes : l'eau qui grandit d'un seul tenant chante plus aigu. */
    const val DROP_STEPS = 6
    const val MUSIC = "musique"
    const val SAND = "sable"
    const val CLEAR = "efface"
    const val FIXED = "fixe"
    const val UNDO = "annuler"
    const val HINT = "indice"
    const val UI = "interface"
    const val VICTORY = "victoire"
    const val DEFEAT = "echec"
    const val CHEST = "coffre"

    fun drop(step: Int) = "goutte_$step"

    fun star(i: Int) = "etoile_$i"

    val ALL: List<String> =
        (0 until DROP_STEPS).map(::drop) +
            listOf(MUSIC, SAND, CLEAR, FIXED, UNDO, HINT, UI, VICTORY, DEFEAT, CHEST) +
            (0..2).map(::star)
}

/** Sons et vibrations du jeu, selon les réglages du joueur. */
class GameFeedback(
    private val sounds: SoundPlayer,
    private val haptics: Haptics,
    private val settings: () -> GameSettings,
) : BoardFeedback {
    private val sfx: Float get() = settings().sfx.toFloat()
    private val hapticsOn: Boolean get() = settings().haptics

    /** Une goutte, plus haute quand l'eau peinte grandit. */
    override fun water(step: Int) {
        sounds.play(Sounds.drop(step.coerceIn(0, Sounds.DROP_STEPS - 1)), sfx)
        if (hapticsOn) haptics.tick()
    }

    override fun sand() {
        sounds.play(Sounds.SAND, sfx)
        if (hapticsOn) haptics.tick()
    }

    override fun clear() {
        sounds.play(Sounds.CLEAR, sfx)
        if (hapticsOn) haptics.tick()
    }

    /** Un nombre ou un récif ne bouge pas : un petit coup sourd le dit. */
    override fun fixed() {
        sounds.play(Sounds.FIXED, sfx)
        if (hapticsOn) haptics.thud(FIXED_THUD)
    }

    override fun undo() {
        sounds.play(Sounds.UNDO, sfx)
        if (hapticsOn) haptics.tick()
    }

    override fun hint() {
        sounds.play(Sounds.HINT, sfx)
        if (hapticsOn) haptics.tick()
    }

    override fun win() {
        sounds.play(Sounds.VICTORY, sfx)
        if (hapticsOn) haptics.success()
    }

    override fun lose() {
        sounds.play(Sounds.DEFEAT, sfx)
        if (hapticsOn) haptics.failure()
    }

    fun ui() {
        sounds.play(Sounds.UI, sfx)
        if (hapticsOn) haptics.tick()
    }

    fun star(i: Int) {
        sounds.play(Sounds.star(i.coerceIn(0, 2)), sfx)
        if (hapticsOn) haptics.click()
    }

    fun chest() {
        sounds.play(Sounds.CHEST, sfx)
        if (hapticsOn) haptics.success()
    }

    /** Musique d'ambiance (coupée si le volume est nul). */
    fun music() {
        val v = settings().music.toFloat()
        if (v <= 0f) sounds.stopLoop() else sounds.loop(Sounds.MUSIC, v)
    }

    fun suspend(background: Boolean) = sounds.suspendAll(background)

    private companion object {
        const val FIXED_THUD = 0.4f
    }
}
