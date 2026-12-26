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

private fun Double.passes() = this >= PASSING_POINTS - TOLERANCE
