package io.github.fernandoscarabeli.uflamobile.ui.restaurant

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.fernandoscarabeli.uflamobile.R
import io.github.fernandoscarabeli.uflamobile.data.SourceError
import io.github.fernandoscarabeli.uflamobile.data.StudentData
import io.github.fernandoscarabeli.uflamobile.domain.DayMenu
import io.github.fernandoscarabeli.uflamobile.domain.Meal
import io.github.fernandoscarabeli.uflamobile.domain.MealKind
import io.github.fernandoscarabeli.uflamobile.domain.startOfWeek
import io.github.fernandoscarabeli.uflamobile.domain.upcomingMeals
import io.github.fernandoscarabeli.uflamobile.ui.UpdateProblem
import io.github.fernandoscarabeli.uflamobile.ui.UpdateState
import io.github.fernandoscarabeli.uflamobile.ui.asUpdateTime
import io.github.fernandoscarabeli.uflamobile.ui.asWeekRange
import io.github.fernandoscarabeli.uflamobile.ui.components.AnimatedSwap
import io.github.fernandoscarabeli.uflamobile.ui.components.DayMark
import io.github.fernandoscarabeli.uflamobile.ui.components.DetailHeader
import io.github.fernandoscarabeli.uflamobile.ui.components.ListCard
import io.github.fernandoscarabeli.uflamobile.ui.components.Loading
import io.github.fernandoscarabeli.uflamobile.ui.components.ScreenColumn
import io.github.fernandoscarabeli.uflamobile.ui.components.SectionHeader
import io.github.fernandoscarabeli.uflamobile.ui.components.SegmentedSelector
import io.github.fernandoscarabeli.uflamobile.ui.components.SkeletonBlock
import io.github.fernandoscarabeli.uflamobile.ui.components.WeekDay
import io.github.fernandoscarabeli.uflamobile.ui.components.dashedBorder
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppTheme
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppType
import io.github.fernandoscarabeli.uflamobile.ui.theme.pressScale
import io.github.fernandoscarabeli.uflamobile.ui.toLocal
import io.github.fernandoscarabeli.uflamobile.ui.updateProblems
import java.time.LocalDate
import java.time.LocalDateTime

private const val DAYS_IN_WEEK = 7L
private val PlateShape = RoundedCornerShape(20.dp)

@get:StringRes
internal val MealKind.label: Int
    get() = when (this) {
        MealKind.LUNCH -> R.string.restaurant_lunch
        MealKind.DINNER -> R.string.restaurant_dinner
    }

class RestaurantActions(
    val onBack: () -> Unit,
    val onRefresh: () -> Unit,
    /** Pede o cardápio da semana desse dia. */
    val onShowWeek: (LocalDate) -> Unit,
    val onBuyCredits: () -> Unit
)

