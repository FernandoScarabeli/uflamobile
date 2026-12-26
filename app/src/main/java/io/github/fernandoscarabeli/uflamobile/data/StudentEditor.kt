package io.github.fernandoscarabeli.uflamobile.data

import io.github.fernandoscarabeli.uflamobile.domain.Activity
import java.time.LocalDate

/** O que o aluno pode mudar. Fica só no aparelho. */
interface StudentEditor {
    suspend fun setAbsence(enrollmentId: String, day: LocalDate, isAbsent: Boolean)

    /** Cria uma atividade do aluno. O id de [activity] é ignorado. */
    suspend fun createActivity(activity: Activity)

    suspend fun editActivity(original: Activity, edited: Activity)

    suspend fun deleteActivity(activity: Activity)

    suspend fun restoreActivity(id: String)

    /** Responde ao "Mudou": fica com a data nova ou com a que o aluno tinha posto. */
    suspend fun setHandedIn(id: String, isHandedIn: Boolean)

    suspend fun resolveChangedDue(activity: Activity, useNewDue: Boolean)
}
