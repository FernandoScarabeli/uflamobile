package io.github.fernandoscarabeli.uflamobile.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppTheme
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppType

internal val PlateShape = RoundedCornerShape(6.dp)

// A Overpass fica alta na linha. O espaço maior em cima centraliza o texto.
private val PlatePadding = Modifier.padding(start = 8.dp, top = 5.dp, end = 8.dp, bottom = 3.dp)
private val TagPadding = Modifier.padding(start = 8.dp, top = 3.dp, end = 8.dp, bottom = 1.dp)

/** Placa verde do campus: código da matéria ou da sala. */
@Composable
fun Plate(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        modifier = modifier.background(AppTheme.colors.sign, PlateShape).then(PlatePadding),
        color = AppTheme.colors.onSign,
        style = AppType.plate,
        maxLines = 1
    )
}

/** Placa sem destaque, pra não competir com a verde. */
@Composable
fun NeutralPlate(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        modifier = modifier
            .background(AppTheme.colors.background, PlateShape)
            .border(1.dp, AppTheme.colors.border, PlateShape)
            .padding(1.dp)
            .then(PlatePadding),
        color = AppTheme.colors.secondaryText,
        style = AppType.plate,
        maxLines = 1
    )
}

enum class TagTone { POSITIVE, WARNING }

/** Etiqueta curta, como "Novo". */
@Composable
fun Tag(text: String, modifier: Modifier = Modifier, tone: TagTone = TagTone.POSITIVE) {
    val colors = AppTheme.colors
    val (background, foreground) = when (tone) {
        TagTone.POSITIVE -> colors.pill to colors.onPill
        TagTone.WARNING -> colors.warningBackground to colors.warning
    }
    Text(
        text = text,
        modifier = modifier.background(background, CircleShape).then(TagPadding),
        color = foreground,
        style = AppType.tag,
        maxLines = 1
    )
}
