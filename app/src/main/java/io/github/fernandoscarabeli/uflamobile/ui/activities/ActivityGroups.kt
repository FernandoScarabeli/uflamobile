package io.github.fernandoscarabeli.uflamobile.ui.activities

import androidx.annotation.StringRes
import io.github.fernandoscarabeli.uflamobile.R
import io.github.fernandoscarabeli.uflamobile.domain.Activity
import io.github.fernandoscarabeli.uflamobile.domain.ActivityStage
import io.github.fernandoscarabeli.uflamobile.domain.stageAt
import java.time.DayOfWeek
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.temporal.TemporalAdjusters

/** Os blocos de "Provas e entregas", na ordem da tela. */
enum class ActivityPeriod(@param:StringRes val title: Int) {
    LATE(R.string.activities_late),
    THIS_WEEK(R.string.activities_this_week),
    NEXT_WEEK(R.string.activities_next_week),
    LATER(R.string.activities_later),
    UNDATED(R.string.activities_undated)
}

/** O que falta fazer, separado por prazo. A semana vai até domingo. */
fun List<Activity>.pendingByPeriod(now: LocalDateTime): Map<ActivityPeriod, List<Activity>> {
    val sunday = now.toLocalDate().with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY))
    return filter { it.stageAt(now) != ActivityStage.DONE }.groupBy { activity ->
        val date = activity.due?.date
        when {
            activity.stageAt(now) == ActivityStage.LATE -> ActivityPeriod.LATE
            date == null -> ActivityPeriod.UNDATED
            date <= sunday -> ActivityPeriod.THIS_WEEK
            date <= sunday.plusWeeks(1) -> ActivityPeriod.NEXT_WEEK
            else -> ActivityPeriod.LATER
        }
    }.toSortedMap()
}

/** As feitas por mês, da mais recente pra mais antiga. As sem data ficam no fim, com mês nulo. */
fun List<Activity>.doneByMonth(now: LocalDateTime): List<Pair<YearMonth?, List<Activity>>> {
    val (dated, undated) = filter { it.stageAt(now) == ActivityStage.DONE }.partition { it.due != null }
    val months: List<Pair<YearMonth?, List<Activity>>> =
        dated.sortedByDescending { it.due!!.date }.groupBy { YearMonth.from(it.due!!.date) }.toList()
    return if (undated.isEmpty()) months else months + (null to undated)
}