/** Créditos e cardápio do RU. Sem [openedDay] e [openedKind], abre na próxima refeição. */
@Composable
fun RestaurantScreen(
    student: StudentData,
    update: UpdateState,
    now: LocalDateTime,
    actions: RestaurantActions,
    openedDay: LocalDate? = null,
    openedKind: MealKind? = null
) {
    val today = now.toLocalDate()
    val next = remember(student.menus, now) { student.menus.upcomingMeals(now).firstOrNull() }
    var chosenDay by rememberSaveable { mutableStateOf(openedDay) }
    var chosenKind by rememberSaveable { mutableStateOf(openedKind) }
    val day = chosenDay ?: next?.date ?: today
    val monday = day.startOfWeek()
    val menus = remember(student.menus) { student.menus.associateBy { it.date } }

    // A semana de hoje já vem na atualização normal.
    LaunchedEffect(monday, update.isUpdating) {
        val isMissing = (0 until DAYS_IN_WEEK).any { monday.plusDays(it) !in menus }
        if (!update.isUpdating && (isMissing || monday != today.startOfWeek())) actions.onShowWeek(monday)
    }

    ScreenColumn {
        DetailHeader(stringResource(R.string.restaurant), actions.onBack)
        // Se só as notas vieram num formato estranho, aqui não muda nada.
        val error = update.restaurantError ?: update.sigError.takeIf { it != SourceError.UNREADABLE }
        AnimatedSwap(updateProblems(error, null)) { messages ->
            val updatedAt = student.sigUpdatedAt?.toLocal()?.asUpdateTime(today)
            UpdateProblem(messages, updatedAt?.let { stringResource(R.string.data_from, it) }, actions.onRefresh)
        }
        CreditsPlate(student.restaurantCredits, update.isUpdating, actions.onBuyCredits)
        Week(day, today, menus) { chosenDay = it }

        val menu = menus[day]
        val state = when {
            menu != null && menu.meals.isNotEmpty() -> MenuState.READY
            menu != null -> MenuState.EMPTY
            error == null -> MenuState.LOADING
            else -> MenuState.FAILED
        }
        AnimatedSwap(day to state, direction = { from, to -> to.first.compareTo(from.first) }) { (shownDay, shown) ->
            when (shown) {
                MenuState.READY -> menus[shownDay]?.let { shownMenu ->
                    val kinds = shownMenu.meals.map { it.kind }
                    val kind = chosenKind.takeIf { it in kinds }
                        ?: next?.kind?.takeIf { next.date == shownDay }
                        ?: kinds.firstOrNull()
                        ?: return@let
                    DayMeals(shownMenu, kind) { chosenKind = it }
                }

                MenuState.EMPTY -> NoMenu()

                MenuState.LOADING -> Loading(Modifier.padding(top = 20.dp)) { MenuSkeleton() }

                // O aviso do topo já explica.
                MenuState.FAILED -> Unit
            }
        }
    }
}

private enum class MenuState { READY, EMPTY, LOADING, FAILED }

/** Sem saldo depois de atualizar, o aluno não tem cadastro no RU, e a placa não aparece. */
@Composable
private fun CreditsPlate(credits: Int?, isUpdating: Boolean, onBuy: () -> Unit) {
    val colors = AppTheme.colors
    if (credits == null) {
        if (isUpdating) {
            Loading(Modifier.padding(top = 20.dp)) {
                Spacer(Modifier.fillMaxWidth().height(87.dp).background(colors.skeleton, PlateShape))
            }
        }
        return
    }
    // Com letra grande, o botão desce.
    FlowRow(
        Modifier
            .padding(top = 20.dp)
            .fillMaxWidth()
            .background(colors.sign, PlateShape)
            .padding(horizontal = 22.dp, vertical = 18.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        itemVerticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            Modifier.padding(end = 12.dp).semantics(mergeDescendants = true) {},
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(credits.toString(), Modifier.alignByBaseline(), colors.onSign, style = AppType.titleScreen)
            Text(
                pluralStringResource(R.plurals.restaurant_credits_unit, credits),
                Modifier.alignByBaseline(),
                colors.onSignSecondary,
                style = AppType.bodyLarge
            )
        }
        val interactionSource = remember { MutableInteractionSource() }
        Row(
            Modifier
                .pressScale(interactionSource)
                .clip(CircleShape)
                .background(colors.pill)
                .clickable(interactionSource, ripple(), role = Role.Button, onClick = onBuy)
                .heightIn(min = 48.dp)
                .padding(start = 16.dp, end = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                stringResource(R.string.restaurant_buy),
                Modifier.padding(top = 2.dp),
                colors.onPill,
                style = AppType.bodyStrong
            )
            Icon(painterResource(R.drawable.ic_open), null, Modifier.size(18.dp), colors.onPill)
        }
    }
}

