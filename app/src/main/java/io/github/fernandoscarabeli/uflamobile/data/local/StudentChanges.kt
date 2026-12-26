@file:UseSerializers(LocalDateSerializer::class)

package io.github.fernandoscarabeli.uflamobile.data.local

import io.github.fernandoscarabeli.uflamobile.domain.Activity
import io.github.fernandoscarabeli.uflamobile.domain.DueDate
import io.github.fernandoscarabeli.uflamobile.domain.LocalDateSerializer
import io.github.fernandoscarabeli.uflamobile.domain.SavedActivity
import java.time.LocalDate
import kotlinx.serialization.Serializable
import kotlinx.serialization.UseSerializers

/** O que o aluno marcou e editou. Continua no aparelho depois de sair, ligado ao usuário. */
@Serializable
data class StudentChanges(
    /** Dias de falta marcados, por matrícula na turma. */
    val absences: Map<String, Set<LocalDate>> = emptyMap(),
    /** Atividades criadas, editadas ou apagadas, por id. */
    val activities: Map<String, SavedActivity> = emptyMap(),
    /** Ids das entregas que o aluno disse ter entregado. */
    val handedIn: Set<String> = emptySet()
) {
    fun markAbsence(enrollmentId: String, day: LocalDate) =
        copy(absences = absences + (enrollmentId to absences[enrollmentId].orEmpty() + day))

    fun unmarkAbsence(enrollmentId: String, day: LocalDate) =
        copy(absences = absences + (enrollmentId to absences[enrollmentId].orEmpty() - day))

    /** Guarda [edited], que era [original] na tela. */
    fun editActivity(original: Activity, edited: Activity) = save(
        SavedActivity(
            id = original.id,
            kind = edited.kind,
            title = edited.title,
            subjectCode = edited.subjectCode,
            due = edited.due,
            weightPercent = edited.weightPercent,
            sourceDue = sourceDueOf(original)
        )
    )

    fun deleteActivity(activity: Activity): StudentChanges {
        val saved = activities[activity.id] ?: SavedActivity(
            id = activity.id,
            kind = activity.kind,
            title = activity.title,
            subjectCode = activity.subjectCode,
            due = activity.due,
            weightPercent = activity.weightPercent,
            sourceDue = activity.due,
            isEdited = false
        )
        return save(saved.copy(isDeleted = true))
    }

    fun restoreActivity(id: String): StudentChanges {
        val saved = activities[id] ?: return this
        return if (saved.isEdited) save(saved.copy(isDeleted = false)) else copy(activities = activities - id)
    }

    fun setHandedIn(id: String, isHandedIn: Boolean) = copy(handedIn = if (isHandedIn) handedIn + id else handedIn - id)

    /** Responde ao "Mudou": fica com a data nova ou com a que o aluno tinha posto. */
    fun resolveChangedDue(activity: Activity, useNewDue: Boolean): StudentChanges {
        val saved = activities[activity.id] ?: return this
        val newDue = activity.changedDue ?: return this
        return save(saved.copy(due = if (useNewDue) newDue else saved.due, sourceDue = newDue))
    }

    private fun save(activity: SavedActivity) = copy(activities = activities + (activity.id to activity))

    /** Editar de novo não responde ao "Mudou", então a data da origem continua a da primeira edição. */
    private fun sourceDueOf(activity: Activity): DueDate? {
        val saved = activities[activity.id] ?: return activity.due
        return saved.sourceDue
    }
}
