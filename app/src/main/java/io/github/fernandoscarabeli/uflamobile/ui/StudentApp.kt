package io.github.fernandoscarabeli.uflamobile.ui

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import io.github.fernandoscarabeli.uflamobile.R
import io.github.fernandoscarabeli.uflamobile.data.StudentData
import io.github.fernandoscarabeli.uflamobile.data.local.ThemeChoice
import io.github.fernandoscarabeli.uflamobile.data.sig.SigClient
import io.github.fernandoscarabeli.uflamobile.domain.Activity
import io.github.fernandoscarabeli.uflamobile.domain.MealKind
import io.github.fernandoscarabeli.uflamobile.notifications.NotificationKind
import io.github.fernandoscarabeli.uflamobile.notifications.NotificationTarget
import io.github.fernandoscarabeli.uflamobile.ui.absences.AbsencesActions
import io.github.fernandoscarabeli.uflamobile.ui.absences.AbsencesScreen
import io.github.fernandoscarabeli.uflamobile.ui.absences.MarkAbsenceSheet
import io.github.fernandoscarabeli.uflamobile.ui.activities.ActivitiesActions
import io.github.fernandoscarabeli.uflamobile.ui.activities.ActivitiesScreen
import io.github.fernandoscarabeli.uflamobile.ui.activities.ActivityFormScreen
import io.github.fernandoscarabeli.uflamobile.ui.activities.ActivitySheet
import io.github.fernandoscarabeli.uflamobile.ui.activities.ActivitySheetActions
import io.github.fernandoscarabeli.uflamobile.ui.activities.DeletedActivitiesScreen
import io.github.fernandoscarabeli.uflamobile.ui.activities.DoneActivitiesScreen
import io.github.fernandoscarabeli.uflamobile.ui.activities.SubjectMaterialsScreen
import io.github.fernandoscarabeli.uflamobile.ui.activities.subjectNameOf
import io.github.fernandoscarabeli.uflamobile.ui.components.AppNavigationBar
import io.github.fernandoscarabeli.uflamobile.ui.components.AppTab
import io.github.fernandoscarabeli.uflamobile.ui.components.Notice
import io.github.fernandoscarabeli.uflamobile.ui.components.NoticeKind
import io.github.fernandoscarabeli.uflamobile.ui.grades.GradesScreen
import io.github.fernandoscarabeli.uflamobile.ui.home.HomeActions
import io.github.fernandoscarabeli.uflamobile.ui.home.HomeScreen
import io.github.fernandoscarabeli.uflamobile.ui.profile.ProfileActions
import io.github.fernandoscarabeli.uflamobile.ui.profile.ProfileScreen
import io.github.fernandoscarabeli.uflamobile.ui.restaurant.RestaurantActions
import io.github.fernandoscarabeli.uflamobile.ui.restaurant.RestaurantScreen
import io.github.fernandoscarabeli.uflamobile.ui.schedule.ScheduleScreen
import io.github.fernandoscarabeli.uflamobile.ui.subject.SubjectActions
import io.github.fernandoscarabeli.uflamobile.ui.subject.SubjectScreen
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppMotion
import java.time.LocalDate
import java.time.LocalDateTime
import kotlin.math.sign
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
internal data object ProfileRoute

@Serializable
internal data object AbsencesRoute

@Serializable
internal data class SubjectRoute(val enrollmentId: String)

@Serializable
internal data object DoneActivitiesRoute

@Serializable
internal data object DeletedActivitiesRoute

@Serializable
internal data class SubjectMaterialsRoute(val subjectCode: String)

/** Sem [activityId], cria uma atividade. */
@Serializable
internal data class ActivityFormRoute(val activityId: String? = null)

@Serializable
internal data object RestaurantRoute

private val AppTab.route: Any
    get() = when (this) {
        AppTab.HOME -> HomeRoute
        AppTab.GRADES -> GradesRoute
        AppTab.SCHEDULE -> ScheduleRoute
        AppTab.ACTIVITIES -> ActivitiesRoute
        AppTab.ABSENCES -> AbsencesRoute
        AppTab.RESTAURANT -> RestaurantRoute
    }

