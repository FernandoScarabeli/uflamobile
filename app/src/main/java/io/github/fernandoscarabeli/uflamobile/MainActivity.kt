package io.github.fernandoscarabeli.uflamobile

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.fernandoscarabeli.uflamobile.data.StudentRepository
import io.github.fernandoscarabeli.uflamobile.ui.login.LoginScreen
import io.github.fernandoscarabeli.uflamobile.ui.login.LoginViewModel
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppTheme
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppType
import kotlinx.coroutines.flow.map

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val repository = (application as UflaMobileApp).repository
        setContent { AppTheme { App(repository) } }
    }
}

@Composable
private fun App(repository: StudentRepository) {
    // Nulo só até o aparelho ler os dados salvos.
    val isSignedIn by remember { repository.student.map { it != null } }.collectAsStateWithLifecycle(null)
    Surface(Modifier.fillMaxSize(), color = AppTheme.colors.background) {
        when (isSignedIn) {
            null -> Unit

            false -> LoginScreen(viewModel { LoginViewModel(repository.expiredUsername, repository::signIn) })

            true -> Box(contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.app_name), style = AppType.titleLarge)
            }
        }
    }
}
