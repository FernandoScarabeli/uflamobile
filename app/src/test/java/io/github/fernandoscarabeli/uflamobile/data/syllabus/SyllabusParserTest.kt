package io.github.fernandoscarabeli.uflamobile.data.syllabus

import io.github.fernandoscarabeli.uflamobile.domain.MakeUpExam
import io.github.fernandoscarabeli.uflamobile.domain.Syllabus
import io.github.fernandoscarabeli.uflamobile.domain.SyllabusAssessment
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SyllabusParserTest {
    private fun parse(assessments: String, vararg schedule: String): Syllabus = SyllabusParser.parse(
        """
        |PLANO DE ENSINO
        |Atividades Avaliativas:  $assessments
        |Dados da Ementa
        |Ementa:
        |Cronograma de Atividades
        |Dia Data Descrição
        |${schedule.joinToString("\n")}
        """.trimMargin()
    )!!

    private fun Syllabus.assessment(name: String): SyllabusAssessment = assessments.single { it.name == name }

    private fun date(month: Int, day: Int) = LocalDate.of(2030, month, day)

    @Test
    fun `reads names, weights and dates`() {
        val syllabus =
            parse(
                "Prova 1: 40%; Prova 2: 60%;",
                "1 05/03/2030 Introdução",
                "2 12/03/2030 Prova 1",
                "3 02/04/2030 Prova 2"
            )

        assertEquals(
            listOf(
                SyllabusAssessment("Prova 1", 40.0, date(3, 12), emptyList()),
                SyllabusAssessment("Prova 2", 60.0, date(4, 2), emptyList())
            ),
            syllabus.assessments
        )
    }

    @Test
    fun `reads names with colons, parentheses and line breaks`() {
        val syllabus =
            parse("Lista A (ex. 1 até 4: 5 pontos cada): 12,5%; Projeto -\nFase 1: proposta: 20%; Prova\nfinal: 30%;")

        assertEquals(
            listOf(
                "Lista A (ex. 1 até 4: 5 pontos cada)" to 12.5,
                "Projeto - Fase 1: proposta" to 20.0,
                "Prova final" to 30.0
            ),
            syllabus.assessments.map { it.name to it.weightPercent }
        )
    }

    @Test
    fun `matches roman numerals and different case`() {
        val syllabus = parse("Prova I: 50%; Prova II: 50%;", "1 12/03/2030 PROVA 1", "2 02/04/2030 PROVA 2;")

        assertEquals(date(3, 12), syllabus.assessment("Prova I").date)
        assertEquals(date(4, 2), syllabus.assessment("Prova II").date)
    }

    @Test
    fun `finds an exam that shares the day with another topic`() {
        val syllabus =
            parse(
                "Prova: 100%;",
                "1 12/03/2030 Entrega dos Relatórios + Prova (sala 3)",
                "2 19/03/2030 Revisão da Prova"
            )

        assertEquals(date(3, 12), syllabus.assessment("Prova").date)
    }

    @Test
    fun `does not take a sentence that continues in the next row as an exam`() {
        val syllabus = parse(
            "Prova: 100%;",
            "1 12/03/2030 Prova (individual, sem consulta,",
            "2 12/03/2030 com caneta azul)",
            "3 19/03/2030 Avaliação Adicional (toda a matéria, e a",
            "4 19/03/2030 prova é individual)"
        )

        assertEquals(date(3, 12), syllabus.assessment("Prova").date)
        assertEquals(listOf(MakeUpExam("Avaliação Adicional", date(3, 19))), syllabus.makeUpExams)
    }

    @Test
    fun `suggests every day when groups present on different days`() {
        val syllabus = parse(
            "Projeto - Fase 2: protótipo funcional: 100%;",
            "1 12/03/2030 Projeto - Fase 2: protótipo, grupos 1 a 5 (20%)",
            "2 14/03/2030 Projeto - Fase 2: protótipo, grupos 6 a 10 (20%)"
        )

        val phase = syllabus.assessment("Projeto - Fase 2: protótipo funcional")
        assertNull(phase.date)
        assertEquals(listOf(date(3, 12), date(3, 14)), phase.suggestedDates)
    }

    @Test
    fun `suggests the written deadline instead of the class day`() {
        val syllabus = parse("Questionário: 100%;", "1 05/03/2030 Introdução + (Questionário - até 19/04 às 10 horas)")

        assertNull(syllabus.assessment("Questionário").date)
        assertEquals(listOf(date(4, 19)), syllabus.assessment("Questionário").suggestedDates)
    }

    @Test
    fun `suggests the delivery day over the working days`() {
        val syllabus = parse(
            "Trabalho 1: 50%; Trabalho 2: 50%;",
            "1 05/03/2030 Desenvolvimento dos Trabalhos",
            "2 12/03/2030 Entrega dos Trabalhos"
        )

        assertNull(syllabus.assessment("Trabalho 1").date)
        assertEquals(listOf(date(3, 12)), syllabus.assessment("Trabalho 1").suggestedDates)
    }

    @Test
    fun `does not suggest days for something that appears in every class`() {
        val syllabus = parse("ANP: 100%;", *Array(6) { "${it + 1} 0${it + 1}/03/2030 Assunto; ANP" })

        assertNull(syllabus.assessment("ANP").date)
        assertEquals(emptyList<LocalDate>(), syllabus.assessment("ANP").suggestedDates)
    }

    @Test
    fun `keeps make-up exams apart from the graded ones`() {
        val syllabus =
            parse(
                "Prova: 100%;",
                "1 12/03/2030 Prova",
                "2 19/03/2030 Prova de Segunda Chamada;",
                "3 26/03/2030 Prova de Recuperação."
            )

        assertEquals(date(3, 12), syllabus.assessment("Prova").date)
        assertEquals(
            listOf(
                MakeUpExam("Prova de Segunda Chamada", date(3, 19)),
                MakeUpExam("Prova de Recuperação", date(3, 26))
            ),
            syllabus.makeUpExams
        )
    }

    @Test
    fun `ignores impossible dates and a missing schedule`() {
        assertNull(parse("Prova: 100%;", "1 31/02/2030 Prova").assessment("Prova").date)
        assertNull(
            SyllabusParser.parse("Atividades Avaliativas: Prova: 100%;\nDados da Ementa")!!.assessment("Prova").date
        )
    }

    @Test
    fun `returns null for text that is not a syllabus`() {
        assertNull(SyllabusParser.parse("Comprovante de matrícula"))
    }
}
