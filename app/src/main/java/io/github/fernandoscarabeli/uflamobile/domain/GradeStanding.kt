package io.github.fernandoscarabeli.uflamobile.domain

/** A UFLA arredonda a nota final, então 59,5 vira 60 e passa. */
const val PASSING_POINTS = 59.5

private const val TOTAL_POINTS = 100.0
private const val TOLERANCE = 1e-6

/** Como o aluno está numa matéria. Os pontos vão de 0 a 100. */
sealed interface GradeStanding {
    /** Nenhuma nota lançada. */
    data object NotGraded : GradeStanding

    data class Passed(val points: Double) : GradeStanding

    /** Precisa tirar [neededGrade], em média, no que falta. */
    data class InProgress(
        val points: Double,
        val neededGrade: Double,
        val maxPoints: Double,
        val pending: List<Assessment>
    ) : GradeStanding

    /** Nem com nota máxima no que falta. Resta a avaliação adicional. */
    data class OutOfReach(val points: Double, val maxPoints: Double) : GradeStanding

    /** Tudo lançado e não chegou na média. */
    data class BelowPassing(val points: Double) : GradeStanding
}

fun Subject.gradeStanding(): GradeStanding {
    officialGrade?.let { grade ->
        return if (grade.passes()) GradeStanding.Passed(grade) else GradeStanding.BelowPassing(grade)
    }

    val graded = assessments.filter { it.grade != null }
    if (graded.isEmpty()) return GradeStanding.NotGraded

    val points = graded.sumOf { it.grade!! * it.weightPercent / TOTAL_POINTS }
    if (points.passes()) return GradeStanding.Passed(points)

    // O professor pode ainda não ter cadastrado todas as avaliações: o peso que falta também está em jogo.
    val remainingWeight =
        maxOf(TOTAL_POINTS, assessments.sumOf { it.weightPercent }) - graded.sumOf { it.weightPercent }
    if (remainingWeight < TOLERANCE) return GradeStanding.BelowPassing(points)

    val neededGrade = (PASSING_POINTS - points) / remainingWeight * TOTAL_POINTS
    val maxPoints = points + remainingWeight
    return if (neededGrade > TOTAL_POINTS + TOLERANCE) {
        GradeStanding.OutOfReach(points, maxPoints)
    } else {
        GradeStanding.InProgress(points, neededGrade, maxPoints, assessments.filter { it.grade == null })
    }
}

/** Em que grupo a matéria aparece nas Notas. */
enum class GradeGroup { OPEN, PASSED, NOT_GRADED, FAILED }

/** Sem nota final no SIG, quem ficou abaixo ainda pode ter a avaliação adicional. */
fun Subject.gradeGroup(standing: GradeStanding = gradeStanding()): GradeGroup = when (standing) {
    GradeStanding.NotGraded -> GradeGroup.NOT_GRADED
    is GradeStanding.Passed -> GradeGroup.PASSED
    is GradeStanding.InProgress, is GradeStanding.OutOfReach -> GradeGroup.OPEN
    is GradeStanding.BelowPassing -> if (officialGrade == null) GradeGroup.OPEN else GradeGroup.FAILED
}

/** Nulo antes da primeira nota. */
val GradeStanding.pointsOrNull: Double?
    get() = when (this) {
        GradeStanding.NotGraded -> null
        is GradeStanding.Passed -> points
        is GradeStanding.InProgress -> points
        is GradeStanding.OutOfReach -> points
        is GradeStanding.BelowPassing -> points
    }

/** A avaliação que decide sozinha se passa, ou nulo se faltar mais de uma. */
val GradeStanding.InProgress.onlyPending: Assessment?
    get() = pending.singleOrNull()?.takeIf { it.weightPercent >= maxPoints - points - TOLERANCE }

/** Matérias de um grupo. Em aberto, primeiro a que precisa de mais nota; no resto, a maior nota. */
fun List<Subject>.inGroup(group: GradeGroup): List<Pair<Subject, GradeStanding>> = map { it to it.gradeStanding() }
    .filter { (subject, standing) -> subject.gradeGroup(standing) == group }
    .sortedByDescending { (_, standing) ->
        when {
            standing is GradeStanding.InProgress -> standing.neededGrade
            group == GradeGroup.OPEN -> Double.MAX_VALUE
            else -> standing.pointsOrNull ?: 0.0
        }
    }

private fun Double.passes() = this >= PASSING_POINTS - TOLERANCE
