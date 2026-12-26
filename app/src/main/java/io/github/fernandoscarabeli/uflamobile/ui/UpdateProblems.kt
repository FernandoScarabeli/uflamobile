package io.github.fernandoscarabeli.uflamobile.ui

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.fernandoscarabeli.uflamobile.R
import io.github.fernandoscarabeli.uflamobile.data.SourceError
import io.github.fernandoscarabeli.uflamobile.data.StudentData
import io.github.fernandoscarabeli.uflamobile.ui.components.RefreshState
import java.time.Instant
import java.time.LocalDate

/** Sem internet, os dois sites falham juntos, e um aviso só basta. */
fun updateProblems(sig: SourceError?, moodle: SourceError?): List<Int> =
    if (sig == SourceError.OFFLINE && moodle == SourceError.OFFLINE) {
        listOf(R.string.both_offline)
    } else {
        listOfNotNull(sigProblem(sig), moodleProblem(moodle))
    }

/** Situação dos dados do SIG numa linha, pras telas que só usam eles. Nulo se não há o que dizer. */
@Composable
fun UpdateState.sigStatus(updatedAt: Instant?, today: LocalDate): RefreshState? {
    val problem = sigProblem(sigError)
    return when {
        isUpdating -> RefreshState.Updating
        problem != null -> RefreshState.Failed(stringResource(problem))
        updatedAt != null -> RefreshState.Updated(updatedAt.toLocal().asUpdateTime(today))
        else -> null
    }
}

/** Como [sigStatus], pras telas que usam os dois sites. A hora é a do mais desatualizado. */
@Composable
fun UpdateState.bothStatus(student: StudentData, today: LocalDate): RefreshState? {
    val problems = updateProblems(sigError, moodleError)
    val updatedAt = listOfNotNull(student.sigUpdatedAt, student.moodleUpdatedAt).minOrNull()
    return when {
        isUpdating -> RefreshState.Updating
        problems.isNotEmpty() -> RefreshState.Failed(problems.map { stringResource(it) }.joinToString(" · "))
        updatedAt != null -> RefreshState.Updated(updatedAt.toLocal().asUpdateTime(today))
        else -> null
    }
}

@StringRes
private fun sigProblem(error: SourceError?): Int? = when (error) {
    // Senha recusada pelo SIG leva pro Login, onde aparece "Sessão expirada".
    null, SourceError.REJECTED -> null

    SourceError.OFFLINE -> R.string.sig_offline

    SourceError.UNAVAILABLE, SourceError.SESSION_EXPIRED -> R.string.sig_unavailable

    SourceError.UNREADABLE -> R.string.sig_unreadable
}

@StringRes
private fun moodleProblem(error: SourceError?): Int? = when (error) {
    null -> null
    SourceError.OFFLINE -> R.string.moodle_offline
    SourceError.UNAVAILABLE, SourceError.SESSION_EXPIRED -> R.string.moodle_unavailable
    SourceError.REJECTED -> R.string.moodle_rejected
    SourceError.UNREADABLE -> R.string.moodle_unreadable
}
