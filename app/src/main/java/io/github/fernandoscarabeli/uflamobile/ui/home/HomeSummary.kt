package io.github.fernandoscarabeli.uflamobile.ui.home

import io.github.fernandoscarabeli.uflamobile.data.StudentData
import io.github.fernandoscarabeli.uflamobile.domain.Activity
import io.github.fernandoscarabeli.uflamobile.domain.ActivityStage
import io.github.fernandoscarabeli.uflamobile.domain.GradeGroup
import io.github.fernandoscarabeli.uflamobile.domain.GradeStanding
import io.github.fernandoscarabeli.uflamobile.domain.Subject
import io.github.fernandoscarabeli.uflamobile.domain.UpcomingClass
import io.github.fernandoscarabeli.uflamobile.domain.currentOrNext
import io.github.fernandoscarabeli.uflamobile.domain.inGroup
import io.github.fernandoscarabeli.uflamobile.domain.stageAt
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
    val open = subjects.inGroup(GradeGroup.OPEN)
    return HomeSummary(
        nextClass = classes.currentOrNext(now),
        openSubjects = open.take(MAX_ROWS),
        hasMoreOpenSubjects = open.size > MAX_ROWS,
        activities = activities.active.filter {
            it.due != null && it.stageAt(now) == ActivityStage.PENDING
        }.take(MAX_ROWS)
    )
}

/** "ana.exemplo" vira "Ana". Nulo se o usuário não começar com um nome. */
fun firstNameOf(username: String): String? =
    username.substringBefore('.').takeIf { name -> name.length > 1 && name.all(Char::isLetter) }?.capitalized()
