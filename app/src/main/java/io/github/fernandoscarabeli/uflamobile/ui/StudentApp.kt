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
import io.github.fernandoscarabeli.uflamobile.ui.home.HomeActions
import io.github.fernandoscarabeli.uflamobile.ui.home.HomeScreen
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppMotion
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppTheme
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppType
import java.time.LocalDateTime
import kotlinx.coroutines.delay
import kotlinx.serialization.Serializable

@Serializable
private data object HomeRoute

@Serializable
private data object GradesRoute

@Serializable
private data object ScheduleRoute

@Serializable
private data object ActivitiesRoute

@Serializable
private data object AbsencesRoute

@Serializable
private data class SubjectRoute(val enrollmentId: String)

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
                    onGrades = { navController.openTab(AppTab.GRADES) },
                    onSchedule = { navController.openTab(AppTab.SCHEDULE) },
                    onActivities = { navController.openTab(AppTab.ACTIVITIES) },
                    onAbsences = { navController.navigate(AbsencesRoute) { launchSingleTop = true } },
                    onSubject = { navController.navigate(SubjectRoute(it)) { launchSingleTop = true } }
                )
                HomeScreen(student, update, now, actions)
            }
            composable<GradesRoute> { PendingScreen(stringResource(R.string.tab_grades)) }
            composable<ScheduleRoute> { PendingScreen(stringResource(R.string.tab_schedule)) }
            composable<ActivitiesRoute> { PendingScreen(stringResource(R.string.tab_activities)) }
            composable<AbsencesRoute> { PendingScreen(stringResource(R.string.absences)) }
            composable<SubjectRoute> { entry ->
                val id = entry.toRoute<SubjectRoute>().enrollmentId
                PendingScreen(student.subjects.find { it.enrollmentId == id }?.name.orEmpty())
            }
        }
        if (currentTab != null) AppNavigationBar(currentTab, navController::openTab)
    }
}

/** Voltar sai de qualquer aba pro Início, e cada aba guarda onde estava. */
private fun NavController.openTab(tab: AppTab) = navigate(tab.route) {
    popUpTo(graph.findStartDestination().id) { saveState = true }
    launchSingleTop = true
    restoreState = true
}

// TODO: some quando Notas, Matéria, Faltas, Aulas e Atividades existirem.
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
