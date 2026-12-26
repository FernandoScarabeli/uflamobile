package io.github.fernandoscarabeli.uflamobile.data.syllabus

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

/**
 * Confere planos reais, que ficam fora do repositório. Só roda com `SYLLABUS_DIR` apontando pra pasta deles,
 * e escreve em `app/build/syllabus.txt` o que leu.
 */
@RunWith(RobolectricTestRunner::class)
class RealSyllabusTest {
    @Test
    fun `reads every real syllabus`() {
        val directory = System.getenv("SYLLABUS_DIR")
        assumeTrue("SYLLABUS_DIR não definido", directory != null)
        val extractor = PdfTextExtractor(RuntimeEnvironment.getApplication())
        val files = File(directory!!).listFiles { file -> file.extension == "pdf" }.orEmpty().sorted()

        val report = files.joinToString("\n\n") { file ->
            val syllabus = SyllabusParser.parse(extractor.extract(file.readBytes()))
            assertNotNull(file.name, syllabus)
            assertEquals(file.name, 100.0, syllabus!!.assessments.sumOf { it.weightPercent }, 0.001)
            (listOf(file.name) + syllabus.assessments + syllabus.makeUpExams).joinToString("\n")
        }
        File("build/syllabus.txt").writeText(report)
    }
}