/** A aba da tela aberta. O formulário não tem barra, então fica sem aba. */
private fun NavDestination.tab(): AppTab? = AppTab.entries.find { hasRoute(it.route::class) } ?: when {
    hasRoute<ProfileRoute>() -> AppTab.HOME

    hasRoute<SubjectRoute>() -> AppTab.GRADES

    hasRoute<DoneActivitiesRoute>() || hasRoute<DeletedActivitiesRoute>() || hasRoute<SubjectMaterialsRoute>() ->
        AppTab.ACTIVITIES

    else -> null
}

/** O que o aluno escolheu em Meu perfil. */
data class AppSettings(
    val theme: ThemeChoice = ThemeChoice.SYSTEM,
    val notifications: Set<NotificationKind> = emptySet()
)

/** O que as telas pedem pro resto do app. */
class StudentActions(
    val onRefresh: () -> Unit,
    /** Um dia da semana que apareceu na tela do RU. */
    val onShowMenuWeek: (LocalDate) -> Unit,
    val onTheme: (ThemeChoice) -> Unit,
    val onSetNotification: (NotificationKind, Boolean) -> Unit,
    val onSignOut: () -> Unit,
    val onSetAbsence: (enrollmentId: String, day: LocalDate, isAbsent: Boolean) -> Unit,
    /** Sem original, é uma atividade nova. */
    val onSaveActivity: (original: Activity?, edited: Activity) -> Unit,
    val onSetActivityDeleted: (activity: Activity, isDeleted: Boolean) -> Unit,
    val onSetHandedIn: (activity: Activity, isHandedIn: Boolean) -> Unit,
    val onResolveChangedDue: (activity: Activity, useNewDue: Boolean) -> Unit
)

