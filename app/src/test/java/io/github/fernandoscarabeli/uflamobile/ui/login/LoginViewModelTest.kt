package io.github.fernandoscarabeli.uflamobile.ui.login

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import io.github.fernandoscarabeli.uflamobile.data.SourceError
import java.security.KeyStoreException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LoginViewModelTest {
    private val expired = MutableStateFlow<String?>(null)
    private val attempts = mutableListOf<Pair<String, String>>()
    private var answer: suspend () -> SourceError? = { null }

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun newViewModel() = LoginViewModel(expired) { username, password ->
        attempts += username to password
        answer()
    }

    private fun LoginViewModel.fill() {
        username.setTextAndPlaceCursorAtEnd("ana.exemplo")
        password.setTextAndPlaceCursorAtEnd("senha fictícia")
    }

    @Test
    fun `does not call SIG until both fields are filled`() {
        val viewModel = newViewModel()

        viewModel.enter()
        viewModel.username.setTextAndPlaceCursorAtEnd("ana.exemplo")
        viewModel.enter()

        assertTrue(attempts.isEmpty())
    }

    @Test
    fun `two taps make a single attempt`() {
        val response = CompletableDeferred<SourceError?>()
        answer = { response.await() }
        val viewModel = newViewModel().apply { fill() }

        viewModel.enter()
        assertTrue(viewModel.state.value.isSigningIn)
        viewModel.enter()
        response.complete(null)

        assertEquals(listOf("ana.exemplo" to "senha fictícia"), attempts)
        assertFalse(viewModel.state.value.isSigningIn)
    }

    @Test
    fun `each failure shows its own problem and keeps what was typed`() {
        val viewModel = newViewModel().apply { fill() }
        val expectedProblems = mapOf(
            SourceError.REJECTED to LoginProblem.REJECTED,
            SourceError.OFFLINE to LoginProblem.OFFLINE,
            SourceError.UNAVAILABLE to LoginProblem.UNAVAILABLE,
            SourceError.UNREADABLE to LoginProblem.UNAVAILABLE,
            SourceError.SESSION_EXPIRED to LoginProblem.UNAVAILABLE
        )

        for ((error, problem) in expectedProblems) {
            answer = { error }
            viewModel.enter()
            assertEquals(LoginState(problem = problem), viewModel.state.value)
        }

        assertEquals("senha fictícia", viewModel.password.text.toString())
    }

    @Test
    fun `device that cannot encrypt the password does not crash the app`() {
        answer = { throw KeyStoreException() }
        val viewModel = newViewModel().apply { fill() }

        viewModel.enter()

        assertEquals(LoginState(problem = LoginProblem.NOT_SAVED), viewModel.state.value)
    }

    @Test
    fun `password leaves the memory after signing in`() {
        val viewModel = newViewModel().apply { fill() }

        viewModel.enter()

        assertEquals("", viewModel.password.text.toString())
        assertEquals("", viewModel.username.text.toString())
    }

    @Test
    fun `expired session brings the username back`() {
        val viewModel = newViewModel()

        expired.value = "ana.exemplo"
        assertEquals("ana.exemplo", viewModel.username.text.toString())
        assertTrue(viewModel.state.value.isSessionExpired)

        expired.value = null
        assertFalse(viewModel.state.value.isSessionExpired)
    }
}
