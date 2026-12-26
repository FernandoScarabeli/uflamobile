package io.github.fernandoscarabeli.uflamobile.ui

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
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
import io.github.fernandoscarabeli.uflamobile.ui.absences.MarkAbsenceSheet
import io.github.fernandoscarabeli.uflamobile.ui.components.AppNavigationBar
import io.github.fernandoscarabeli.uflamobile.ui.components.AppTab
import io.github.fernandoscarabeli.uflamobile.ui.components.Notice
import io.github.fernandoscarabeli.uflamobile.ui.components.NoticeKind
import io.github.fernandoscarabeli.uflamobile.ui.grades.GradesScreen
import io.github.fernandoscarabeli.uflamobile.ui.home.HomeActions
import io.github.fernandoscarabeli.uflamobile.ui.home.HomeScreen
import io.github.fernandoscarabeli.uflamobile.ui.schedule.ScheduleScreen
import io.github.fernandoscarabeli.uflamobile.ui.subject.SubjectActions
import io.github.fernandoscarabeli.uflamobile.ui.subject.SubjectScreen
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppMotion
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppTheme
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppType
import java.time.LocalDate
import java.time.LocalDateTime
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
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
fun StudentApp(
    student: StudentData,
    update: UpdateState,
    onRefresh: () -> Unit,
    onSignOut: () -> Unit,
    onSetAbsence: (enrollmentId: String, day: LocalDate, isAbsent: Boolean) -> Unit
) {
    val navController = rememberNavController()
    val now by rememberNow()
    val destination = navController.currentBackStackEntryAsState().value?.destination
    val currentTab = AppTab.entries.find { destination?.hasRoute(it.route::class) == true }
        ?: AppTab.GRADES.takeIf { destination?.hasRoute<SubjectRoute>() == true }
    val openSubject = { id: String -> navController.navigate(SubjectRoute(id)) { launchSingleTop = true } }
    // Nulo é hoje. Se o dia virar com o app aberto, volta pra hoje.
    var scheduleDay by rememberSaveable(now.toLocalDate()) { mutableStateOf<LocalDate?>(null) }
    val openTab = { tab: AppTab ->
        if (tab == AppTab.SCHEDULE) scheduleDay = null
        navController.openTab(tab, currentTab)
    }

    var isMarkingAbsence by rememberSaveable { mutableStateOf(false) }
    var absenceSubjectId by rememberSaveable { mutableStateOf<String?>(null) }
    val openAbsences = { enrollmentId: String? ->
        absenceSubjectId = enrollmentId
        isMarkingAbsence = true
    }
    val notices = remember { SnackbarHostState() }
    val setAbsence = rememberSetAbsence(notices, onSetAbsence)

    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))) {
        Box(Modifier.weight(1f)) {
            NavHost(
                navController,
                startDestination = HomeRoute,
                modifier = Modifier.fillMaxSize(),
                enterTransition = { fadeIn(tween(AppMotion.TAB_MILLIS)) },
                exitTransition = { fadeOut(tween(AppMotion.TAB_MILLIS)) }
            ) {
                composable<HomeRoute> {
                    val actions = HomeActions(
                        onRefresh = onRefresh,
                        onSignOut = onSignOut,
                        onGrades = { openTab(AppTab.GRADES) },
                        onSchedule = { day ->
                            openTab(AppTab.SCHEDULE)
                            scheduleDay = day?.takeIf { it != now.toLocalDate() }
                        },
                        onActivities = { openTab(AppTab.ACTIVITIES) },
                        onAbsences = { openAbsences(null) },
                        onSubject = openSubject
                    )
                    HomeScreen(student, update, now, actions)
                }
                composable<GradesRoute> { GradesScreen(student, update, now.toLocalDate(), onRefresh, openSubject) }
                composable<ScheduleRoute> {
                    ScheduleScreen(student, update, now, scheduleDay, { scheduleDay = it }, onRefresh)
                }
                composable<ActivitiesRoute> { PendingScreen(stringResource(R.string.tab_activities)) }
                composable<SubjectRoute> { entry ->
                    val id = entry.toRoute<SubjectRoute>().enrollmentId
                    // Se a matéria sair do SIG com a tela aberta, não há mais o que mostrar.
                    val subject = student.subjects.find { it.enrollmentId == id } ?: return@composable
                    val actions = SubjectActions(
                        onBack = { navController.popBackStack() },
                        onMaterials = { openTab(AppTab.ACTIVITIES) },
                        onMarkAbsence = { openAbsences(id) },
                        onUnmarkAbsence = { day -> setAbsence(id, day, false) }
                    )
                    SubjectScreen(student, subject, now, actions)
                }
            }
            SnackbarHost(notices, Modifier.align(Alignment.BottomCenter).widthIn(max = 600.dp).padding(16.dp)) {
                Notice(it.visuals.message, it.visuals.actionLabel.orEmpty(), it::performAction, NoticeKind.DONE)
            }
        }
        if (currentTab != null) AppNavigationBar(currentTab, openTab)
    }

    if (isMarkingAbsence) {
        MarkAbsenceSheet(
            student,
            now.toLocalDate(),
            absenceSubjectId,
            onMark = { enrollmentId, day -> setAbsence(enrollmentId, day, true) },
            onDismiss = { isMarkingAbsence = false }
        )
    }
}

/** Grava a falta e mostra o aviso com "Desfazer". */
@Composable
private fun rememberSetAbsence(
    notices: SnackbarHostState,
    onSetAbsence: (String, LocalDate, Boolean) -> Unit
): (String, LocalDate, Boolean) -> Unit {
    val scope = rememberCoroutineScope()
    val resources = LocalResources.current
    val currentOnSetAbsence by rememberUpdatedState(onSetAbsence)
    return remember(resources) {
        { enrollmentId, day, isAbsent ->
            currentOnSetAbsence(enrollmentId, day, isAbsent)
            notices.currentSnackbarData?.dismiss()
            scope.launch {
                val message = if (isAbsent) R.string.absence_marked else R.string.absence_unmarked
                val answer = notices.showSnackbar(
                    resources.getString(message, day.asDayMonth()),
                    resources.getString(R.string.undo),
                    duration = SnackbarDuration.Long
                )
                if (answer == SnackbarResult.ActionPerformed) currentOnSetAbsence(enrollmentId, day, !isAbsent)
            }
        }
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

// TODO: some quando Atividades existir.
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
