package io.github.fernandoscarabeli.uflamobile.ui

import androidx.annotation.StringRes
import io.github.fernandoscarabeli.uflamobile.R
import io.github.fernandoscarabeli.uflamobile.data.SourceError

/** Sem internet, os dois sites falham juntos, e um aviso só basta. */
fun updateProblems(sig: SourceError?, moodle: SourceError?): List<Int> =
    if (sig == SourceError.OFFLINE && moodle == SourceError.OFFLINE) {
        listOf(R.string.both_offline)
    } else {
        listOfNotNull(sigProblem(sig), moodleProblem(moodle))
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
