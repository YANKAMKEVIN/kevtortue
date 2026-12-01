package dev.kevin.kevtortue.ui.album

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.kevin.kevtortue.domain.campaign.Campaign
import dev.kevin.kevtortue.presentation.album.AlbumUiState
import dev.kevin.kevtortue.presentation.album.AlbumViewModel
import dev.kevin.kevtortue.presentation.album.StageCard
import dev.kevin.kevtortue.resources.Res
import dev.kevin.kevtortue.resources.album_best_streak
import dev.kevin.kevtortue.resources.album_beyond
import dev.kevin.kevtortue.resources.album_locked
import dev.kevin.kevtortue.resources.album_progress
import dev.kevin.kevtortue.resources.album_stamp_done
import dev.kevin.kevtortue.resources.album_stamp_todo
import dev.kevin.kevtortue.resources.album_title
import dev.kevin.kevtortue.resources.back
import dev.kevin.kevtortue.resources.stars
import dev.kevin.kevtortue.ui.components.LaguneIcons
import dev.kevin.kevtortue.ui.components.MenuScaffold
import dev.kevin.kevtortue.ui.components.ProgressPill
import dev.kevin.kevtortue.ui.text.stageName
import dev.kevin.kevtortue.ui.theme.Dimens
import dev.kevin.kevtortue.ui.theme.LaguneColors
import dev.kevin.kevtortue.ui.theme.LaguneTheme
import dev.kevin.kevtortue.ui.theme.Spacing
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun AlbumScreen(viewModel: AlbumViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    AlbumScreenContent(state, viewModel::onBack)
}

/** Le carnet de la lagune : une page par étape, où une tortue éclot quand ses dix niveaux sont gagnés. */
@Composable
fun AlbumScreenContent(
    state: AlbumUiState,
    onBack: () -> Unit,
) {
    MenuScaffold(stringResource(Res.string.album_title), stringResource(Res.string.back), onBack, "ecran-carnet") {
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(bottom = Spacing.xl),
            verticalArrangement = Arrangement.spacedBy(Spacing.m),
        ) {
            Text(
                pluralStringResource(Res.plurals.stars, state.stars, state.stars) + " · " +
                    pluralStringResource(Res.plurals.album_best_streak, state.bestStreak, state.bestStreak),
                style = LaguneTheme.type.bodyStrong,
            )
            state.stages.forEach { Stage(it) }
            if (state.beyond > 0) {
                Text(pluralStringResource(Res.plurals.album_beyond, state.beyond, state.beyond), style = LaguneTheme.type.body)
            }
        }
    }
}

@Composable
private fun Stage(card: StageCard) {
    val reached = card.won > 0 || card.current
    val shape = RoundedCornerShape(Dimens.cardRadius)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (reached) LaguneColors.Paper else LaguneColors.SandDeep)
            .border(Dimens.border, if (card.current) LaguneColors.Action else LaguneColors.SandLine, shape)
            .padding(Spacing.m)
            .testTag("etape-${card.index}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        Stamp(card)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Text(stringResource(stageName(card.index)), style = LaguneTheme.type.heading)
            if (reached) {
                ProgressPill(card.won / Campaign.STAGE.toFloat(), Modifier.fillMaxWidth())
                Text(
                    stringResource(Res.string.album_progress, card.won, Campaign.STAGE) + " · " +
                        pluralStringResource(Res.plurals.stars, card.stars, card.stars),
                    style = LaguneTheme.type.label,
                )
            } else {
                Text(stringResource(Res.string.album_locked, card.index * Campaign.STAGE + 1), style = LaguneTheme.type.label)
            }
        }
    }
}

/** La tortue de l'étape : éclose et colorée une fois les dix niveaux gagnés, cadenas sinon. */
@Composable
private fun Stamp(card: StageCard) {
    val shell = HATCHLINGS[card.index % HATCHLINGS.size]
    val label = stringResource(if (card.stamped) Res.string.album_stamp_done else Res.string.album_stamp_todo)
    Box(Modifier.size(Dimens.stamp).semantics { contentDescription = label }, contentAlignment = Alignment.Center) {
        if (card.stamped) {
            Canvas(Modifier.size(Dimens.stamp).rotate(STAMP_TILT).clearAndSetSemantics {}) {
                val r = size.minDimension / 2
                val c = Offset(size.width / 2, size.height / 2)
                drawCircle(LaguneColors.SandDeep, r * OUTER, c)
                drawCircle(shell, r * OUTER, c, style = Stroke(r * THIN))
                drawHatchling(c, r, shell)
            }
        } else {
            Icon(LaguneIcons.Lock, contentDescription = null, tint = LaguneColors.InkFaint, modifier = Modifier.size(Dimens.icon))
        }
    }
}

/** Une petite tortue vue de dessus : quatre nageoires, la tête, et la carapace à écailles. */
private fun DrawScope.drawHatchling(
    c: Offset,
    r: Float,
    shell: Color,
) {
    val skin = LaguneColors.Leaf
    listOf(-1f to -1f, 1f to -1f, -1f to 1f, 1f to 1f).forEach { (dx, dy) ->
        drawOval(skin, Offset(c.x + dx * r * 0.36f - r * 0.14f, c.y + dy * r * 0.3f - r * 0.1f), Size(r * 0.28f, r * 0.2f))
    }
    drawCircle(skin, r * 0.14f, Offset(c.x, c.y - r * 0.5f))
    drawOval(shell, Offset(c.x - r * 0.36f, c.y - r * 0.4f), Size(r * 0.72f, r * 0.84f))
    drawCircle(LaguneColors.Paper, r * 0.1f, Offset(c.x, c.y - r * 0.02f), alpha = 0.6f)
    listOf(-1f to -1f, 1f to -1f, -1f to 1f, 1f to 1f).forEach { (dx, dy) ->
        drawCircle(LaguneColors.Paper, r * 0.06f, Offset(c.x + dx * r * 0.18f, c.y + dy * r * 0.2f), alpha = 0.6f)
    }
}

/** Couleur de carapace de chaque étape. */
private val HATCHLINGS: List<Color> =
    listOf(LaguneColors.Water, LaguneColors.Leaf, LaguneColors.SunDeep, LaguneColors.Reef, LaguneColors.Coral, LaguneColors.ActionDeep)

private const val STAMP_TILT = -12f
private const val OUTER = 0.9f
private const val THIN = 0.06f
