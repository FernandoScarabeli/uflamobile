package io.github.fernandoscarabeli.uflamobile.domain

import kotlinx.serialization.Serializable

/** Quem é o aluno e quanto do curso já foi, como o SIG conta. As horas são horas-aula. */
@Serializable
data class CourseProgress(
    val studentName: String,
    val enrollmentNumber: String,
    val course: String,
    /** "5º". */
    val period: String?,
    val percentDone: Double,
    val mandatory: Requirement,
    /** O total de eletivas. */
    val electives: Requirement,
    /** Os subgrupos de eletivas, quando o curso tem. */
    val electiveGroups: List<Requirement> = emptyList(),
    val internship: Requirement? = null,
    /** Contadas em atividades, e não em horas. */
    val complementary: Requirement? = null,
    val extension: Requirement? = null,
    /** Coeficiente de Rendimento Acadêmico. Nulo antes de fechar o primeiro semestre. */
    val cra: Double? = null,
    val craByTerm: List<TermCra> = emptyList(),
    /** Semestre de formatura que o SIG prevê, como "2028/1". */
    val expectedEnd: String? = null
) {
    /** Se os subgrupos somam todas as eletivas, eles bastam. Senão, o total também conta. */
    private val groupsCoverElectives: Boolean
        get() = electiveGroups.isNotEmpty() && electiveGroups.sumOf { it.required } >= electives.required

    val electivesToShow: List<Requirement>
        get() = (if (groupsCoverElectives) electiveGroups else listOf(electives) + electiveGroups)
            .filter { it.required > 0 }

    /** Todas as matérias juntas. Hora além do exigido num grupo não abate de outro. */
    val hours: Requirement
        get() {
            val electiveParts = if (groupsCoverElectives) electiveGroups else listOf(electives)
            val parts = listOfNotNull(mandatory, internship) + electiveParts
            return Requirement(
                "",
                parts.sumOf {
                    it.counted
                },
                parts.sumOf { it.countedOngoing },
                parts.sumOf { it.required }
            )
        }
}

/** Uma exigência do curso: quanto já foi, quanto está em andamento e quanto precisa. */
@Serializable
data class Requirement(val name: String, val done: Int, val ongoing: Int, val required: Int) {
    val counted: Int get() = done.coerceAtMost(required)
    val countedOngoing: Int get() = ongoing.coerceAtMost(required - counted)

    /** O que ainda falta depois do que está em andamento. */
    val missing: Int get() = required - counted - countedOngoing
    val isDone: Boolean get() = done >= required
}

@Serializable
data class TermCra(val term: String, val cra: Double)
