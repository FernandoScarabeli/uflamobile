package io.github.fernandoscarabeli.uflamobile.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.fernandoscarabeli.uflamobile.data.RefreshResult
import io.github.fernandoscarabeli.uflamobile.data.SourceError
import io.github.fernandoscarabeli.uflamobile.data.StudentData
import io.github.fernandoscarabeli.uflamobile.data.StudentEditor
import io.github.fernandoscarabeli.uflamobile.domain.Activity
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface Session {
    /** Só até o aparelho ler os dados salvos. */
    data object Loading : Session
    data object SignedOut : Session
    data class SignedIn(val student: StudentData) : Session
}

/** Como foi a última atualização. Cada parte falha separada. */
data class UpdateState(
    val isUpdating: Boolean = false,
    val sigError: SourceError? = null,
    val moodleError: SourceError? = null,
    val restaurantError: SourceError? = null
)

/** Quem entrou e a atualização dos dados, pra todas as telas. */
class StudentViewModel(
    student: Flow<StudentData?>,
    private val download: suspend () -> RefreshResult,
    private val downloadMenus: suspend (LocalDate) -> SourceError?,
    private val eraseSession: suspend () -> Unit,
    private val editor: StudentEditor,
    private val clock: Clock = Clock.systemDefaultZone()
) : ViewModel() {
    val session: StateFlow<Session> = student
        .map { if (it == null) Session.SignedOut else Session.SignedIn(it) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, Session.Loading)

    private val _update = MutableStateFlow(UpdateState())
    val update: StateFlow<UpdateState> = _update.asStateFlow()

    private var refreshJob: Job? = null
    private var menuJob: Job? = null
    private var lastRefresh = Instant.MIN

    init {
        viewModelScope.launch {
            session.filter { it != Session.Loading }.distinctUntilChangedBy { it.username }.collect {
                refreshJob?.cancel()
                menuJob?.cancel()
                _update.value = UpdateState()
                // O Android fecha o app em segundo plano. Ao reabrir logo depois, o que está salvo ainda serve.
                lastRefresh = (it as? Session.SignedIn)?.student?.updatedAt ?: Instant.MIN
                refreshIfStale()
            }
        }
    }

    fun refresh() {
        if (refreshJob?.isActive == true) return
        lastRefresh = clock.instant()
        _update.value = UpdateState(isUpdating = true)
        refreshJob = viewModelScope.launch {
            val result = download()
            _update.value = UpdateState(false, result.sigError, result.moodleError, result.restaurantError)
        }
    }

    /** Baixa o cardápio da semana de [day]. Se o aluno passar pra outra antes, só a última vale. */
    fun loadMenus(day: LocalDate) {
        menuJob?.cancel()
        _update.update { it.copy(restaurantError = null) }
        menuJob = viewModelScope.launch {
            val error = downloadMenus(day)
            _update.update { it.copy(restaurantError = error) }
        }
    }

    /** O app pode ficar dias aberto em segundo plano. */
    fun refreshIfStale() {
        val now = clock.instant()
        // Data no futuro é relógio que foi acertado, então também não vale.
        val isFresh = lastRefresh <= now && now < lastRefresh + STALE_AFTER
        if (session.value is Session.SignedIn && !isFresh) refresh()
    }

    private val Session.username get() = (this as? Session.SignedIn)?.student?.username

    /** A hora do site mais desatualizado. Nulo se algum nunca atualizou. */
    private val StudentData.updatedAt: Instant?
        get() = sigUpdatedAt?.let { sig -> moodleUpdatedAt?.let { minOf(sig, it) } }

    /** Marca ou desmarca a falta de um dia. */
    fun setAbsence(enrollmentId: String, day: LocalDate, isAbsent: Boolean) {
        viewModelScope.launch { editor.setAbsence(enrollmentId, day, isAbsent) }
    }

    /** Guarda [edited]. Sem [original], é uma atividade nova. */
    fun saveActivity(original: Activity?, edited: Activity) {
        viewModelScope.launch {
            if (original == null) editor.createActivity(edited) else editor.editActivity(original, edited)
        }
    }

    fun setActivityDeleted(activity: Activity, isDeleted: Boolean) {
        viewModelScope.launch {
            if (isDeleted) editor.deleteActivity(activity) else editor.restoreActivity(activity.id)
        }
    }

    fun setHandedIn(activity: Activity, isHandedIn: Boolean) {
        viewModelScope.launch { editor.setHandedIn(activity.id, isHandedIn) }
    }

    fun resolveChangedDue(activity: Activity, useNewDue: Boolean) {
        viewModelScope.launch { editor.resolveChangedDue(activity, useNewDue) }
    }

    fun signOut() {
        viewModelScope.launch { eraseSession() }
    }

    private companion object {
        val STALE_AFTER: Duration = Duration.ofMinutes(15)
    }
}
