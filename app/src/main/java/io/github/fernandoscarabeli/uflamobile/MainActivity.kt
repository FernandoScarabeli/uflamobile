package io.github.fernandoscarabeli.uflamobile

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.fernandoscarabeli.uflamobile.data.StudentRepository
import io.github.fernandoscarabeli.uflamobile.ui.Session
import io.github.fernandoscarabeli.uflamobile.ui.StudentActions
import io.github.fernandoscarabeli.uflamobile.ui.StudentApp
import io.github.fernandoscarabeli.uflamobile.ui.StudentViewModel
import io.github.fernandoscarabeli.uflamobile.ui.login.LoginScreen
import io.github.fernandoscarabeli.uflamobile.ui.login.LoginViewModel
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppMotion
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppTheme
import io.github.fernandoscarabeli.uflamobile.widget.ClassWidget
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val repository = (application as UflaMobileApp).repository
        // As aulas só mudam com o app aberto: ao atualizar, entrar ou sair.
        lifecycleScope.launch {
            repository.student.map {
                it?.classes
            }.distinctUntilChanged().collect { ClassWidget.requestUpdate(applicationContext) }
        }
        setContent { AppTheme { App(repository) } }
    }
}

@Composable
private fun App(repository: StudentRepository) {
    val viewModel = viewModel {
        StudentViewModel(repository.student, repository::refresh, repository::signOut, repository)
    }
    val session by viewModel.session.collectAsStateWithLifecycle()
    val update by viewModel.update.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_START) { viewModel.refreshIfStale() }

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
                    StudentActions(
                        onRefresh = viewModel::refresh,
                        onSignOut = viewModel::signOut,
                        onSetAbsence = viewModel::setAbsence,
                        onSaveActivity = viewModel::saveActivity,
                        onSetActivityDeleted = viewModel::setActivityDeleted,
                        onSetHandedIn = viewModel::setHandedIn,
                        onResolveChangedDue = viewModel::resolveChangedDue
                    )
                )
            }
        }
    }
}
