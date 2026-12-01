package dev.kevin.kevtortue.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable

/** Thème du jeu : crème, encre brune, corail pour agir ; Material 3 pour les composants système. */
@Composable
fun LaguneTheme(content: @Composable () -> Unit) {
    val scheme =
        lightColorScheme(
            primary = LaguneColors.Action,
            onPrimary = LaguneColors.White,
            secondary = LaguneColors.Sun,
            onSecondary = LaguneColors.Ink,
            background = LaguneColors.Sand,
            onBackground = LaguneColors.Ink,
            surface = LaguneColors.Paper,
            onSurface = LaguneColors.Ink,
            surfaceVariant = LaguneColors.SandDeep,
            onSurfaceVariant = LaguneColors.InkSoft,
            outline = LaguneColors.SandLine,
            error = LaguneColors.Danger,
        )
    MaterialTheme(colorScheme = scheme) {
        CompositionLocalProvider(LocalLaguneTypography provides laguneTypography(), content = content)
    }
}

/** Accès court aux styles du jeu : `LaguneTheme.type.title`. */
object LaguneTheme {
    val type: LaguneTypography
        @Composable @ReadOnlyComposable
        get() = LocalLaguneTypography.current
}
