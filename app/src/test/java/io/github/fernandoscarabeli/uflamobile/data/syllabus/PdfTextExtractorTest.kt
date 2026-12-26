package io.github.fernandoscarabeli.uflamobile.data.syllabus

import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.encryption.AccessPermission
import com.tom_roush.pdfbox.pdmodel.encryption.StandardProtectionPolicy
import com.tom_roush.pdfbox.pdmodel.font.PDType1Font
import java.io.ByteArrayOutputStream
import java.io.IOException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class PdfTextExtractorTest {
    private val extractor = PdfTextExtractor(RuntimeEnvironment.getApplication())

    @Test
    fun `keeps the cells of a table row on the same line`() {
        // Desenhado por coluna, como um PDF pode guardar: a ordem de leitura vem da posição.
        val pdf = pdfWith(
            Triple(90f, 700f, "1"),
            Triple(90f, 680f, "2"),
            Triple(145f, 700f, "12/03/2030"),
            Triple(145f, 680f, "19/03/2030"),
            Triple(207f, 700f, "Avaliação"),
            Triple(207f, 680f, "Revisão")
        )

        assertEquals(listOf("1 12/03/2030 Avaliação", "2 19/03/2030 Revisão"), extractor.extract(pdf).trim().lines())
    }

    @Test
    fun `fails with IOException when the file is not a PDF`() {
        assertThrows(IOException::class.java) { extractor.extract("<html>Sessão expirada</html>".toByteArray()) }
    }

    @Test
    fun `fails with IOException when the PDF needs a password`() {
        val pdf = PDDocument().use { document ->
            document.addPage(PDPage())
            document.protect(StandardProtectionPolicy("owner", "user", AccessPermission()))
            ByteArrayOutputStream().also(document::save).toByteArray()
        }

        assertThrows(IOException::class.java) { extractor.extract(pdf) }
    }

    private fun pdfWith(vararg cells: Triple<Float, Float, String>): ByteArray = PDDocument().use { document ->
        val page = PDPage().also(document::addPage)
        PDPageContentStream(document, page).use { content ->
            for ((x, y, text) in cells) {
                content.beginText()
                content.setFont(PDType1Font.HELVETICA, 8f)
                content.newLineAtOffset(x, y)
                content.showText(text)
                content.endText()
            }
        }
        ByteArrayOutputStream().also(document::save).toByteArray()
    }
}
