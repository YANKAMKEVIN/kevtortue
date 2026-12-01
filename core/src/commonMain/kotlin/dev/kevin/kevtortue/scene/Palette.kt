package dev.kevin.kevtortue.scene

/**
 * Palette du jeu en ARGB, partagée par l'écran et les tests (contrastes, daltonismes). Tout ce qui se
 * joue est saturé (le bleu de la lagune), tout le reste est pâle (crème, sable). Une seule couleur
 * d'action, le corail, que rien sur le plateau n'utilise.
 */
object Palette {
    const val CREAM = 0xFFFBF1DEL
    const val CREAM_DEEP = 0xFFF1E0C0L
    const val SAND_LINE = 0xFFD9BE8EL
    const val PAPER = 0xFFFFFBF3L
    const val INK = 0xFF4A2B1AL
    const val INK_SOFT = 0xFF6B4E3AL
    const val INK_FAINT = 0x666B4E3AL
    const val WHITE = 0xFFFFFFFFL

    /** La couleur d'action (boutons principaux), et ses nuances. */
    const val ACTION = 0xFFE8643AL
    const val ACTION_LIGHT = 0xFFF8935FL
    const val ACTION_DEEP = 0xFF9E3812L

    const val SUN = 0xFFFFC53DL
    const val SUN_DEEP = 0xFFD98A0BL
    const val DANGER = 0xFFC0263EL

    /** Plateau : case vide, eau, sable sûr, et leurs détails. */
    const val CELL_EMPTY = 0xFFFFF8EBL
    const val CELL_LINE = 0xFFE3CFA9L
    const val WATER = 0xFF2C86BEL
    const val WATER_DEEP = 0xFF1B5F8EL
    const val WATER_FOAM = 0xFF9ED7F0L
    const val SAND = 0xFFE2B871L
    const val SAND_DOT = 0xFFA87635L
    const val ISLAND = 0xFFF3D69BL
    const val LEAF = 0xFF2F8A4CL
    const val LEAF_DEEP = 0xFF1D6034L
    const val REEF = 0xFF174E75L
    const val CORAL = 0xFFF28B78L

    const val SHADOW = 0x33301808L
    const val SCRIM = 0xB82A1608L
    const val SCRIM_LIGHT = 0x702A1608L
    const val SCRIM_OPAQUE = 0xFF2A1608L

    /** Les couleurs qui portent une règle sur le plateau : elles doivent rester distinctes pour tous. */
    val RULE_COLORS: Map<String, Long> =
        mapOf("vide" to CELL_EMPTY, "eau" to WATER, "sable" to SAND, "récif" to REEF)
}
