package io.github.fernandoscarabeli.uflamobile.ui.home

import io.github.fernandoscarabeli.uflamobile.data.StudentData
import io.github.fernandoscarabeli.uflamobile.domain.Activity
import io.github.fernandoscarabeli.uflamobile.domain.GradeStanding
import io.github.fernandoscarabeli.uflamobile.domain.Subject
import io.github.fernandoscarabeli.uflamobile.domain.UpcomingClass
import io.github.fernandoscarabeli.uflamobile.domain.currentOrNext
import io.github.fernandoscarabeli.uflamobile.domain.gradeStanding
import io.github.fernandoscarabeli.uflamobile.ui.capitalized
import java.time.LocalDateTime

private const val MAX_ROWS = 3

data class HomeSummary(
    val nextClass: UpcomingClass?,
    /** Matérias com nota lançada que ainda não passaram. */
    val openSubjects: List<Pair<Subject, GradeStanding>>,
    val hasMoreOpenSubjects: Boolean,
    val activities: List<Activity>
)

fun StudentData.homeSummary(now: LocalDateTime): HomeSummary {
    val open = subjects.map { it to it.gradeStanding() }
        .filter { (_, standing) -> standing is GradeStanding.InProgress || standing is GradeStanding.OutOfReach }
        .sortedByDescending { (_, standing) ->
            (standing as? GradeStanding.InProgress)?.neededGrade ?: Double.MAX_VALUE
        }
    return HomeSummary(
        nextClass = classes.currentOrNext(now),
        openSubjects = open.take(MAX_ROWS),
        hasMoreOpenSubjects = open.size > MAX_ROWS,
        activities = activities.active.filter { it.isAhead(now) }.take(MAX_ROWS)
    )
}

/** Sem hora, vale até o fim do dia. */
private fun Activity.isAhead(now: LocalDateTime): Boolean {
    val due = due ?: return false
    return due.date > now.toLocalDate() ||
        (due.date == now.toLocalDate() && (due.time == null || due.time >= now.toLocalTime()))
}

/** "ana.exemplo" vira "Ana". Nulo se o usuário não começar com um nome. */
fun firstNameOf(username: String): String? =
    username.substringBefore('.').takeIf { name -> name.length > 1 && name.all(Char::isLetter) }?.capitalized()
