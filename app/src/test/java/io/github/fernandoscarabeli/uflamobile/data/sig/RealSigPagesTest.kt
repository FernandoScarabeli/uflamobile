package io.github.fernandoscarabeli.uflamobile.data.sig

import io.github.fernandoscarabeli.uflamobile.domain.Subject
import io.github.fernandoscarabeli.uflamobile.domain.absenceCount
import io.github.fernandoscarabeli.uflamobile.domain.gradeStanding
import java.io.File
import org.jsoup.Jsoup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test

/**
 * Confere páginas reais do SIG, que ficam fora do repositório. Só roda com `SIG_PAGES_DIR` apontando pra
 * pasta delas, e escreve em `app/build/sig.txt` o que leu.
 */
class RealSigPagesTest {
    private val files by lazy { File(System.getenv("SIG_PAGES_DIR")!!).listFiles().orEmpty().toList() }

    /** Pelo começo do nome, sem acento, que muda de um sistema pro outro. */
    private fun page(prefix: String) =
        Jsoup.parse(files.first { it.name.startsWith(prefix) }, "UTF-8", "https://sig.ufla.br/")

    @Test
    fun `reads the real pages`() {
        assumeTrue("SIG_PAGES_DIR não definido", System.getenv("SIG_PAGES_DIR") != null)

        val rows = SigPages.subjects(page("notas_periodo_atual"))
        val credits = SigPages.credits(page("central_dados_da_matriz"))
        val classes = SigPages.classes(page("central_hor"))
        assertTrue(rows.isNotEmpty())
        assertTrue(SigPages.currentTermForm(page("central_disciplinas")).fields.getValue("token_csrf").isNotEmpty())
        assertFalse(SigPages.hasLoginForm(page("central_do_aluno")))
        assertEquals(rows.map { it.code }.toSet(), classes.map { it.subjectCode }.toSet())

        val subjects = rows.map { row ->
            val assessments = SigPages.assessments(page("parciais_${row.enrollmentId}"))
            assertEquals(row.code, 100.0, assessments.sumOf { it.weightPercent }, 0.001)
            Subject(
                row.enrollmentId,
                row.code,
                row.name,
                row.classGroup,
                credits.getValue(row.code),
                row.officialGrade,
                assessments
            )
        }
        val progress = SigPages.progress(page("central_progresso"))
        assertTrue(progress.mandatory.required > 0 && progress.craByTerm.isNotEmpty())
        assertNotNull(SigPages.expectedEnd(page("central_dados_de_aluno")))
        assertNotNull(SigPages.restaurantCredits(page("ru_utilizador")))
        val report = subjects.map { "${it.code} ${it.gradeStanding()} ${it.absenceCount(emptySet())}" } + classes
        File("build/sig.txt").writeText(report.joinToString("\n"))
    }
}
