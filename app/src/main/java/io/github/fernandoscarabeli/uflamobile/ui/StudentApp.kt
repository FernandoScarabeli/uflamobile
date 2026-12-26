package io.github.fernandoscarabeli.uflamobile.ui

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.NavController
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import io.github.fernandoscarabeli.uflamobile.R
import io.github.fernandoscarabeli.uflamobile.data.StudentData
import io.github.fernandoscarabeli.uflamobile.ui.components.AppNavigationBar
import io.github.fernandoscarabeli.uflamobile.ui.components.AppTab
import io.github.fernandoscarabeli.uflamobile.ui.grades.GradesScreen
import io.github.fernandoscarabeli.uflamobile.ui.home.HomeActions
import io.github.fernandoscarabeli.uflamobile.ui.home.HomeScreen
import io.github.fernandoscarabeli.uflamobile.ui.subject.SubjectActions
import io.github.fernandoscarabeli.uflamobile.ui.subject.SubjectScreen
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppMotion
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppTheme
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppType
import java.time.LocalDateTime
import kotlinx.coroutines.delay
import kotlinx.serialization.Serializable

// Rota não pode ser private: a navegação lê o serializador por reflexão e o app fecharia ao abrir.
@Serializable
internal data object HomeRoute

@Serializable
internal data object GradesRoute

@Serializable
internal data object ScheduleRoute

@Serializable
internal data object ActivitiesRoute

@Serializable
internal data object AbsencesRoute

@Serializable
internal data class SubjectRoute(val enrollmentId: String)

private val AppTab.route: Any
    get() = when (this) {
        AppTab.HOME -> HomeRoute
        AppTab.GRADES -> GradesRoute
        AppTab.SCHEDULE -> ScheduleRoute
        AppTab.ACTIVITIES -> ActivitiesRoute
    }

/** As telas de quem entrou, com a barra de baixo nas quatro abas. */
@Composable
fun StudentApp(student: StudentData, update: UpdateState, onRefresh: () -> Unit, onSignOut: () -> Unit) {
    val navController = rememberNavController()
    val now by rememberNow()
    val destination = navController.currentBackStackEntryAsState().value?.destination
    val currentTab = AppTab.entries.find { destination?.hasRoute(it.route::class) == true }
        ?: AppTab.GRADES.takeIf { destination?.hasRoute<SubjectRoute>() == true }
    val openSubject = { id: String -> navController.navigate(SubjectRoute(id)) { launchSingleTop = true } }
    val openAbsences = { navController.navigate(AbsencesRoute) { launchSingleTop = true } }
    val openTab = { tab: AppTab -> navController.openTab(tab, currentTab) }

    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))) {
        NavHost(
            navController,
            startDestination = HomeRoute,
            modifier = Modifier.weight(1f),
            enterTransition = { fadeIn(tween(AppMotion.TAB_MILLIS)) },
            exitTransition = { fadeOut(tween(AppMotion.TAB_MILLIS)) }
        ) {
            composable<HomeRoute> {
                val actions = HomeActions(
                    onRefresh = onRefresh,
                    onSignOut = onSignOut,
                    onGrades = { openTab(AppTab.GRADES) },
                    onSchedule = { openTab(AppTab.SCHEDULE) },
                    onActivities = { openTab(AppTab.ACTIVITIES) },
                    onAbsences = openAbsences,
                    onSubject = openSubject
                )
                HomeScreen(student, update, now, actions)
            }
            composable<GradesRoute> { GradesScreen(student, update, now.toLocalDate(), onRefresh, openSubject) }
            composable<ScheduleRoute> { PendingScreen(stringResource(R.string.tab_schedule)) }
            composable<ActivitiesRoute> { PendingScreen(stringResource(R.string.tab_activities)) }
            composable<AbsencesRoute> { PendingScreen(stringResource(R.string.absences)) }
            composable<SubjectRoute> { entry ->
                val id = entry.toRoute<SubjectRoute>().enrollmentId
                // Se a matéria sair do SIG com a tela aberta, não há mais o que mostrar.
                val subject = student.subjects.find { it.enrollmentId == id } ?: return@composable
                val actions = SubjectActions(
                    onBack = { navController.popBackStack() },
                    onMaterials = { openTab(AppTab.ACTIVITIES) },
                    onMarkAbsence = openAbsences
                )
                SubjectScreen(student, subject, now, actions)
            }
        }
        if (currentTab != null) AppNavigationBar(currentTab, openTab)
    }
}

/** Voltar sai de qualquer aba pro Início, e cada aba guarda onde estava. Tocar na aba atual volta pro começo dela. */
private fun NavController.openTab(tab: AppTab, current: AppTab?) {
    if (tab == AppTab.HOME) {
        popBackStack(HomeRoute, inclusive = false)
        return
    }
    if (tab == current && popBackStack(tab.route, inclusive = false)) return
    navigate(tab.route) {
        popUpTo(graph.findStartDestination().id) { saveState = tab != current }
        launchSingleTop = true
        restoreState = tab != current
    }
}

// TODO: some quando Faltas, Aulas e Atividades existirem.
@Composable
private fun PendingScreen(title: String) {
    Text(title, Modifier.statusBarsPadding().padding(20.dp), AppTheme.colors.text, style = AppType.titleScreen)
}

private const val MILLIS_IN_MINUTE = 60_000L

/** A hora, renovada a cada minuto e sempre que o app volta pra tela. */
@Composable
private fun rememberNow() = LocalLifecycleOwner.current.let { owner ->
    produceState<LocalDateTime>(LocalDateTime.now(), owner) {
        owner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                value = LocalDateTime.now()
                delay(MILLIS_IN_MINUTE - System.currentTimeMillis() % MILLIS_IN_MINUTE)
            }
        }
    }
}
