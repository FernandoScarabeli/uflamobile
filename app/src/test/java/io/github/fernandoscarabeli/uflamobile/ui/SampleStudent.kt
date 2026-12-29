package io.github.fernandoscarabeli.uflamobile.ui

import io.github.fernandoscarabeli.uflamobile.data.StudentData
import io.github.fernandoscarabeli.uflamobile.domain.Assessment
import io.github.fernandoscarabeli.uflamobile.domain.ClassSession
import io.github.fernandoscarabeli.uflamobile.domain.CourseProgress
import io.github.fernandoscarabeli.uflamobile.domain.DayMenu
import io.github.fernandoscarabeli.uflamobile.domain.Delivery
import io.github.fernandoscarabeli.uflamobile.domain.DueDate
import io.github.fernandoscarabeli.uflamobile.domain.Material
import io.github.fernandoscarabeli.uflamobile.domain.MaterialKind
import io.github.fernandoscarabeli.uflamobile.domain.Meal
import io.github.fernandoscarabeli.uflamobile.domain.Requirement
import io.github.fernandoscarabeli.uflamobile.domain.Subject
import io.github.fernandoscarabeli.uflamobile.domain.Submission
import io.github.fernandoscarabeli.uflamobile.domain.Syllabus
import io.github.fernandoscarabeli.uflamobile.domain.SyllabusAssessment
import io.github.fernandoscarabeli.uflamobile.domain.TermCra
import io.github.fernandoscarabeli.uflamobile.domain.buildActivities
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

/** Segunda-feira, 15:20. */
val SampleNow: LocalDateTime = LocalDateTime.parse("2030-03-04T15:20")
private val Today: LocalDate = SampleNow.toLocalDate()

private fun subject(code: String, name: String, vararg grades: Double?, examOn: LocalDate? = null) = Subject(
    enrollmentId = code,
    code = code,
    name = name,
    classGroup = "10A",
    credits = 4,
    assessments = grades.mapIndexed { index, grade ->
        Assessment("Prova ${index + 1}", 25.0, grade, sigDate = Today.minusDays(40L - index))
    },
    syllabus = Syllabus(listOf(SyllabusAssessment("Prova 3", 25.0, examOn, emptyList())), emptyList())
)

private fun session(code: String, name: String, day: DayOfWeek, start: String, end: String, room: String) =
    ClassSession(
        code,
        name,
        "10A",
        day,
        LocalTime.parse(start),
        LocalTime.parse(end),
        room,
        "Sala 107 de Aula do Pavilhão 2 - 1º Andar"
    )

private val SampleProgress = CourseProgress(
    studentName = "ANA DE EXEMPLO",
    enrollmentNumber = "203010001",
    course = "Sistemas de Informação",
    period = "6º",
    percentDone = 57.84,
    mandatory = Requirement("", 1632, 272, 2720),
    electives = Requirement("", 136, 68, 340),
    electiveGroups = listOf(
        Requirement("Computação", 136, 0, 136),
        Requirement("Administração, Economia e Ciências Humanas", 0, 68, 204)
    ),
    complementary = Requirement("", 3, 0, 7),
    cra = 78.0,
    craByTerm = listOf(
        TermCra("2028/1", 71.2),
        TermCra("2028/2", 84.6),
        TermCra("2029/1", 78.9),
        TermCra("2029/2", 74.3)
    ),
    expectedEnd = "2032/2"
)

private val SampleLunch = Meal(
    main = listOf("Peixe assado"),
    vegetarian = listOf("Torta de legumes"),
    vegan = listOf("Torta de legumes"),
    side = listOf("Purê de abóbora"),
    salad = listOf("Pepino", "Beterraba ralada"),
    base = listOf("Arroz", "Feijão")
)

private val SampleDinner = Meal(
    main = listOf("Iscas bovinas", "Frango em tiras acebolado"),
    vegetarian = listOf("Ovo ao sugo"),
    vegan = listOf("Salada de grão de bico (grão de bico, cenoura, azeitona, vagem, tomate, azeite)"),
    side = listOf("Polenta cremosa"),
    salad = listOf("Alface"),
    base = listOf("Arroz", "Feijão")
)

/** Aluna inventada, com um pouco de tudo que as telas mostram. */
val SampleStudent: StudentData = run {
    val subjects = listOf(
        subject("ABC101", "Cálculo Numérico", 70.0, 61.0, null, null, examOn = Today),
        subject("ABC102", "Introdução à Programação Orientada a Objetos", 20.0, 30.0, null, null),
        subject("ABC103", "Física Geral", 90.0, 95.0, 80.0, null),
        subject("ABC104", "Estatística", null, null, null, null)
    )
    val deliveries = listOf(
        Delivery(
            1,
            "Trabalho 2",
            "ABC102",
            DueDate(Today.plusDays(1), LocalTime.of(23, 59)),
            "https://exemplo.invalid/d1",
            Submission.NOT_SENT,
            Today
        ),
        Delivery(2, "Relatório", "ABC103", DueDate(Today.plusDays(7), LocalTime.of(18, 0)), null)
    )
    StudentData(
        username = "ana.exemplo",
        subjects = subjects,
        classes = listOf(
            session("ABC101", "Cálculo Numérico", DayOfWeek.WEDNESDAY, "17:00", "18:40", "PV2-107"),
            session("ABC102", subjects[1].name, DayOfWeek.THURSDAY, "19:00", "20:40", "PV2-107")
        ),
        activities = buildActivities(subjects, deliveries, emptyList()),
        materials = listOf(
            Material(
                1, "Lista 1", "ABC101", "Semana 1", "https://exemplo.invalid/1",
                MaterialKind.FILE, "pdf", 1_258_291, Today
            ),
            Material(2, "Aula gravada", "ABC101", "Semana 1", "https://video.exemplo.invalid/2", MaterialKind.LINK),
            Material(
                3,
                "Exemplos da aula",
                "ABC102",
                "Interface Gráfica",
                "https://exemplo.invalid/3",
                MaterialKind.FILE,
                "zip",
                340_000
            )
        ),
        markedAbsences = mapOf("ABC101" to setOf(Today)),
        sigUpdatedAt = SampleNow.atZone(ZoneId.systemDefault()).toInstant(),
        moodleUpdatedAt = SampleNow.atZone(ZoneId.systemDefault()).toInstant(),
        progress = SampleProgress,
        menus = List(7) { index ->
            val day = Today.plusDays(index.toLong())
            when (index) {
                0 -> DayMenu(day, SampleLunch, SampleDinner)
                1 -> DayMenu(day, SampleLunch)
                else -> DayMenu(day)
            }
        },
        restaurantCredits = 15
    )
}

/** Como fica logo depois de entrar, antes de baixar qualquer coisa. */
val NewStudent = StudentData(
    "ana.exemplo",
    emptyList(),
    emptyList(),
    buildActivities(emptyList(), emptyList(), emptyList()),
    emptyList(),
    emptyMap(),
    null,
    null
)
