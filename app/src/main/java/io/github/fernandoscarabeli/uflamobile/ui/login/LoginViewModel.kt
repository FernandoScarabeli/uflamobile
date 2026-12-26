package io.github.fernandoscarabeli.uflamobile.ui.login

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.fernandoscarabeli.uflamobile.data.SourceError
import java.security.GeneralSecurityException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class LoginProblem {
    REJECTED,
    OFFLINE,
    UNAVAILABLE,

    /** O aparelho não conseguiu cifrar a senha. */
    NOT_SAVED
}

data class LoginState(
    val isSigningIn: Boolean = false,
    val isSessionExpired: Boolean = false,
    val problem: LoginProblem? = null
)

class LoginViewModel(
    expiredUsername: Flow<String?>,
    private val signIn: suspend (username: String, password: String) -> SourceError?
) : ViewModel() {
    val username = TextFieldState()

    /** Fica só na memória. Um estado salvo pelo Android iria pro disco sem cifra. */
    val password = TextFieldState()

    private val _state = MutableStateFlow(LoginState())
    val state: StateFlow<LoginState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            expiredUsername.collect { expired ->
                if (expired != null) username.setTextAndPlaceCursorAtEnd(expired)
                _state.update { it.copy(isSessionExpired = expired != null) }
            }
        }
    }

    fun enter() {
        if (_state.value.isSigningIn || username.text.isBlank() || password.text.isEmpty()) return
        _state.update { it.copy(isSigningIn = true, problem = null) }
        viewModelScope.launch {
            val problem = try {
                signIn(username.text.toString(), password.text.toString())?.toProblem()
            } catch (_: GeneralSecurityException) {
                LoginProblem.NOT_SAVED
            }
            if (problem == null) {
                username.clearText()
                password.clearText()
            }
            _state.update { it.copy(isSigningIn = false, problem = problem) }
        }
    }

    private fun SourceError.toProblem() = when (this) {
        SourceError.REJECTED -> LoginProblem.REJECTED
        SourceError.OFFLINE -> LoginProblem.OFFLINE
        SourceError.UNAVAILABLE, SourceError.SESSION_EXPIRED, SourceError.UNREADABLE -> LoginProblem.UNAVAILABLE
    }
}
