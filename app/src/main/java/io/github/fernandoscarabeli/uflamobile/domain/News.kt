package io.github.fernandoscarabeli.uflamobile.domain

import java.time.LocalDateTime

/** O que mudou no SIG ou no Campus Virtual e vale um aviso. */
sealed interface News {
    data class Grade(val subject: Subject, val assessment: Assessment) : News
    data class FinalGrade(val subject: Subject) : News
    data class NewDelivery(val activity: Activity) : News
    data class ChangedDue(val activity: Activity, val due: DueDate) : News
}

/** Compara antes e depois de uma checagem. Matéria que acabou de aparecer não tem com o que comparar. */
fun findNews(
    oldSubjects: List<Subject>,
    subjects: List<Subject>,
    oldActivities: ActivityList,
    activities: ActivityList,
    now: LocalDateTime
): List<News> {
    val oldSubjectsById = oldSubjects.associateBy { it.enrollmentId }
    val grades = subjects.flatMap { subject ->
        val old = oldSubjectsById[subject.enrollmentId] ?: return@flatMap emptyList()
        val oldAssessments = old.assessmentsById()
        val released = subject.assessmentsById()
            .filter { (id, assessment) -> assessment.grade != null && oldAssessments[id]?.grade == null }
            .map { (_, assessment) -> News.Grade(subject, assessment) }
        val isClosing = subject.officialGrade != null && old.officialGrade == null
        if (isClosing) released + News.FinalGrade(subject) else released
    }

    val oldById = (oldActivities.active + oldActivities.deleted).associateBy { it.id }
    val deliveries = activities.active.filter { it.stageAt(now) != ActivityStage.DONE }.mapNotNull { activity ->
        val old = oldById[activity.id]
        val newDue = activity.newDueSince(old)
        when {
            activity.origin == ActivityOrigin.MOODLE && old?.origin != ActivityOrigin.MOODLE ->
                // Só o que apareceu hoje: a mesma entrega pode trocar de id quando o SIG ganha uma avaliação igual.
                News.NewDelivery(activity).takeIf { activity.firstSeenOn == now.toLocalDate() }

            newDue != null -> News.ChangedDue(activity, newDue)

            else -> null
        }
    }
    return grades + deliveries
}

/** Se o aluno editou a data, a nova fica em [Activity.changedDue] até ele escolher. */
private fun Activity.newDueSince(old: Activity?): DueDate? = when {
    old == null -> null
    changedDue != null -> changedDue.takeIf { it != old.changedDue }
    old.due != null && due != old.due -> due
    else -> null
}

/** Provas e entregas de amanhã que ainda faltam. */
fun ActivityList.dueTomorrow(now: LocalDateTime): List<Activity> {
    val tomorrow = now.toLocalDate().plusDays(1)
    return active.filter { it.due?.date == tomorrow && it.stageAt(now) != ActivityStage.DONE }
}
