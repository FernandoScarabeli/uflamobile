package io.github.fernandoscarabeli.uflamobile.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppMotion
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppTheme
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppType
import io.github.fernandoscarabeli.uflamobile.ui.theme.loadingPulse

private val CardRadius = 16.dp
internal val CardShape = RoundedCornerShape(CardRadius)

/** Card com uma linha por item, separadas por um traço. Se uma linha entra ou sai, a altura acompanha. */
@Composable
fun <T> ListCard(items: List<T>, modifier: Modifier = Modifier, row: @Composable (T) -> Unit) {
    val colors = AppTheme.colors
    Column(
        modifier
            .fillMaxWidth()
            .clip(CardShape)
            .background(colors.surface)
            .border(1.dp, colors.border, CardShape)
            .padding(1.dp)
            .animateContentSize(tween(AppMotion.TAB_MILLIS, 0, AppMotion.enter))
    ) {
        items.forEachIndexed { index, item ->
            if (index > 0) HorizontalDivider(color = colors.border)
            row(item)
        }
    }
}

/** O mesmo desenho do [ListCard] numa [ScreenList], com cada linha montada só quando aparece. */
fun <T> LazyListScope.listCard(items: List<T>, row: @Composable (T) -> Unit) = itemsIndexed(items) { index, item ->
    val colors = AppTheme.colors
    val isFirst = index == 0
    val isLast = index == items.lastIndex
    val top = if (isFirst) CardRadius else 0.dp
    val bottom = if (isLast) CardRadius else 0.dp
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(top, top, bottom, bottom))
            .background(colors.surface)
            .cardSlice(colors.border, isFirst, isLast)
            .padding(start = 1.dp, top = if (isFirst) 1.dp else 0.dp, end = 1.dp, bottom = if (isLast) 1.dp else 0.dp)
    ) {
        if (!isFirst) HorizontalDivider(color = colors.border)
        row(item)
    }
}

/** A borda do card que passa por esta linha. O que sobra em cima e embaixo fica fora do corte. */
private fun Modifier.cardSlice(color: Color, isFirst: Boolean, isLast: Boolean) = drawBehind {
    val stroke = 1.dp.toPx()
    val radius = CardRadius.toPx()
    val top = if (isFirst) 0f else -2 * radius
    val bottom = if (isLast) size.height else size.height + 2 * radius
    drawRoundRect(
        color,
        Offset(stroke / 2, top + stroke / 2),
        Size(size.width - stroke, bottom - top - stroke),
        CornerRadius(radius - stroke / 2),
        Stroke(stroke)
    )
}

/** Nome do grupo e quantos itens tem. */
@Composable
fun SectionHeader(title: String, modifier: Modifier = Modifier, count: Int? = null) {
    Row(
        modifier.semantics(mergeDescendants = true) { heading() },
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, color = AppTheme.colors.text, style = AppType.titleSection)
        if (count != null) {
            Text(count.toString(), color = AppTheme.colors.tertiaryText, style = AppType.bodyStrong)
        }
    }
}

/** Embrulha o que ocupa o lugar do conteúdo enquanto ele carrega. */
@Composable
fun Loading(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) =
    Column(modifier.loadingPulse(), content = content)

/** Ocupa o lugar de uma linha de matéria enquanto carrega. */
@Composable
fun SkeletonRow(modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxWidth().padding(start = 16.dp, top = 16.dp, end = 12.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SkeletonBlock(64.dp, 22.dp, PlateShape)
            Spacer(Modifier.width(12.dp))
            Box(Modifier.weight(1f)) { SkeletonBlock(150.dp, 14.dp) }
            Spacer(Modifier.width(12.dp))
            SkeletonBlock(44.dp, 22.dp, PlateShape)
        }
        Spacer(Modifier.fillMaxWidth().height(4.dp).background(AppTheme.colors.skeleton, CircleShape))
    }
}

@Composable
internal fun SkeletonBlock(width: Dp, height: Dp, shape: Shape = CircleShape) {
    Spacer(Modifier.size(width, height).background(AppTheme.colors.skeleton, shape))
}
