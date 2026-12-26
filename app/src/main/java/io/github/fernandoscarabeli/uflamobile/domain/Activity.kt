@file:UseSerializers(LocalDateSerializer::class, LocalTimeSerializer::class)

package io.github.fernandoscarabeli.uflamobile.domain

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import kotlinx.serialization.Serializable
import kotlinx.serialization.UseSerializers

enum class ActivityKind { EXAM, DELIVERY }

@Serializable
data class DueDate(val date: LocalDate, val time: LocalTime? = null)

/** O que o Campus Virtual diz do envio. Rascunho ainda é [NOT_SENT]. */
enum class Submission { SENT, NOT_SENT, GRADED }

/** Uma entrega com prazo no Campus Virtual. */
@Serializable
data class Delivery(
    val id: Long,
    val title: String,
    val subjectCode: String?,
    val due: DueDate,
    val url: String?,
    /** Nulo se não há o que enviar ou se não deu pra saber. */
    val submission: Submission? = null,
    /** Dia em que apareceu no app. Nulo se já estava lá na primeira vez. */
    val firstSeenOn: LocalDate? = null
)

enum class MaterialKind { FILE, FOLDER, LINK, PAGE }

/** Um material publicado no Campus Virtual. */
@Serializable
data class Material(
    val id: Long,
    val title: String,
    val subjectCode: String,
    val section: String,
    val url: String,
    val kind: MaterialKind = MaterialKind.PAGE,
    /** "pdf", "zip". Só em arquivo. */
    val extension: String? = null,
    val sizeBytes: Long? = null,
    /** Dia em que apareceu no app. Nulo se já estava lá na primeira vez. */
    val firstSeenOn: LocalDate? = null
)

enum class ActivityOrigin { SYLLABUS, SIG, MOODLE, STUDENT }

/** Uma prova ou entrega do jeito que aparece pro aluno. */
data class Activity(
    val id: String,
    val kind: ActivityKind,
    val title: String,
    val subjectCode: String?,
    /** Nulo vira "Sem data", com [suggestedDates]. */
    val due: DueDate?,
    val origin: ActivityOrigin = ActivityOrigin.STUDENT,
    val suggestedDates: List<LocalDate> = emptyList(),
    val weightPercent: Double? = null,
    /** O valor veio do SIG, então o aluno não muda. */
    val hasSigWeight: Boolean = false,
    val grade: Double? = null,
    /** A nota da avaliação ou a nota final da matéria já saiu. */
    val isGraded: Boolean = false,
    val submission: Submission? = null,
    /** O aluno disse que entregou, em papel ou pelo colega de grupo, e o Campus Virtual não sabe. */
    val isHandedIn: Boolean = false,
    val url: String? = null,
    val firstSeenOn: LocalDate? = null,
    /** Nova data na origem, depois de o aluno ter editado. Ele escolhe com qual fica. */
    val changedDue: DueDate? = null
)

enum class ActivityStage { PENDING, LATE, DONE }

/**
 * Prova acaba quando a data passa ou a nota sai. Entrega, quando foi enviada, tem nota ou o aluno diz
 * que entregou.
 *
 * "Atrasada" só quando o Campus Virtual diz que falta enviar. Sem essa informação, como num trabalho
 * entregue em papel, a data que passou encerra a entrega. Matéria com nota final não tem atrasada.
 */
fun Activity.stageAt(now: LocalDateTime): ActivityStage = when {
    isGraded || isHandedIn || submission == Submission.SENT || submission == Submission.GRADED -> ActivityStage.DONE
    due == null || !due.isOver(now) -> ActivityStage.PENDING
    kind == ActivityKind.DELIVERY && submission == Submission.NOT_SENT -> ActivityStage.LATE
    else -> ActivityStage.DONE
}

/** Acabou sem envio e sem nota, como a entrega que faltou numa matéria já fechada. */
fun Activity.isMissedAt(now: LocalDateTime): Boolean =
    stageAt(now) == ActivityStage.DONE && !isHandedIn && grade == null && submission == Submission.NOT_SENT

/** "Já entreguei" só aparece enquanto o app cobra a entrega. */
fun Activity.canHandInAt(now: LocalDateTime): Boolean =
    kind == ActivityKind.DELIVERY && (stageAt(now) != ActivityStage.DONE || isMissedAt(now))

/** Sem hora, vale até o fim do dia. */
fun DueDate.isOver(now: LocalDateTime): Boolean = now > date.atTime(time ?: LocalTime.MAX)

/** O que o aluno criou, editou ou apagou. Nunca é sobrescrito pelos dados baixados. */
@Serializable
data class SavedActivity(
    val id: String,
    val kind: ActivityKind,
    val title: String,
    val subjectCode: String?,
    val due: DueDate?,
    /** Só vale quando a origem não diz quanto vale. */
    val weightPercent: Double? = null,
    /** Data que a origem mostrava quando o aluno editou, pra perceber se ela mudar. */
    val sourceDue: DueDate? = null,
    val isEdited: Boolean = true,
    val isDeleted: Boolean = false
)