/** As telas de quem entrou, com a barra de baixo nas abas. [target] é o que um aviso tocado pediu pra abrir. */
@Composable
fun StudentApp(
    student: StudentData,
    update: UpdateState,
    settings: AppSettings,
    actions: StudentActions,
    target: NotificationTarget? = null,
    onTargetOpened: () -> Unit = {}
) {
    val navController = rememberNavController()
    val now by rememberNow()
    val currentEntry by navController.currentBackStackEntryAsState()
    val currentTab = currentEntry?.destination?.tab()
    val open = { route: Any -> navController.navigate(route) { launchSingleTop = true } }
    val goBack: () -> Unit = { navController.popBackStack() }
    val openUrl = rememberOpenUrl()
    // Nulo é hoje. Se o dia virar com o app aberto, volta pra hoje.
    var scheduleDay by rememberSaveable(now.toLocalDate()) { mutableStateOf<LocalDate?>(null) }
    // Nulos são a próxima refeição.
    var menuDay by rememberSaveable(now.toLocalDate()) { mutableStateOf<LocalDate?>(null) }
    var menuKind by rememberSaveable(now.toLocalDate()) { mutableStateOf<MealKind?>(null) }
    val openTab = { tab: AppTab ->
        if (tab == AppTab.SCHEDULE) scheduleDay = null
        if (tab == AppTab.RESTAURANT) {
            menuDay = null
            menuKind = null
        }
        navController.openTab(tab, currentTab)
    }

    var isMarkingAbsence by rememberSaveable { mutableStateOf(false) }
    var absenceSubjectId by rememberSaveable { mutableStateOf<String?>(null) }
    val openAbsences = { enrollmentId: String? ->
        absenceSubjectId = enrollmentId
        isMarkingAbsence = true
    }
    val notices = remember { SnackbarHostState() }
    val showUndo = rememberShowUndo(notices)
    val resources = LocalResources.current
    val setAbsence = { enrollmentId: String, day: LocalDate, isAbsent: Boolean ->
        actions.onSetAbsence(enrollmentId, day, isAbsent)
        val message = if (isAbsent) R.string.absence_marked else R.string.absence_unmarked
        showUndo(resources.getString(message, day.asDayMonth())) { actions.onSetAbsence(enrollmentId, day, !isAbsent) }
    }

    val markAbsences = { days: Map<String, LocalDate> ->
        val single = days.entries.singleOrNull()
        if (single != null) {
            setAbsence(single.key, single.value, true)
        } else {
            days.forEach { (id, day) -> actions.onSetAbsence(id, day, true) }
            showUndo(resources.getQuantityString(R.plurals.absences_marked, days.size, days.size)) {
                days.forEach { (id, day) -> actions.onSetAbsence(id, day, false) }
            }
        }
    }

    var openActivityId by rememberSaveable { mutableStateOf<String?>(null) }
    val openActivity = { activity: Activity ->
        // Sem data, o que falta é pôr a data, então vai direto.
        val isWaitingForDate =
            activity.due == null && !activity.isGraded && !activity.isHandedIn && activity.changedDue == null
        if (isWaitingForDate) open(ActivityFormRoute(activity.id)) else openActivityId = activity.id
    }
    val setActivityDeleted = { activity: Activity, isDeleted: Boolean ->
        actions.onSetActivityDeleted(activity, isDeleted)
        val message = if (isDeleted) R.string.activity_was_deleted else R.string.activity_was_restored
        showUndo(resources.getString(message, activity.title)) { actions.onSetActivityDeleted(activity, !isDeleted) }
    }

    val setHandedIn = { activity: Activity, isHandedIn: Boolean ->
        actions.onSetHandedIn(activity, isHandedIn)
        val message = if (isHandedIn) R.string.handed_in_marked else R.string.handed_in_unmarked
        showUndo(resources.getString(message)) { actions.onSetHandedIn(activity, !isHandedIn) }
    }

    val isBarHidden = currentEntry != null && currentTab == null
    ScreenWithBar(isBarHidden, bar = { BottomBar(currentTab, isBarHidden, openTab) }) {
        NavHost(
            navController,
            startDestination = HomeRoute,
            modifier = Modifier.fillMaxSize(),
            enterTransition = { if (targetState.isForm()) AppMotion.rise() else enterScreen(isBack = false) },
            exitTransition = { if (targetState.isForm()) AppMotion.fadeOut() else leaveScreen(isBack = false) },
            popEnterTransition = { if (initialState.isForm()) AppMotion.fadeIn() else enterScreen(isBack = true) },
            popExitTransition = { if (initialState.isForm()) AppMotion.sink() else leaveScreen(isBack = true) }
        ) {
            composable<HomeRoute> {
                val homeActions = HomeActions(
                    onRefresh = actions.onRefresh,
                    onSchedule = { day ->
                        openTab(AppTab.SCHEDULE)
                        scheduleDay = day.takeIf { it != now.toLocalDate() }
                    },
                    onActivities = { openTab(AppTab.ACTIVITIES) },
                    onActivity = openActivity,
                    onRestaurant = { openTab(AppTab.RESTAURANT) },
                    onMarkAbsence = { openAbsences(null) },
                    onAddActivity = { open(ActivityFormRoute()) },
                    onProfile = { open(ProfileRoute) }
                )
                HomeScreen(student, update, now, homeActions)
            }
            composable<RestaurantRoute> {
                val restaurantActions = RestaurantActions(
                    onRefresh = actions.onRefresh,
                    onDay = { menuDay = it },
                    onMeal = { menuKind = it },
                    onShowWeek = actions.onShowMenuWeek,
                    onBuyCredits = { openUrl(SigClient.RESTAURANT_URL) }
                )
                RestaurantScreen(student, update, now, menuDay, menuKind, restaurantActions)
            }
            composable<AbsencesRoute> {
                val absencesActions = AbsencesActions(
                    onRefresh = actions.onRefresh,
                    onMark = { openAbsences(null) },
                    onUnmark = { id, day -> setAbsence(id, day, false) }
                )
                val hasNotice = notices.currentSnackbarData != null
                AbsencesScreen(student, update, now.toLocalDate(), absencesActions, hasNotice)
            }
            composable<GradesRoute> {
                GradesScreen(student, update, now.toLocalDate(), actions.onRefresh, { open(SubjectRoute(it)) })
            }
            composable<ScheduleRoute> {
                ScheduleScreen(student, update, now, scheduleDay, { scheduleDay = it }, actions.onRefresh)
            }
            composable<ActivitiesRoute> {
                val activitiesActions = ActivitiesActions(
                    onRefresh = actions.onRefresh,
                    onOpen = openActivity,
                    onAdd = { open(ActivityFormRoute()) },
                    onDone = { open(DoneActivitiesRoute) },
                    onDeleted = { open(DeletedActivitiesRoute) },
                    onSubjectMaterials = { open(SubjectMaterialsRoute(it)) },
                    onOpenUrl = openUrl
                )
                val hasNotice = notices.currentSnackbarData != null
                ActivitiesScreen(student, update, now, activitiesActions, hasNotice)
            }
            composable<ProfileRoute> {
                ProfileScreen(
                    student,
                    update,
                    now.toLocalDate(),
                    settings,
                    ProfileActions(
                        onBack = goBack,
                        onRefresh = actions.onRefresh,
                        onTheme = actions.onTheme,
                        onSetNotification = actions.onSetNotification,
                        onSignOut = actions.onSignOut
                    )
                )
            }
            composable<DoneActivitiesRoute> { DoneActivitiesScreen(student, now, goBack, openActivity) }
            composable<DeletedActivitiesRoute> {
                DeletedActivitiesScreen(student, goBack, onRestore = { setActivityDeleted(it, false) })
            }
            composable<SubjectMaterialsRoute> { entry ->
                val code = entry.toRoute<SubjectMaterialsRoute>().subjectCode
                SubjectMaterialsScreen(student, code, now.toLocalDate(), goBack, openUrl)
            }
            composable<ActivityFormRoute> { entry ->
                val id = entry.toRoute<ActivityFormRoute>().activityId
                val activity = student.activities.active.find { it.id == id }
                // Se a atividade sumir com o formulário aberto, não há mais o que editar.
                if (id != null && activity == null) return@composable
                ActivityFormScreen(
                    activity,
                    student.subjects,
                    now.toLocalDate(),
                    onSave = { edited ->
                        // Salvar sem mudar nada não conta como edição.
                        if (edited != activity) actions.onSaveActivity(activity, edited)
                        goBack()
                    },
                    onBack = goBack,
                    // As com data apagam pela folha de detalhes, que as sem data não abrem.
                    onDelete = if (activity == null || activity.due != null) {
                        null
                    } else {
                        {
                            goBack()
                            setActivityDeleted(activity, true)
                        }
                    }
                )
            }
            composable<SubjectRoute> { entry ->
                val id = entry.toRoute<SubjectRoute>().enrollmentId
                // Se a matéria sair do SIG com a tela aberta, não há mais o que mostrar.
                val subject = student.subjects.find { it.enrollmentId == id } ?: return@composable
                val subjectActions = SubjectActions(
                    onBack = goBack,
                    onMaterials = { open(SubjectMaterialsRoute(subject.code)) },
                    onMarkAbsence = { openAbsences(id) },
                    onUnmarkAbsence = { day -> setAbsence(id, day, false) }
                )
                SubjectScreen(student, subject, now, subjectActions)
            }
        }
        SnackbarHost(notices, Modifier.align(Alignment.BottomCenter).widthIn(max = 600.dp).padding(16.dp)) {
            Notice(it.visuals.message, it.visuals.actionLabel.orEmpty(), it::performAction, NoticeKind.DONE)
        }
    }

    LaunchedEffect(target) {
        when (target) {
            null -> return@LaunchedEffect

            NotificationTarget.Activities -> openTab(AppTab.ACTIVITIES)

            is NotificationTarget.Menu -> {
                openTab(AppTab.RESTAURANT)
                menuDay = target.date
                menuKind = target.kind
            }

            is NotificationTarget.SubjectGrades -> {
                openTab(AppTab.GRADES)
                open(SubjectRoute(target.enrollmentId))
            }
        }
        onTargetOpened()
    }

    if (isMarkingAbsence) {
        MarkAbsenceSheet(
            student,
            now.toLocalDate(),
            absenceSubjectId,
            onMark = markAbsences,
            onDismiss = { isMarkingAbsence = false }
        )
    }
    student.activities.active.find { it.id == openActivityId }?.let { activity ->
        val sheetActions = ActivitySheetActions(
            onEdit = { open(ActivityFormRoute(activity.id)) },
            onDelete = { setActivityDeleted(activity, true) },
            onSetHandedIn = { setHandedIn(activity, it) },
            onResolveChangedDue = { useNewDue -> actions.onResolveChangedDue(activity, useNewDue) },
            onOpenUrl = openUrl
        )
        ActivitySheet(activity, student.subjectNameOf(activity), now, sheetActions, { openActivityId = null })
    }
}

