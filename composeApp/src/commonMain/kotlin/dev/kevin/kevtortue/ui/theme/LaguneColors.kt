package dev.kevin.kevtortue.ui.theme

import androidx.compose.ui.graphics.Color
import dev.kevin.kevtortue.scene.Palette

/**
 * Palette de l'écran, tirée de [Palette] (vérifiée par les tests du moteur : contrastes et daltonismes).
 * Fond crème, texte brun, une seule couleur d'action (le corail) ; le bleu est réservé à l'eau.
 */
object LaguneColors {
    val Sand = Color(Palette.CREAM)
    val SandDeep = Color(Palette.CREAM_DEEP)
    val SandLine = Color(Palette.SAND_LINE)
    val Paper = Color(Palette.PAPER)
    val Ink = Color(Palette.INK)
    val InkSoft = Color(Palette.INK_SOFT)
    val InkFaint = Color(Palette.INK_FAINT)
    val Action = Color(Palette.ACTION)
    val ActionLight = Color(Palette.ACTION_LIGHT)
    val ActionDeep = Color(Palette.ACTION_DEEP)
    val Sun = Color(Palette.SUN)
    val SunDeep = Color(Palette.SUN_DEEP)
    val Danger = Color(Palette.DANGER)
    val White = Color(Palette.WHITE)
    val Shadow = Color(Palette.SHADOW)
    val Scrim = Color(Palette.SCRIM)

    /** Voile de l'échec, plus léger : les cases en faute restent bien visibles dessous. */
    val ScrimLight = Color(Palette.SCRIM_LIGHT)

    /** Plateau. */
    val CellEmpty = Color(Palette.CELL_EMPTY)
    val CellLine = Color(Palette.CELL_LINE)
    val Water = Color(Palette.WATER)
    val WaterDeep = Color(Palette.WATER_DEEP)
    val WaterFoam = Color(Palette.WATER_FOAM)
    val SandCell = Color(Palette.SAND)
    val SandDot = Color(Palette.SAND_DOT)
    val Island = Color(Palette.ISLAND)
    val Leaf = Color(Palette.LEAF)
    val LeafDeep = Color(Palette.LEAF_DEEP)
    val Reef = Color(Palette.REEF)
    val Coral = Color(Palette.CORAL)

    /** Couleurs de la fête (confettis) : celles du plateau et du soleil. */
    val Festive: List<Color> = listOf(Water, Action, Sun, Leaf, Coral, WaterFoam)
}
