package io.github.fernandoscarabeli.uflamobile

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.SoundEffectOnInteraction
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.fernandoscarabeli.uflamobile.data.local.ThemeChoice
import io.github.fernandoscarabeli.uflamobile.notifications.BackgroundJob
import io.github.fernandoscarabeli.uflamobile.notifications.NotificationTarget
import io.github.fernandoscarabeli.uflamobile.notifications.notificationTarget
import io.github.fernandoscarabeli.uflamobile.ui.AppSettings
import io.github.fernandoscarabeli.uflamobile.ui.Session
import io.github.fernandoscarabeli.uflamobile.ui.StudentActions
import io.github.fernandoscarabeli.uflamobile.ui.StudentApp
import io.github.fernandoscarabeli.uflamobile.ui.StudentViewModel
import io.github.fernandoscarabeli.uflamobile.ui.login.LoginScreen
import io.github.fernandoscarabeli.uflamobile.ui.login.LoginViewModel
import io.github.fernandoscarabeli.uflamobile.ui.rememberNotificationAccess
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppMotion
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppTheme
import io.github.fernandoscarabeli.uflamobile.widget.ClassWidget
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    /** O que o aviso tocado pediu pra abrir. */
    private var target by mutableStateOf<NotificationTarget?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        // Ao recriar a tela, o intent é o mesmo e já foi atendido.
        if (savedInstanceState == null) target = intent.notificationTarget()
        val app = application as UflaMobileApp
        val repository = app.repository
        // As aulas só mudam com o app aberto: ao atualizar, entrar ou sair.
        lifecycleScope.launch {
            repository.student.map {
                it?.classes
            }.distinctUntilChanged().collect { ClassWidget.requestUpdate(applicationContext) }
        }
        val theme = app.theme
        setContent {
            val choice by theme.choice.collectAsStateWithLifecycle()
            val isDark = when (choice) {
                ThemeChoice.SYSTEM -> isSystemInDarkTheme()
                ThemeChoice.LIGHT -> false
                ThemeChoice.DARK -> true
            }
            // Vem antes do conteúdo, porque o Login troca a cor dos ícones do topo.
            DisposableEffect(isDark) {
                val style = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { isDark }
                enableEdgeToEdge(style, style)
                onDispose {}
            }
            // O toque já mostra que funcionou, então o clique do Android só faz barulho.
            SoundEffectOnInteraction(enabled = false) {
                AppTheme(isDark) { App(app, choice, target, onTargetOpened = { target = null }) }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        target = intent.notificationTarget()
    }
}

@Composable
private fun App(app: UflaMobileApp, theme: ThemeChoice, target: NotificationTarget?, onTargetOpened: () -> Unit) {
    val repository = app.repository
    val viewModel = viewModel {
        StudentViewModel(
            repository.student,
            repository::refresh,
            repository::refreshMenus,
            repository::signOut,
            repository
        )
    }
    val session by viewModel.session.collectAsStateWithLifecycle()
    val update by viewModel.update.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_START) { viewModel.refreshIfStale() }

    val hasData = (session as? Session.SignedIn)?.student?.sigUpdatedAt != null
    val notifications = rememberNotificationAccess(app.notificationSettings, hasData)
    val isSignedIn = session is Session.SignedIn
    LaunchedEffect(session == Session.Loading, isSignedIn, notifications.enabled) {
        if (session == Session.Loading) return@LaunchedEffect
        BackgroundJob.sync(app, if (isSignedIn) notifications.enabled else emptySet())
        if (!isSignedIn) app.notifier.clear()
    }

    Surface(Modifier.fillMaxSize(), color = AppTheme.colors.background) {
        AnimatedContent(
            session,
            // Ao abrir o app não há de onde vir, então a primeira tela já aparece pronta.
            transitionSpec = {
                if (initialState == Session.Loading) {
                    EnterTransition.None togetherWith ExitTransition.None
                } else {
                    AppMotion.fadeIn() togetherWith AppMotion.fadeOut()
                }
            },
            // Dados novos não trocam de tela.
            contentKey = { it::class },
            label = "session"
        ) { current ->
            when (current) {
                Session.Loading -> Unit

                Session.SignedOut -> LoginScreen(
                    viewModel {
                        LoginViewModel(repository.expiredUsername, repository::signIn)
                    }
                )

                is Session.SignedIn -> StudentApp(
                    current.student,
                    update,
                    AppSettings(theme, notifications.enabled),
                    StudentActions(
                        onRefresh = viewModel::refresh,
                        onShowMenuWeek = viewModel::loadMenus,
                        onTheme = app.theme::choose,
                        onSetNotification = notifications.onSet,
                        onSignOut = viewModel::signOut,
                        onSetAbsence = viewModel::setAbsence,
                        onSaveActivity = viewModel::saveActivity,
                        onSetActivityDeleted = viewModel::setActivityDeleted,
                        onSetHandedIn = viewModel::setHandedIn,
                        onResolveChangedDue = viewModel::resolveChangedDue
                    ),
                    target,
                    onTargetOpened
                )
            }
        }
    }
}
