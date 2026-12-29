package io.github.fernandoscarabeli.uflamobile.notifications

import android.content.Context
import io.github.fernandoscarabeli.uflamobile.R
import io.github.fernandoscarabeli.uflamobile.data.StudentData
import io.github.fernandoscarabeli.uflamobile.domain.Activity
import io.github.fernandoscarabeli.uflamobile.domain.ActivityKind
import io.github.fernandoscarabeli.uflamobile.domain.DatedMeal
import io.github.fernandoscarabeli.uflamobile.domain.DueDate
import io.github.fernandoscarabeli.uflamobile.domain.MealKind
import io.github.fernandoscarabeli.uflamobile.domain.News
import io.github.fernandoscarabeli.uflamobile.ui.asDayMonth
import io.github.fernandoscarabeli.uflamobile.ui.asDishes
import io.github.fernandoscarabeli.uflamobile.ui.asGrade
import io.github.fernandoscarabeli.uflamobile.ui.asHour
import io.github.fernandoscarabeli.uflamobile.ui.capitalized
import io.github.fernandoscarabeli.uflamobile.ui.restaurant.label
import io.github.fernandoscarabeli.uflamobile.ui.shortWeekday
import io.github.fernandoscarabeli.uflamobile.ui.uncapitalized
import java.time.LocalDate

/** O que abre ao tocar no aviso. */
sealed interface NotificationTarget {
    data object Activities : NotificationTarget
    data class SubjectGrades(val enrollmentId: String) : NotificationTarget
    data class Menu(val date: LocalDate, val kind: MealKind) : NotificationTarget
}

/** [publicTitle] é o que aparece na tela bloqueada de quem esconde conteúdo sensível. Sem [target], só abre o app. */
data class NotificationContent(
    val title: String,
    val lines: List<String>,
    val publicTitle: String,
    val target: NotificationTarget?
)

/** Várias novidades viram um aviso só. */
internal fun newsContent(context: Context, news: List<News>, student: StudentData, today: LocalDate) =
    news.map { context.contentOf(it, student, today) }.joined { size ->
        context.resources.getQuantityString(R.plurals.notification_many_news, size, size)
    }

internal fun reminderContent(context: Context, activities: List<Activity>, student: StudentData) =
    activities.map { context.reminderOf(it, student) }.joined { size ->
        context.resources.getQuantityString(R.plurals.notification_many_tomorrow, size, size)
    }

/** As refeições que saíram, da mais próxima pra mais distante. O toque abre a primeira. */
internal fun menuContent(context: Context, meals: List<DatedMeal>, today: LocalDate): NotificationContent {
    val first = meals.first()
    val lastDay = meals.last().date
    val single = meals.singleOrNull()?.takeIf { it.date == today }
    val title = when {
        single != null -> context.getString(
            if (single.kind == MealKind.LUNCH) R.string.notification_lunch else R.string.notification_dinner,
            single.meal.highlight.asDishes()
        )

        first.date != lastDay || first.date == today -> context.getString(R.string.notification_menu)

        else -> context.getString(R.string.notification_menu_on, context.dayInText(first.date, today))
    }
    fun item(label: Int, dishes: List<String>) =
        context.getString(R.string.notification_menu_item, context.getString(label), dishes.asDishes())
    val lines = when {
        first.date != lastDay -> listOf(
            context.getString(R.string.notification_menu_days, first.date.inWeek().capitalized(), lastDay.inWeek())
        )

        single != null -> listOfNotNull(
            single.meal.vegetarian.takeIf { it.isNotEmpty() }?.let { item(R.string.restaurant_vegetarian, it) }
        )

        else -> meals.map { item(it.kind.label, it.meal.highlight) }
    }
    return NotificationContent(title, lines, title, NotificationTarget.Menu(first.date, first.kind))
}

internal fun signInContent(context: Context): NotificationContent {
    val title = context.getString(R.string.notification_sign_in)
    return NotificationContent(title, listOf(context.getString(R.string.notification_sign_in_detail)), title, null)
}

private fun List<NotificationContent>.joined(title: (Int) -> String): NotificationContent {
    singleOrNull()?.let { return it }
    val shared = title(size)
    return NotificationContent(shared, map { it.title }, shared, map { it.target }.distinct().singleOrNull())
}

private fun Context.contentOf(news: News, student: StudentData, today: LocalDate): NotificationContent = when (news) {
    is News.Grade -> NotificationContent(
        title = getString(R.string.notification_grade, news.assessment.name),
        lines = listOf(getString(R.string.notification_grade_in, news.assessment.grade!!.asGrade(), news.subject.name)),
        publicTitle = getString(R.string.notification_grade_hidden),
        target = NotificationTarget.SubjectGrades(news.subject.enrollmentId)
    )

    is News.FinalGrade -> NotificationContent(
        title = getString(R.string.notification_final_grade),
        lines = listOf(
            getString(R.string.notification_grade_in, news.subject.officialGrade!!.asGrade(), news.subject.name)
        ),
        publicTitle = getString(R.string.notification_grade_hidden),
        target = NotificationTarget.SubjectGrades(news.subject.enrollmentId)
    )

    is News.NewDelivery -> NotificationContent(
        title = getString(R.string.notification_delivery, news.activity.title),
        lines = listOfNotNull(
            joinDetails(
                student.subjectNameOf(news.activity),
                news.activity.due?.let { getString(R.string.notification_until, asText(it, today)) }
            )
        ),
        publicTitle = getString(R.string.notification_delivery_hidden),
        target = NotificationTarget.Activities
    )

    is News.ChangedDue -> NotificationContent(
        title = getString(R.string.notification_due, news.activity.title),
        lines = listOfNotNull(
            joinDetails(
                student.subjectNameOf(news.activity),
                getString(R.string.notification_now_due, asText(news.due, today))
            )
        ),
        publicTitle = getString(R.string.notification_due_hidden),
        target = NotificationTarget.Activities
    )
}

private fun Context.reminderOf(activity: Activity, student: StudentData): NotificationContent {
    val isExam = activity.kind == ActivityKind.EXAM
    val detail = if (isExam) {
        activity.weightPercent?.let { getString(R.string.subject_worth, it.asGrade()) }
    } else {
        activity.due?.time?.let { getString(R.string.notification_until, it.asHour()) }
    }
    return NotificationContent(
        title = getString(R.string.notification_tomorrow, activity.title),
        lines = listOfNotNull(joinDetails(student.subjectNameOf(activity), detail)),
        publicTitle = getString(
            if (isExam) R.string.notification_exam_tomorrow else R.string.notification_delivery_tomorrow
        ),
        target = NotificationTarget.Activities
    )
}

private fun joinDetails(vararg details: String?) = details.filterNotNull().joinToString().takeIf { it.isNotEmpty() }

private fun StudentData.subjectNameOf(activity: Activity): String? =
    subjects.find { it.code == activity.subjectCode }?.name ?: activity.subjectCode

/** No meio da frase: "amanhã 23:59" ou "sex 12/03 23:59". */
private fun Context.asText(due: DueDate, today: LocalDate): String =
    listOfNotNull(dayInText(due.date, today), due.time?.asHour()).joinToString(" ")

private fun Context.dayInText(day: LocalDate, today: LocalDate): String = when (day) {
    today -> getString(R.string.today).uncapitalized()
    today.plusDays(1) -> getString(R.string.tomorrow).uncapitalized()
    else -> day.inWeek()
}

private fun LocalDate.inWeek() = "${shortWeekday()} ${asDayMonth()}"
