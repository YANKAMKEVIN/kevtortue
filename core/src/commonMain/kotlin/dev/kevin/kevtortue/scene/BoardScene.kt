package dev.kevin.kevtortue.scene

import dev.kevin.kevtortue.domain.model.GameState
import dev.kevin.kevtortue.domain.model.Level
import dev.kevin.kevtortue.domain.model.Mark
import dev.kevin.kevtortue.domain.model.MoveResult
import dev.kevin.kevtortue.domain.model.Status
import dev.kevin.kevtortue.domain.rules.Analysis
import dev.kevin.kevtortue.domain.rules.Grid

/** Durées des animations, en millisecondes. Tout à zéro en mode rapide (parcours automatisés). */
data class Timing(
    val paintMs: Long = 220,
    val bumpMs: Long = 320,
    val breachMs: Long = 360,
    val waveMs: Long = 520,
    val waveStepMs: Long = 45,
) {
    companion object {
        val INSTANT = Timing(0, 0, 0, 0, 0)
    }
}

enum class CueKind { WATER, SAND, CLEAR }

/** Un son à jouer à l'instant [at] ; [step] monte avec la taille de l'eau touchée. */
data class Cue(
    val at: Long,
    val kind: CueKind,
    val step: Int = 0,
)

/**
 * La scène animée du plateau, en Kotlin pur : elle note quand chaque case a changé, quand un nombre a
 * été touché, quand une règle a cassé et quand la lagune est gagnée ; l'écran la lit à chaque image et
 * ne redessine que tant que [animating] est vrai.
 */
class BoardScene(
    private val level: Level,
    private val timing: Timing = Timing(),
) {
    private val changedAt = LongArray(level.size) { PAST }
    private val previous = Array(level.size) { Mark.EMPTY }
    private val bumpAt = LongArray(level.size) { PAST }
    private var breachAt = PAST
    private var wonAt = NEVER

    /** Instant où toutes les animations lancées seront finies. */
    var settleAt: Long = PAST
        private set

    /** Remet la scène au repos (reprise, annulation, nouveau niveau). */
    fun reset() {
        changedAt.fill(PAST)
        previous.fill(Mark.EMPTY)
        bumpAt.fill(PAST)
        breachAt = PAST
        wonAt = NEVER
        settleAt = PAST
    }

    /** Programme l'animation d'un toucher joué à l'instant [now] ; renvoie le son à jouer. */
    fun apply(
        move: MoveResult.Marked,
        now: Long,
    ): Cue {
        val state = move.state
        changedAt[move.cell] = now
        previous[move.cell] = move.from
        settle(now + timing.paintMs)
        when (state.status) {
            Status.LOST -> {
                breachAt = now + timing.paintMs
                settle(breachAt + timing.breachMs)
            }
            Status.WON -> {
                wonAt = now + timing.paintMs
                settle(wonAt + waveSpan())
            }
            Status.PLAYING -> Unit
        }
        return when (state.marks[move.cell]) {
            Mark.WATER -> Cue(now, CueKind.WATER, waterStep(state, move.cell))
            Mark.SAND -> Cue(now, CueKind.SAND)
            Mark.EMPTY -> Cue(now, CueKind.CLEAR)
        }
    }

    /** Taille de l'eau d'un seul tenant autour de la case, ramenée à [STEPS] crans. */
    private fun waterStep(
        state: GameState,
        cell: Int,
    ): Int {
        val a = Analysis(Grid.of(state))
        val group = a.waterOf[cell]
        val size = if (group >= 0) a.water[group].size else 1
        return ((size - 1) / STEP_CELLS).coerceIn(0, STEPS - 1)
    }

    /** Le nombre ou le récif [cell] a été touché : il sursaute. */
    fun bump(
        cell: Int,
        now: Long,
    ) {
        bumpAt[cell] = now
        settle(now + timing.bumpMs)
    }

    private fun waveSpan(): Long = timing.waveMs + (level.width + level.height) * timing.waveStepMs

    private fun settle(at: Long) {
        if (at > settleAt) settleAt = at
    }

    fun animating(now: Long): Boolean = now < settleAt

    /** Avancement (0..1) du changement de la case [cell] ; 1 au repos. */
    fun paint(
        cell: Int,
        now: Long,
    ): Float = ratio(now, changedAt[cell], timing.paintMs)

    /** Peinture d'avant le dernier changement de la case (pour le fondu). */
    fun previous(cell: Int): Mark = previous[cell]

    /** Avancement du sursaut d'une case fixe (0..1), ou -1 au repos. */
    fun bounce(
        cell: Int,
        now: Long,
    ): Float = if (now < bumpAt[cell] + timing.bumpMs && now >= bumpAt[cell]) ratio(now, bumpAt[cell], timing.bumpMs) else -1f

    /** Éclat (0..1) des cases en faute juste après l'échec ; 1 ensuite tant que l'échec dure. */
    fun breach(now: Long): Float = if (breachAt == PAST || now < breachAt) 0f else ratio(now, breachAt, timing.breachMs)

    /** La vague de victoire passe sur la case [cell] : 0 avant, 1 au sommet, 0 après. */
    fun wave(
        cell: Int,
        now: Long,
    ): Float {
        if (wonAt == NEVER) return 0f
        val start = wonAt + (level.x(cell) + level.y(cell)) * timing.waveStepMs
        if (now < start || timing.waveMs <= 0) return 0f
        val t = (now - start).toFloat() / timing.waveMs
        return if (t >= 1f) 0f else 1f - kotlin.math.abs(2 * t - 1)
    }

    /** Vrai une fois la vague de victoire lancée. */
    fun won(now: Long): Boolean = wonAt != NEVER && now >= wonAt

    private fun ratio(
        now: Long,
        start: Long,
        duration: Long,
    ): Float = if (duration <= 0) 1f else ((now - start).toFloat() / duration).coerceIn(0f, 1f)

    companion object {
        /** Crans de hauteur du son de l'eau (autant que de notes dans la banque). */
        const val STEPS = 6
        private const val STEP_CELLS = 3
        private const val NEVER = Long.MAX_VALUE
        private const val PAST = Long.MIN_VALUE / 4
    }
}
