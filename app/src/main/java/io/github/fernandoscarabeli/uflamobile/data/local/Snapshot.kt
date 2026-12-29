@file:UseSerializers(InstantSerializer::class, LocalDateSerializer::class)

package io.github.fernandoscarabeli.uflamobile.data.local

import io.github.fernandoscarabeli.uflamobile.data.moodle.MoodleCourse
import io.github.fernandoscarabeli.uflamobile.domain.ClassSession
import io.github.fernandoscarabeli.uflamobile.domain.CourseProgress
import io.github.fernandoscarabeli.uflamobile.domain.DayMenu
import io.github.fernandoscarabeli.uflamobile.domain.Delivery
import io.github.fernandoscarabeli.uflamobile.domain.InstantSerializer
import io.github.fernandoscarabeli.uflamobile.domain.LocalDateSerializer
import io.github.fernandoscarabeli.uflamobile.domain.Material
import io.github.fernandoscarabeli.uflamobile.domain.Subject
import java.time.Instant
import java.time.LocalDate
import kotlinx.serialization.Serializable
import kotlinx.serialization.UseSerializers

/** Últimos dados baixados. Some quando o aluno sai. */
@Serializable
data class Snapshot(
    val username: String? = null,
    /** O SIG recusou a senha salva, e o aluno precisa entrar de novo. */
    val isSessionExpired: Boolean = false,
    val subjects: List<Subject> = emptyList(),
    val classes: List<ClassSession> = emptyList(),
    /** Nulo se o SIG nunca mostrou o progresso no curso. */
    val progress: CourseProgress? = null,
    val deliveries: List<Delivery> = emptyList(),
    val materials: List<Material> = emptyList(),
    /** Nulo se o SIG nunca atualizou. */
    val sigUpdatedAt: Instant? = null,
    /** Nulo se o Campus Virtual nunca atualizou. */
    val moodleUpdatedAt: Instant? = null,
    /** Dia em que cada plano de ensino foi lido, por matrícula na turma. */
    val syllabusReadOn: Map<String, LocalDate> = emptyMap(),
    /** Dia em que os créditos e o progresso no curso foram lidos. */
    val courseReadOn: LocalDate? = null,
    /** Turmas no Campus Virtual, pra checagem em segundo plano não perguntar de novo. */
    val moodleCourses: List<MoodleCourse> = emptyList(),
    /** Dias do RU já consultados, também os sem cardápio. */
    val menus: List<DayMenu> = emptyList(),
    /** Nulo se o SIG nunca mostrou, ou se o aluno não tem cadastro no RU. */
    val restaurantCredits: Int? = null
)
