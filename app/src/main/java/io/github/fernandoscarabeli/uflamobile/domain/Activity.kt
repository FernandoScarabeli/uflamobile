@file:UseSerializers(LocalDateSerializer::class, LocalTimeSerializer::class)

package io.github.fernandoscarabeli.uflamobile.domain

import java.time.LocalDate
import java.time.LocalTime
import kotlinx.serialization.Serializable
import kotlinx.serialization.UseSerializers

enum class ActivityKind { EXAM, DELIVERY }

@Serializable
data class DueDate(val date: LocalDate, val time: LocalTime? = null)

/** Uma entrega com prazo no Campus Virtual. */
@Serializable
data class Delivery(val id: Long, val title: String, val subjectCode: String?, val due: DueDate, val url: String?)

/** Um material publicado no Campus Virtual. */
@Serializable
data class Material(
    val id: Long,
    val title: String,
    val subjectCode: String,
    val section: String,
    val url: String,
    /** Dia em que apareceu no app. Nulo se já estava lá na primeira vez. */
    val firstSeenOn: LocalDate? = null
)

/** Uma prova ou entrega do jeito que aparece pro aluno. */
data class Activity(
    val id: String,
    val kind: ActivityKind,
    val title: String,
    val subjectCode: String?,
    /** Nulo vira "Sem data", com [suggestedDates]. */
    val due: DueDate?,
    val suggestedDates: List<LocalDate> = emptyList(),
    val weightPercent: Double? = null,
    val url: String? = null,
    /** Nova data na origem, depois de o aluno ter editado. Ele escolhe com qual fica. */
    val changedDue: DueDate? = null
)

/** O que o aluno criou, editou ou apagou. Nunca é sobrescrito pelos dados baixados. */
@Serializable
data class SavedActivity(
    val id: String,
    val kind: ActivityKind,
    val title: String,
    val subjectCode: String?,
    val due: DueDate?,
    /** Data que a origem mostrava quando o aluno editou, pra perceber se ela mudar. */
    val sourceDue: DueDate? = null,
    val isEdited: Boolean = true,
    val isDeleted: Boolean = false
)

data class ActivityList(val active: List<Activity>, val deleted: List<Activity>)

/** Junta provas do SIG, entregas do Campus Virtual e o que o aluno mudou. */
fun buildActivities(
    subjects: List<Subject>,
    deliveries: List<Delivery>,
    saved: Collection<SavedActivity>
): ActivityList {
    val assessments = subjects.flatMap { it.assessmentActivities() }
    val gradedIds = assessments.filter { it.isGraded }.mapTo(mutableSetOf()) { it.activity.id }
    val sources = (assessments.map { it.activity } + deliveries.map { it.toActivity() }).associateBy { it.id }
    val savedById = saved.associateBy { it.id }

    val merged = (sources.keys + savedById.keys).filterNot { it in gradedIds }.map { id ->
        val source = sources[id]
        val change = savedById[id]
        (if (change == null) source!! else change.applyTo(source)) to (change?.isDeleted == true)
    }
    val (deleted, active) = merged.partition { (_, isDeleted) -> isDeleted }
    return ActivityList(active.map { it.first }.sortedWith(BY_DUE), deleted.map { it.first }.sortedWith(BY_DUE))
}

private fun SavedActivity.applyTo(source: Activity?): Activity {
    if (source != null && !isEdited) return source
    val newDue = source?.due
    return Activity(
        id = id,
        kind = kind,
        title = title,
        subjectCode = subjectCode,
        due = due,
        suggestedDates = if (due == null) source?.suggestedDates.orEmpty() else emptyList(),
        weightPercent = source?.weightPercent,
        url = source?.url,
        changedDue = newDue.takeIf { it != sourceDue && it != due }
    )
}

private data class AssessmentActivity(val activity: Activity, val isGraded: Boolean)

/**
 * Avaliações da matéria pelo id da atividade delas, na ordem do SIG.
 *
 * Até o professor montar a tabela de notas, vale só o que está no plano.
 */
fun Subject.assessmentsById(): Map<String, Assessment> {
    val items = assessments.ifEmpty { syllabus?.assessments.orEmpty().map { Assessment(it.name, it.weightPercent) } }
    val repeated = mutableMapOf<String, Int>()
    return items.associateBy { assessment ->
        val occurrence = repeated.merge(assessment.name, 1, Int::plus)!!
        val suffix = if (occurrence > 1) "#$occurrence" else ""
        "sig:$enrollmentId:${assessment.name}$suffix"
    }
}

private fun Subject.assessmentActivities(): List<AssessmentActivity> {
    val planned = syllabus?.assessments.orEmpty()
    val plannedByName = planned.associateBy { it.name.normalizedWords() }

    return assessmentsById().map { (id, assessment) ->
        val plan = plannedByName[assessment.name.normalizedWords()]
        val activity = Activity(
            id = id,
            kind = kindOf(assessment.name),
            title = assessment.name,
            subjectCode = code,
            due = plan?.date?.let { DueDate(it) },
            suggestedDates = if (plan?.date != null) {
                emptyList()
            } else {
                (plan?.suggestedDates.orEmpty() + listOfNotNull(assessment.sigDate)).distinct().sorted()
            },
            weightPercent = assessment.weightPercent
        )
        AssessmentActivity(activity, isGraded = assessment.grade != null || officialGrade != null)
    }
}

private fun Delivery.toActivity() = Activity(
    id = "moodle:$id",
    kind = ActivityKind.DELIVERY,
    title = title,
    subjectCode = subjectCode,
    due = due,
    url = url
)

/** "Prova objetiva" e "P1" são provas. O resto é entrega. */
private fun kindOf(name: String): ActivityKind {
    val firstWord = name.normalizedWords().firstOrNull().orEmpty()
    return if (firstWord in EXAM_WORDS || SHORT_EXAM.matches(firstWord)) ActivityKind.EXAM else ActivityKind.DELIVERY
}

private val EXAM_WORDS = setOf("prova", "avaliacao", "exame")
private val SHORT_EXAM = Regex("p\\d+")

/** Por data. Sem hora vem antes no mesmo dia, e sem data fica no fim. */
private val BY_DUE = compareBy<Activity, LocalDate?>(nullsLast()) { it.due?.date }
    .thenBy { it.due?.time ?: LocalTime.MIN }
    .thenBy { it.title }