/** Os sete dias da semana de [day]. As setas levam ao mesmo dia da outra semana. */
@Composable
private fun Week(day: LocalDate, today: LocalDate, menus: Map<LocalDate, DayMenu>, onSelectDay: (LocalDate) -> Unit) {
    val monday = day.startOfWeek()
    Row(Modifier.padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        SectionHeader(stringResource(R.string.restaurant_menu), Modifier.weight(1f))
        WeekButton(R.drawable.ic_back, stringResource(R.string.restaurant_previous_week)) {
            onSelectDay(day.minusWeeks(1))
        }
        Text(monday.asWeekRange(), color = AppTheme.colors.text, style = AppType.labelStrong)
        WeekButton(R.drawable.ic_forward, stringResource(R.string.restaurant_next_week)) {
            onSelectDay(day.plusWeeks(1))
        }
    }
    Row(
        Modifier.padding(top = 4.dp).fillMaxWidth().selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        for (offset in 0 until DAYS_IN_WEEK) {
            val date = monday.plusDays(offset)
            val hasMenu = menus[date]?.meals.orEmpty().isNotEmpty()
            WeekDay(
                date,
                if (hasMenu) DayMark.FULL else DayMark.NONE,
                stringResource(
                    if (hasMenu) R.string.restaurant_day_with_menu else R.string.restaurant_day_without_menu
                ),
                isSelected = date == day,
                onClick = { onSelectDay(date) },
                Modifier.weight(1f),
                isToday = date == today
            )
        }
    }
}

@Composable
private fun WeekButton(@DrawableRes icon: Int, description: String, onClick: () -> Unit) {
    Box(
        Modifier.size(48.dp).clip(CircleShape).clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(painterResource(icon), description, Modifier.size(20.dp), AppTheme.colors.text)
    }
}

/** A refeição escolhida. Dia só com uma não precisa de escolha. */
@Composable
private fun DayMeals(menu: DayMenu, kind: MealKind, onSelect: (MealKind) -> Unit) {
    val meals = menu.meals
    if (meals.size > 1) {
        SegmentedSelector(
            meals.map { stringResource(it.kind.label) },
            meals.indexOfFirst { it.kind == kind },
            { onSelect(meals[it].kind) },
            Modifier.padding(top = 16.dp)
        )
    } else {
        SectionHeader(stringResource(kind.label), Modifier.padding(top = 20.dp))
    }
    AnimatedSwap(kind, direction = { from, to -> to.compareTo(from) }) { shown ->
        val meal = meals.firstOrNull { it.kind == shown }?.meal ?: return@AnimatedSwap
        ListCard(meal.rows(), Modifier.padding(top = 16.dp)) { (label, dishes) -> DishRow(label, dishes) }
    }
    Text(
        stringResource(R.string.restaurant_warning),
        Modifier.padding(top = 16.dp),
        AppTheme.colors.secondaryText,
        style = AppType.label
    )
}

/** O que interessa mais vem primeiro. Arroz e feijão tem todo dia. */
private fun Meal.rows(): List<Pair<Int, List<String>>> = buildList {
    add(R.string.restaurant_main to main)
    if (vegetarian == vegan) {
        add(R.string.restaurant_vegetarian_and_vegan to vegetarian)
    } else {
        add(R.string.restaurant_vegetarian to vegetarian)
        add(R.string.restaurant_vegan to vegan)
    }
    add(R.string.restaurant_side to side)
    add(R.string.restaurant_salad to salad)
    add(R.string.restaurant_base to base)
}.filter { (_, dishes) -> dishes.isNotEmpty() }

@Composable
private fun DishRow(@StringRes label: Int, dishes: List<String>) {
    val colors = AppTheme.colors
    Column(
        Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {}
            .padding(start = 16.dp, top = 13.dp, end = 16.dp, bottom = 11.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(stringResource(label), color = colors.secondaryText, style = AppType.label)
        dishes.forEach { Text(it, color = colors.text, style = AppType.bodyLarge) }
    }
}

@Composable
private fun NoMenu() {
    val colors = AppTheme.colors
    Row(
        Modifier
            .padding(top = 20.dp)
            .fillMaxWidth()
            .dashedBorder(colors.tertiaryText, 1.dp, 16.dp)
            .heightIn(min = 56.dp)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(painterResource(R.drawable.ic_calendar), null, Modifier.size(22.dp), colors.accent)
        Text(stringResource(R.string.restaurant_none_on_day), color = colors.secondaryText, style = AppType.bodyMedium)
    }
}

@Composable
private fun MenuSkeleton() = ListCard(listOf(110, 160, 190, 120, 80)) { width ->
    Column(Modifier.padding(16.dp), Arrangement.spacedBy(10.dp)) {
        SkeletonBlock(84.dp, 10.dp)
        SkeletonBlock(width.dp, 14.dp)
    }
}