data class ActivityList(val active: List<Activity>, val deleted: List<Activity>)

/** Junta provas do SIG, entregas do Campus Virtual e o que o aluno mudou. [handedIn] são ids que ele disse ter entregado. */
fun buildActivities(
    subjects: List<Subject>,
    deliveries: List<Delivery>,
    saved: Collection<SavedActivity>,
    handedIn: Set<String> = emptySet()
): ActivityList {
    val closedCodes = subjects.filter { it.officialGrade != null }.map { it.code }.toSet()
    val sources = joinSources(subjects.flatMap { it.assessmentActivities() }, deliveries)
        // Matéria com nota final fechou, então não há mais o que entregar.
        .map { if (it.subjectCode in closedCodes) it.copy(isGraded = true) else it }
        .associateBy { it.id }
    val savedById = saved.associateBy { it.id }

    val merged = (sources.keys + savedById.keys).map { id ->
        val source = sources[id]
        val change = savedById[id]
        val activity = if (change == null) source!! else change.applyTo(source)
        (if (id in handedIn) activity.handIn() else activity) to (change?.isDeleted == true)
    }
    val (deleted, active) = merged.partition { (_, isDeleted) -> isDeleted }
    return ActivityList(active.map { it.first }.sortedWith(BY_DUE), deleted.map { it.first }.sortedWith(BY_DUE))
}

/**
 * O mesmo trabalho pode estar no SIG, com o valor, e no Campus Virtual, com o prazo e o envio. Vira um
 * item só quando a matéria e o nome batem e não há outro parecido.
 */
private fun joinSources(assessments: List<Activity>, deliveries: List<Delivery>): List<Activity> {
    fun key(title: String, subjectCode: String?) = subjectCode to title.normalizedWords()

    val deliveriesByKey = deliveries.filter { it.subjectCode != null }.groupBy { key(it.title, it.subjectCode) }
    val assessmentsByKey = assessments.groupBy { key(it.title, it.subjectCode) }
    val joined = mutableSetOf<Long>()
    val fromSig = assessments.map { assessment ->
        val key = key(assessment.title, assessment.subjectCode)
        val delivery = deliveriesByKey[key]?.singleOrNull()
        if (delivery == null || assessmentsByKey.getValue(key).size > 1) return@map assessment
        joined += delivery.id
        assessment.copy(
            due = delivery.due,
            origin = ActivityOrigin.MOODLE,
            suggestedDates = emptyList(),
            submission = delivery.submission,
            url = delivery.url,
            firstSeenOn = delivery.firstSeenOn
        )
    }
    return fromSig + deliveries.filter { it.id !in joined }.map { it.toActivity() }
}

/** Se o Campus Virtual já confirma o envio, vale o que ele diz. */
private fun Activity.handIn(): Activity {
    val isConfirmed = submission == Submission.SENT || submission == Submission.GRADED
    return if (kind != ActivityKind.DELIVERY || isConfirmed) this else copy(isHandedIn = true, changedDue = null)
}

private fun SavedActivity.applyTo(source: Activity?): Activity {
    if (source != null && !isEdited) return source
    return (source ?: Activity(id, kind, title, subjectCode, due)).copy(
        kind = kind,
        title = title,
        subjectCode = subjectCode,
        due = due,
        suggestedDates = if (due == null) source?.suggestedDates.orEmpty() else emptyList(),
        weightPercent = source?.weightPercent ?: weightPercent,
        changedDue = source?.takeUnless { it.isGraded }?.due.takeIf { it != sourceDue && it != due }
    )
}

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

private fun Subject.assessmentActivities(): List<Activity> {
    val planned = syllabus?.assessments.orEmpty()
    val plannedByName = planned.associateBy { it.name.normalizedWords() }

    return assessmentsById().map { (id, assessment) ->
        val plan = plannedByName[assessment.name.normalizedWords()]
        Activity(
            id = id,
            kind = kindOf(assessment.name),
            title = assessment.name,
            subjectCode = code,
            // Com a nota lançada, a data do SIG é a da avaliação.
            due = (plan?.date ?: assessment.sigDate.takeIf { assessment.grade != null })?.let { DueDate(it) },
            origin = if (plan?.date != null) ActivityOrigin.SYLLABUS else ActivityOrigin.SIG,
            suggestedDates = if (plan?.date != null) {
                emptyList()
            } else {
                (plan?.suggestedDates.orEmpty() + listOfNotNull(assessment.sigDate)).distinct().sorted()
            },
            weightPercent = assessment.weightPercent,
            hasSigWeight = true,
            grade = assessment.grade,
            isGraded = assessment.grade != null
        )
    }
}

private fun Delivery.toActivity() = Activity(
    id = "moodle:$id",
    kind = ActivityKind.DELIVERY,
    title = title,
    subjectCode = subjectCode,
    due = due,
    origin = ActivityOrigin.MOODLE,
    submission = submission,
    url = url,
    firstSeenOn = firstSeenOn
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