private typealias ScreenChange = AnimatedContentTransitionScope<NavBackStackEntry>

private fun NavBackStackEntry.isForm() = destination.hasRoute<ActivityFormRoute>()

/** Entre abas, segue a ordem da barra. Dentro da mesma aba, abrir vem da direita e voltar, da esquerda. */
private fun ScreenChange.direction(isBack: Boolean): Int {
    val from = initialState.destination.tab()
    val to = targetState.destination.tab()
    return if (from != null && to != null && from != to) {
        to.compareTo(from).sign
    } else if (isBack) {
        -1
    } else {
        1
    }
}

private fun ScreenChange.enterScreen(isBack: Boolean) = AppMotion.enterFrom(direction(isBack))

private fun ScreenChange.leaveScreen(isBack: Boolean) = AppMotion.leaveTo(direction(isBack))

/**
 * A tela em cima e a barra embaixo. Enquanto a barra sobe ou desce, a tela já fica com o tamanho final, em
 * vez de ser medida de novo a cada quadro.
 */
@Composable
private fun ScreenWithBar(isBarHidden: Boolean, bar: @Composable () -> Unit, screen: @Composable BoxScope.() -> Unit) =
    Layout(
        content = {
            Box(content = screen)
            Box { bar() }
        },
        Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
    ) { (screenArea, barArea), constraints ->
        val barBox = barArea.measure(constraints.copy(minWidth = 0, minHeight = 0))
        val height = constraints.maxHeight - if (isBarHidden) 0 else barBox.height
        val screenBox = screenArea.measure(Constraints.fixed(constraints.maxWidth, height))
        layout(constraints.maxWidth, constraints.maxHeight) {
            screenBox.place(0, 0)
            barBox.place(0, constraints.maxHeight - barBox.height)
        }
    }

