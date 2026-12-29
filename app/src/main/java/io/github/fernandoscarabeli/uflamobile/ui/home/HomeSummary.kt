package io.github.fernandoscarabeli.uflamobile.ui.home

import io.github.fernandoscarabeli.uflamobile.data.StudentData
import io.github.fernandoscarabeli.uflamobile.domain.Activity
import io.github.fernandoscarabeli.uflamobile.domain.ActivityStage
import io.github.fernandoscarabeli.uflamobile.domain.UpcomingClass
import io.github.fernandoscarabeli.uflamobile.domain.currentOrNext
import io.github.fernandoscarabeli.uflamobile.domain.stageAt
import io.github.fernandoscarabeli.uflamobile.ui.capitalized
import java.time.LocalDateTime

private const val MAX_ROWS = 3

data class HomeSummary(val nextClass: UpcomingClass?, val activities: List<Activity>)

fun StudentData.homeSummary(now: LocalDateTime): HomeSummary = HomeSummary(
    nextClass = classes.currentOrNext(now),
    activities = activities.active.filter {
        it.due != null && it.stageAt(now) == ActivityStage.PENDING
    }.take(MAX_ROWS)
)

/** "ana.exemplo" vira "Ana". Nulo se o usuário não começar com um nome. */
fun firstNameOf(username: String): String? =
    username.substringBefore('.').takeIf { name -> name.length > 1 && name.all(Char::isLetter) }?.capitalized()
