package dev.kevin.kevtortue.scene

import kotlin.math.cbrt
import kotlin.math.pow
import kotlin.math.sqrt
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * La palette est vérifiée, pas supposée : contraste des textes (WCAG), et couleurs du plateau qui
 * restent distinctes pour les trois daltonismes (simulation de Machado, 2009).
 */
class PaletteTest {
    private fun channel(
        argb: Long,
        shift: Int,
    ): Double = ((argb shr shift) and BYTE).toDouble() / BYTE

    private fun linear(c: Double): Double = if (c <= 0.04045) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)

    private fun rgb(argb: Long) = doubleArrayOf(linear(channel(argb, 16)), linear(channel(argb, 8)), linear(channel(argb, 0)))

    private fun luminance(argb: Long): Double = rgb(argb).let { 0.2126 * it[0] + 0.7152 * it[1] + 0.0722 * it[2] }

    private fun contrast(
        a: Long,
        b: Long,
    ): Double {
        val (hi, lo) = listOf(luminance(a), luminance(b)).sortedDescending()
        return (hi + 0.05) / (lo + 0.05)
    }

    private fun simulate(
        argb: Long,
        m: Array<DoubleArray>,
    ): DoubleArray {
        val v = rgb(argb)
        return DoubleArray(3) { r -> (m[r][0] * v[0] + m[r][1] * v[1] + m[r][2] * v[2]).coerceIn(0.0, 1.0) }
    }

    private fun lab(v: DoubleArray): DoubleArray {
        fun f(t: Double) = if (t > 0.008856) cbrt(t) else 7.787 * t + 16.0 / 116
        val fx = f((0.4124 * v[0] + 0.3576 * v[1] + 0.1805 * v[2]) / 0.95047)
        val fy = f(0.2126 * v[0] + 0.7152 * v[1] + 0.0722 * v[2])
        val fz = f((0.0193 * v[0] + 0.1192 * v[1] + 0.9505 * v[2]) / 1.08883)
        return doubleArrayOf(116 * fy - 16, 500 * (fx - fy), 200 * (fy - fz))
    }

    private fun distance(
        a: DoubleArray,
        b: DoubleArray,
    ): Double = sqrt((0..2).sumOf { (a[it] - b[it]).pow(2) })

    @Test
    fun `les textes ont un contraste d'au moins 4 -5 sur leurs fonds`() {
        val pairs =
            mapOf(
                "encre sur papier" to (Palette.INK to Palette.PAPER),
                "encre sur crème" to (Palette.INK to Palette.CREAM),
                "encre sur crème foncée" to (Palette.INK to Palette.CREAM_DEEP),
                "encre sur jaune" to (Palette.INK to Palette.SUN),
                "encre douce sur papier" to (Palette.INK_SOFT to Palette.PAPER),
                "encre douce sur crème" to (Palette.INK_SOFT to Palette.CREAM),
                "encre douce sur crème foncée" to (Palette.INK_SOFT to Palette.CREAM_DEEP),
                "blanc sur le contour du bouton" to (Palette.WHITE to Palette.ACTION_DEEP),
                "blanc sur le voile" to (Palette.WHITE to Palette.SCRIM_OPAQUE),
                "nombre sur île" to (Palette.INK to Palette.ISLAND),
            )
        pairs.forEach { (name, colors) ->
            val ratio = contrast(colors.first, colors.second)
            assertTrue(ratio >= TEXT_CONTRAST, "$name : $ratio")
        }
    }

    @Test
    fun `les cases du plateau restent distinctes pour les trois daltonismes`() {
        val views = mapOf("vision courante" to NORMAL, "protanopie" to PROTAN, "deutéranopie" to DEUTAN, "tritanopie" to TRITAN)
        views.forEach { (view, matrix) ->
            val seen = Palette.RULE_COLORS.mapValues { lab(simulate(it.value, matrix)) }
            val names = seen.keys.toList()
            for (i in names.indices) {
                for (j in i + 1 until names.size) {
                    val d = distance(seen.getValue(names[i]), seen.getValue(names[j]))
                    assertTrue(d >= MIN_DISTANCE, "$view : ${names[i]} et ${names[j]} trop proches ($d)")
                }
            }
        }
    }

    @Test
    fun `rien sur le plateau ne ressemble a la couleur d'action`() {
        Palette.RULE_COLORS.forEach { (name, c) ->
            val d = distance(lab(rgb(c)), lab(rgb(Palette.ACTION)))
            assertTrue(d >= MIN_DISTANCE, "$name trop proche du corail ($d)")
        }
    }

    @Test
    fun `les reperes du plateau se detachent de leur case`() {
        assertTrue(contrast(Palette.SAND_DOT, Palette.SAND) >= MARK_CONTRAST, "points du sable")
        assertTrue(contrast(Palette.WATER_FOAM, Palette.WATER) >= MARK_CONTRAST, "vagues de l'eau")
        assertTrue(contrast(Palette.DANGER, Palette.CELL_EMPTY) >= MARK_CONTRAST, "faute sur case vide")
    }

    private companion object {
        const val BYTE = 0xFFL
        const val TEXT_CONTRAST = 4.5
        const val MARK_CONTRAST = 2.0

        /** Écart de couleur (ΔE 1976) en dessous duquel deux teintes se confondent d'un coup d'œil. */
        const val MIN_DISTANCE = 10.0
        val NORMAL = arrayOf(doubleArrayOf(1.0, 0.0, 0.0), doubleArrayOf(0.0, 1.0, 0.0), doubleArrayOf(0.0, 0.0, 1.0))
        val PROTAN =
            arrayOf(
                doubleArrayOf(0.152286, 1.052583, -0.204868),
                doubleArrayOf(0.114503, 0.786281, 0.099216),
                doubleArrayOf(-0.003882, -0.048116, 1.051998),
            )
        val DEUTAN =
            arrayOf(
                doubleArrayOf(0.367322, 0.860646, -0.227968),
                doubleArrayOf(0.280085, 0.672501, 0.047413),
                doubleArrayOf(-0.011820, 0.042940, 0.968881),
            )
        val TRITAN =
            arrayOf(
                doubleArrayOf(1.255528, -0.076749, -0.178779),
                doubleArrayOf(-0.078411, 0.930809, 0.147602),
                doubleArrayOf(0.004733, 0.691367, 0.303900),
            )
    }
}
