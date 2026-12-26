package io.github.fernandoscarabeli.uflamobile.data.syllabus

import android.content.Context
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import java.io.IOException

class PdfTextExtractor(context: Context) {
    init {
        PDFBoxResourceLoader.init(context.applicationContext)
    }

    /** Texto do PDF com as células de cada linha de tabela lado a lado. */
    @Throws(IOException::class)
    fun extract(pdf: ByteArray): String = PDDocument.load(pdf).use { document ->
        PDFTextStripper().apply { sortByPosition = true }.getText(document)
    }
}
