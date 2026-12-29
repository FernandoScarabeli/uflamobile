package io.github.fernandoscarabeli.uflamobile.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.fernandoscarabeli.uflamobile.R
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppTheme
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppType

/** Margens e rolagem iguais em todas as telas. Em tela larga, o conteúdo fica no meio. */
@Composable
fun ScreenColumn(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Box(modifier.fillMaxSize().statusBarsPadding(), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier
                .widthIn(max = 600.dp)
                // Até o fim da tela, senão a rolagem corta o que ainda está crescendo.
                .fillMaxSize()
                .appScroll()
                .padding(start = 20.dp, top = 12.dp, end = 20.dp, bottom = 24.dp),
            content = content
        )
    }
}

/** O mesmo que [ScreenColumn], pra listas que podem ser longas: só monta o que está à vista. */
@Composable
fun ScreenList(modifier: Modifier = Modifier, content: LazyListScope.() -> Unit) {
    Box(modifier.fillMaxSize().statusBarsPadding(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            Modifier.widthIn(max = 600.dp).fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, top = 12.dp, end = 20.dp, bottom = 24.dp),
            flingBehavior = Glide,
            content = content
        )
    }
}

/** Título de um bloco. A linha tem 48 dp pra [seeAll] ser fácil de tocar, e isso já dá o respiro em volta. */
@Composable
fun SectionTitle(
    title: String,
    modifier: Modifier = Modifier,
    count: Int? = null,
    seeAll: String = stringResource(R.string.home_see_all),
    onSeeAll: (() -> Unit)? = null
) {
    Row(
        modifier.padding(top = 12.dp).fillMaxWidth().heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SectionHeader(title, Modifier.weight(1f), count)
        if (onSeeAll != null) {
            Box(
                Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(role = Role.Button, onClick = onSeeAll)
                    .heightIn(min = 48.dp)
                    .padding(start = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(seeAll, color = AppTheme.colors.accent, style = AppType.labelField)
            }
        }
    }
}

/** Ocupa o lugar da lista quando não há nada pra mostrar. */
@Composable
fun EmptyCard(text: String, modifier: Modifier = Modifier) {
    ListCard(listOf(text), modifier) {
        Text(it, Modifier.padding(16.dp), AppTheme.colors.secondaryText, style = AppType.bodyMedium)
    }
}

/** Topo das telas abertas a partir de outra: Voltar e o título. [above] fica entre os dois. */
@Composable
fun DetailHeader(title: String, onBack: () -> Unit, above: (@Composable RowScope.() -> Unit)? = null) {
    BackButton(onBack)
    Column(Modifier.padding(top = 20.dp), Arrangement.spacedBy(10.dp)) {
        if (above != null) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                content = above
            )
        }
        Text(title, Modifier.semantics { heading() }, AppTheme.colors.text, style = AppType.titleLarge)
    }
}