/** Desce quando o formulário abre. Enquanto desce, continua com a última aba marcada. */
@Composable
private fun BottomBar(currentTab: AppTab?, isHidden: Boolean, onSelect: (AppTab) -> Unit) {
    var lastTab by rememberSaveable { mutableStateOf(AppTab.HOME) }
    val shownTab = currentTab ?: lastTab
    SideEffect { lastTab = shownTab }
    AnimatedVisibility(
        !isHidden,
        enter = slideInVertically(tween(AppMotion.SCREEN_MILLIS, 0, AppMotion.enter)) { it },
        exit = slideOutVertically(tween(AppMotion.SCREEN_MILLIS, 0, AppMotion.enter)) { it }
    ) {
        AppNavigationBar(shownTab, onSelect)
    }
}

/** Mostra um aviso com "Desfazer". Um aviso novo toma o lugar do anterior. */
@Composable
private fun rememberShowUndo(notices: SnackbarHostState): (message: String, onUndo: () -> Unit) -> Unit {
    val scope = rememberCoroutineScope()
    val undo = stringResource(R.string.undo)
    return remember(notices, undo) {
        { message, onUndo ->
            notices.currentSnackbarData?.dismiss()
            scope.launch {
                val answer = notices.showSnackbar(message, undo, duration = SnackbarDuration.Long)
                if (answer == SnackbarResult.ActionPerformed) onUndo()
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
