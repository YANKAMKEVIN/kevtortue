package dev.kevin.kevtortue.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.clearAndSetSemantics
import dev.kevin.kevtortue.ui.theme.LaguneColors

/** Humeurs de Kémi, la tortue marine mascotte. */
enum class Mood { HAPPY, CHEER, SAD }

/**
 * Kémi, la tortue marine, vue de face et un peu de dessus : carapace dorée à écailles, grosse tête ronde,
 * nageoires qui se lèvent quand elle fête une victoire et retombent quand ça rate. Dessinée en code,
 * elle reste nette à toutes les tailles.
 */
@Composable
fun Mascot(
    mood: Mood,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier.clearAndSetSemantics {}) { drawTurtle(mood) }
}

/** Repère de 100 x 100 unités centré dans la zone de dessin. */
private class Frame(
    val u: Float,
    val left: Float,
    val top: Float,
) {
    fun at(
        x: Float,
        y: Float,
    ) = Offset(left + x * u, top + y * u)

    fun size(
        w: Float,
        h: Float,
    ) = Size(w * u, h * u)
}

private fun DrawScope.drawTurtle(mood: Mood) {
    val u = size.minDimension / UNITS
    val f = Frame(u, (size.width - UNITS * u) / 2, (size.height - UNITS * u) / 2)
    drawOval(LaguneColors.Shadow, f.at(16f, 88f), f.size(68f, 8f))
    flippers(f, mood)
    shell(f)
    head(f, mood)
}

/** Nageoires : arrière posées, avant levées (fête), écartées (joie) ou tombantes (tristesse). */
private fun DrawScope.flippers(
    f: Frame,
    mood: Mood,
) {
    val (lift, angle) =
        when (mood) {
            Mood.CHEER -> -16f to -38f
            Mood.HAPPY -> 0f to -12f
            Mood.SAD -> 8f to 24f
        }
    for (side in listOf(-1f, 1f)) {
        val back = f.at(50f + side * 26f, 80f)
        rotate(side * 30f, back) { drawOval(MascotColors.SkinDark, back - Offset(10f * f.u, 6f * f.u), f.size(20f, 12f)) }
        val front = f.at(50f + side * 34f, 56f + lift)
        rotate(side * angle, front) {
            drawOval(MascotColors.SkinDark, front - Offset(15f * f.u, 7.5f * f.u), f.size(30f, 15f))
            drawOval(MascotColors.Skin, front - Offset(13f * f.u, 5.5f * f.u), f.size(26f, 11f))
        }
    }
}

/** Carapace bombée : bord sombre, écailles dorées, reflet. */
private fun DrawScope.shell(f: Frame) {
    drawOval(MascotColors.ShellDark, f.at(17f, 36f), f.size(66f, 52f))
    drawOval(MascotColors.Shell, f.at(20f, 38f), f.size(60f, 46f))
    val center = f.at(50f, 62f)
    val plate =
        Path().apply {
            moveTo(center.x, center.y - 11f * f.u)
            lineTo(center.x + 10f * f.u, center.y - 5f * f.u)
            lineTo(center.x + 10f * f.u, center.y + 6f * f.u)
            lineTo(center.x, center.y + 12f * f.u)
            lineTo(center.x - 10f * f.u, center.y + 6f * f.u)
            lineTo(center.x - 10f * f.u, center.y - 5f * f.u)
            close()
        }
    drawPath(plate, MascotColors.Plate)
    drawPath(plate, MascotColors.ShellDark, style = Stroke(1.6f * f.u))
    for ((x, y) in listOf(31f to 54f, 69f to 54f, 33f to 72f, 67f to 72f)) {
        drawCircle(MascotColors.Plate, 7.5f * f.u, f.at(x, y))
        drawCircle(MascotColors.ShellDark, 7.5f * f.u, f.at(x, y), style = Stroke(1.4f * f.u))
    }
    drawLine(LaguneColors.White.copy(alpha = 0.35f), f.at(30f, 44f), f.at(42f, 40.5f), 3f * f.u, StrokeCap.Round)
}

/** Tête : yeux brillants, joues roses, bouche selon l'humeur. */
private fun DrawScope.head(
    f: Frame,
    mood: Mood,
) {
    drawCircle(MascotColors.SkinDark, 19f * f.u, f.at(50f, 27f))
    drawCircle(MascotColors.Skin, 17.5f * f.u, f.at(50f, 27f))
    drawCircle(MascotColors.SkinDark.copy(alpha = 0.35f), 2.2f * f.u, f.at(41f, 15f))
    drawCircle(MascotColors.SkinDark.copy(alpha = 0.35f), 1.6f * f.u, f.at(58f, 13f))
    val gaze =
        when (mood) {
            Mood.HAPPY -> Offset.Zero
            Mood.CHEER -> Offset(0f, -1.2f * f.u)
            Mood.SAD -> Offset(0f, 1.4f * f.u)
        }
    for (x in listOf(42f, 58f)) {
        drawCircle(LaguneColors.White, 5.6f * f.u, f.at(x, 24f))
        drawCircle(LaguneColors.Ink, 3.2f * f.u, f.at(x, 24.5f) + gaze)
        drawCircle(LaguneColors.White, 1.1f * f.u, f.at(x - 1.1f, 23.2f) + gaze)
        drawOval(MascotColors.Cheek, f.at(x - 5f + (x - 50f) * 0.25f, 30f), f.size(7f, 3.6f))
    }
    if (mood == Mood.SAD) {
        drawLine(LaguneColors.Ink, f.at(36f, 16.5f), f.at(45f, 18.5f), 1.8f * f.u, StrokeCap.Round)
        drawLine(LaguneColors.Ink, f.at(64f, 16.5f), f.at(55f, 18.5f), 1.8f * f.u, StrokeCap.Round)
    }
    mouth(f, mood)
}

private fun DrawScope.mouth(
    f: Frame,
    mood: Mood,
) {
    val p = Path()
    when (mood) {
        Mood.HAPPY -> {
            p.moveTo(f.at(45f, 32f).x, f.at(45f, 32f).y)
            p.quadraticTo(f.at(50f, 37f).x, f.at(50f, 37f).y, f.at(55f, 32f).x, f.at(55f, 32f).y)
            drawPath(p, LaguneColors.Ink, style = Stroke(2f * f.u, cap = StrokeCap.Round))
        }
        Mood.CHEER -> {
            p.moveTo(f.at(44f, 31f).x, f.at(44f, 31f).y)
            p.quadraticTo(f.at(50f, 42f).x, f.at(50f, 42f).y, f.at(56f, 31f).x, f.at(56f, 31f).y)
            p.close()
            drawPath(p, LaguneColors.Ink)
            drawOval(MascotColors.Tongue, f.at(47.5f, 34.5f), f.size(5f, 3f))
        }
        Mood.SAD -> {
            p.moveTo(f.at(45.5f, 36f).x, f.at(45.5f, 36f).y)
            p.quadraticTo(f.at(50f, 31.5f).x, f.at(50f, 31.5f).y, f.at(54.5f, 36f).x, f.at(54.5f, 36f).y)
            drawPath(p, LaguneColors.Ink, style = Stroke(2f * f.u, cap = StrokeCap.Round))
        }
    }
}

private object MascotColors {
    val Skin = Color(0xFF7CC7A4)
    val SkinDark = Color(0xFF3F8F70)
    val Shell = Color(0xFFB07A3B)
    val ShellDark = Color(0xFF6E4620)
    val Plate = Color(0xFFE0AE62)
    val Cheek = Color(0x66F28B78)
    val Tongue = Color(0xFFFF7A6B)
}

private const val UNITS = 100f
