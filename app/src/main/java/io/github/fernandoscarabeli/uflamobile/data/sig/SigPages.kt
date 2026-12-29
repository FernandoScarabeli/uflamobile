package io.github.fernandoscarabeli.uflamobile.data.sig

import io.github.fernandoscarabeli.uflamobile.data.SourceError
import io.github.fernandoscarabeli.uflamobile.data.SourceException
import io.github.fernandoscarabeli.uflamobile.domain.Assessment
import io.github.fernandoscarabeli.uflamobile.domain.ClassSession
import io.github.fernandoscarabeli.uflamobile.domain.CourseProgress
import io.github.fernandoscarabeli.uflamobile.domain.DayMenu
import io.github.fernandoscarabeli.uflamobile.domain.Meal
import io.github.fernandoscarabeli.uflamobile.domain.Requirement
import io.github.fernandoscarabeli.uflamobile.domain.TermCra
import io.github.fernandoscarabeli.uflamobile.domain.dishesOf
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element

/** Formulário pronto pra enviar. */
internal class SigForm(val action: String, val fields: Map<String, String>)

/** Uma linha da página "Disciplinas Cursadas ou em Andamento". */
internal data class SubjectRow(
    val enrollmentId: String,
    val code: String,
    val name: String,
    val classGroup: String,
    val officialGrade: Double?,
    val gradesUrl: String,
    val syllabusUrl: String?
)

/** Lê o HTML do SIG. Página fora do formato esperado vira [SourceError.UNREADABLE]. */
internal object SigPages {
    fun hasLoginForm(page: Document): Boolean = page.selectFirst(PASSWORD_INPUT) != null

    fun loginForm(page: Document, username: String, password: String): SigForm {
        val form = page.select("form").firstOrNull { it.selectFirst(PASSWORD_INPUT) != null }
            ?: unreadable("formulário de login")
        val passwordName = form.selectFirst(PASSWORD_INPUT)!!.attr("name")
        val usernameName = (form.selectFirst("input[name=login]") ?: form.selectFirst("input[type=text]"))?.attr("name")
        if (passwordName.isEmpty() || usernameName.isNullOrEmpty()) unreadable("campos do login")
        return SigForm(
            form.absUrl("action"),
            form.fixedFields() + mapOf(usernameName to username, passwordName to password)
        )
    }

    /** Filtro que o SIG já traz com o período atual marcado. */
    fun currentTermForm(page: Document): SigForm {
        val form = page.termForm() ?: unreadable("filtro de período")
        return form.forTerm(form.selectedTerm())
    }

    /** O mesmo filtro no período anterior ao marcado. Nulo se não houver. */
    fun previousTermForm(page: Document): SigForm? {
        val form = page.termForm() ?: unreadable("filtro de período")
        return form.selectedTerm().previousElementSibling()?.let { form.forTerm(it) }
    }

    fun subjects(page: Document): List<SubjectRow> {
        val table = page.selectFirst("table#tabela_disciplinas_cursadas")
        if (table == null) {
            // Sem matéria no período, o SIG mostra só o filtro.
            return if (page.termForm() != null) emptyList() else unreadable("tabela de disciplinas")
        }
        return table.select("tbody > tr").mapNotNull { row ->
            val cells = row.select("> td")
            val gradesUrl = row.selectFirst("a[title=Notas Parciais]")?.absUrl("href")
            if (cells.size < SUBJECT_COLUMNS || gradesUrl.isNullOrEmpty()) return@mapNotNull null
            val title = cells[0].text()
            SubjectRow(
                enrollmentId = gradesUrl.substringAfter("cod_matricula_oferta_disciplina=").substringBefore('&'),
                code = title.substringBefore(" - ").trim(),
                name = title.substringAfter(" - ").trim(),
                classGroup = cells[1].text(),
                officialGrade = cells[RECOVERED_GRADE_COLUMN].number() ?: cells[GRADE_COLUMN].number(),
                gradesUrl = gradesUrl,
                syllabusUrl = row.selectFirst("a[title=Plano de Ensino]")?.absUrl("href")?.ifEmpty { null }
            )
        }
    }

    /** Vazio se o professor ainda não montou a tabela de notas. */
    fun assessments(page: Document): List<Assessment> {
        val table = page.selectFirst("table#tabela_notas")
            ?: return if (page.selectFirst("#conteudo") != null) emptyList() else unreadable("notas parciais")
        val rows = table.select("tr")
        val headers = rows.firstOrNull { it.selectFirst(ASSESSMENT_HEADER) != null }?.children() ?: return emptyList()

        fun row(label: String) = rows.firstOrNull { it.label().startsWith(label) }?.children()
        val weights = row("Pesos:") ?: unreadable("pesos")
        val grades = row("Notas:") ?: unreadable("notas")
        val dates = row("Data da Avaliação:")
        val releases = row("Data de Divulgação")
        val absences = row("Faltas")

        return headers.withIndex().filter { (_, header) -> header.`is`(ASSESSMENT_HEADER) }.map { (column, header) ->
            Assessment(
                name = header.selectFirst("abbr")?.attr("title")?.trim()?.ifEmpty { null } ?: header.text(),
                weightPercent = weights.getOrNull(column)?.number() ?: unreadable("peso"),
                grade = grades.getOrNull(column)?.number(),
                absentClassHours = absences?.getOrNull(column)?.number()?.toInt() ?: 0,
                sigDate = dates?.getOrNull(column)?.text()?.let(::dateOrNull),
                // "20/03/2030 - 10:00:00"
                gradeReleasedOn = releases?.getOrNull(column)?.text()?.substringBefore(" ")?.let(::dateOrNull)
            )
        }
    }

    /** Créditos de cada matéria, pelo código. */
    fun credits(page: Document): Map<String, Int> {
        val credits = page.select("table.tabela tr").mapNotNull { row ->
            val cells = row.select("> td")
            val code = cells.firstOrNull()?.text().orEmpty()
            val value = cells.getOrNull(2)?.text()?.toIntOrNull()
            if (value != null && SUBJECT_CODE.matches(code)) code to value else null
        }
        return credits.toMap().ifEmpty { unreadable("créditos da matriz curricular") }
    }

    fun classes(page: Document): List<ClassSession> {
        val table = page.selectFirst("table.horario")
            ?: return if (page.selectFirst("#conteudo") != null) emptyList() else unreadable("tabela de horário")
        return table.select("tbody > tr").flatMap { row ->
            row.children().drop(1).zip(WEEK).flatMap { (cell, day) ->
                cell.select("div.quadro_horario").map { classSession(it, day) }
            }
        }
            // Uma aula de 1h40 ocupa duas linhas da tabela.
            .distinct()
            .sortedWith(compareBy({ it.dayOfWeek }, { it.start }))
    }

    /** A página "Progresso no Curso". A previsão de formatura fica em outra, em [expectedEnd]. */
    fun progress(page: Document): CourseProgress {
        val rows = page.select("table#tabela_dados_academicos tr").map { it.select("> td") }.filter { it.isNotEmpty() }

        fun hours(cells: List<Element>, name: String): Requirement {
            val (done, ongoing, _, required) = cells.drop(1).map {
                it.number()?.toInt() ?: unreadable("horas do curso")
            }
            return Requirement(name, done, ongoing, required)
        }

        fun total(label: String): Requirement? =
            rows.firstOrNull { it.size == HOURS_COLUMNS && it[0].text().startsWith(label) }?.let { hours(it, "") }

        /** Atividades não têm "Matriculado". O curso que não exige mostra 0. */
        fun activities(label: String): Requirement? {
            val cells =
                rows.firstOrNull { it.size == ACTIVITY_COLUMNS && it[0].text().startsWith(label) } ?: return null
            val required = cells[2].number()?.toInt() ?: return null
            return Requirement("", cells[1].number()?.toInt() ?: 0, 0, required).takeIf { required > 0 }
        }
        return CourseProgress(
            studentName = page.field("Nome") ?: unreadable("nome do aluno"),
            enrollmentNumber = page.field("Matrícula") ?: unreadable("matrícula"),
            // "G014 - Sistemas de Informação (Bacharelado)"
            course = page.field("Curso")?.substringAfter(" - ")?.substringBeforeLast(" (") ?: unreadable("curso"),
            period = page.field("Período"),
            percentDone = page.field("Percentual da Matriz Curricular Concluído")?.let(::numberOrNull)
                ?: unreadable("progresso no curso"),
            mandatory = total("Obrigatória") ?: unreadable("horas obrigatórias"),
            electives = total("Eletiva") ?: unreadable("horas eletivas"),
            electiveGroups = rows.filter { it.size == HOURS_COLUMNS && it[0].text().startsWith("Subgrupo") }
                // "Subgrupo A: Computação"
                .map { hours(it, it[0].text().substringAfter(": ")) },
            internship = total("Estágio")?.takeIf { it.required > 0 },
            complementary = activities("Atividades Acadêmico"),
            extension = activities("Atividades Curriculares de Extensão"),
            cra = page.field("CRA Geral")?.let(::numberOrNull),
            craByTerm = page.select("table.tabela tr").mapNotNull { row ->
                val cells = row.select("> td")
                val term = cells.firstOrNull()?.text()?.takeIf(TERM::matches) ?: return@mapNotNull null
                cells.getOrNull(1)?.number()?.let { TermCra(term, it) }
            }
        )
    }

    /** "2028/1", da página "Dados de Aluno". */
    fun expectedEnd(page: Document): String? =
        page.field("Semestre Letivo de Previsão de Término")?.takeIf(TERM::matches)

    /** O cardápio do RU em [day]. Só vale se a página for mesmo desse dia. */
    fun menu(page: Document, day: LocalDate): DayMenu {
        // Fora dos anos da lista, como na virada do ano, o SIG troca a lista por um campo de texto.
        val shownDay = listOf("dia", "mes", "ano").map {
            page.selectFirst(
                "select[name=data_$it] option[selected], input[name=data_$it]"
            )?.attr("value")?.toIntOrNull()
        }
        if (shownDay != listOf(day.dayOfMonth, day.monthValue, day.year)) unreadable("dia do cardápio")
        val content = page.selectFirst("div.lista.dados") ?: unreadable("cardápio")
        val table = content.selectFirst("table.tabela")
            ?: return if (content.text().startsWith("Nenhum")) DayMenu(day) else unreadable("tabela do cardápio")
        val meals = table.select("thead tr").last()?.select("> th")?.map { it.text() }.orEmpty()
        val rows = table.select("tbody > tr")

        fun meal(name: String): Meal? {
            val column = meals.indexOf(name).takeIf { it >= 0 } ?: return null

            fun dishes(label: String) = rows.firstOrNull { it.label().startsWith(label) }
                ?.select("> td")?.getOrNull(column)?.wholeText()?.let(::dishesOf).orEmpty()
            return Meal(
                main = dishes("Prato Proteico"),
                vegetarian = dishes("Prato Vegetariano"),
                vegan = dishes("Prato Vegano"),
                side = dishes("Guarnição"),
                salad = dishes("Salada"),
                base = dishes("Prato Base")
            ).takeIf { it != Meal() }
        }
        val menu = DayMenu(day, meal("Almoço"), meal("Jantar"))
        // Tabela sem nenhum prato conhecido é página que mudou, e não dia sem cardápio.
        if (menu.meals.isEmpty()) unreadable("pratos do cardápio")
        return menu
    }

    /** Créditos do RU. Nulo se o aluno não tiver cadastro lá. */
    fun restaurantCredits(page: Document): Int? {
        val table = page.selectFirst("table#tabela_utilizador_ru")
            ?: return if (page.selectFirst("#conteudo") != null) null else unreadable("créditos do RU")
        val column = table.select("thead th").indexOfFirst { CREDITS_HEADER.matches(it.text()) }
        val rows = table.select("tbody > tr").map { it.select("> td") }.filter { it.size > 1 }
        val row = rows.firstOrNull { cells -> cells.any { it.text() == "Ativo" } } ?: rows.firstOrNull() ?: return null
        return row.getOrNull(column)?.number()?.toInt() ?: unreadable("saldo do RU")
    }

    /** O texto depois do rótulo, em `<p><strong>Rótulo:</strong> texto</p>`. */
    private fun Document.field(label: String): String? = select("p:has(> strong)").firstOrNull {
        it.selectFirst("strong")!!.text() == "$label:"
    }?.ownText()?.ifEmpty { null }

    private fun classSession(box: Element, day: DayOfWeek): ClassSession {
        val subject = box.selectFirst("strong abbr") ?: unreadable("matéria no horário")
        // "Sistemas Distribuídos / 21:00:00 - 22:40:00"
        val title = subject.attr("title")
        val (start, end) = CLASS_HOURS.find(title)?.destructured ?: unreadable("horário da aula")
        val room = box.select("> abbr").getOrNull(1)
        val roomName = room?.text().orEmpty()
        return ClassSession(
            subjectCode = subject.text(),
            subjectName = title.substringBeforeLast(" / ").trim(),
            classGroup = box.ownText().substringAfter('(', "").substringBefore(')'),
            dayOfWeek = day,
            start = LocalTime.parse(start),
            end = LocalTime.parse(end),
            room = roomName,
            roomDescription = room?.attr("title")
                ?.removePrefix("$roomName - ")
                ?.replace(ROOM_CAPACITY, "")
                ?.trim()
                ?.ifEmpty { null }
        )
    }

    /** O texto da primeira célula. Vazio se a linha não tiver nenhuma. */
    private fun Element.label(): String = firstElementChild()?.text().orEmpty()

    private fun Document.termForm(): Element? = selectFirst("form:has(select[name=cod_periodo_letivo])")

    private fun Element.selectedTerm(): Element =
        selectFirst("select[name=cod_periodo_letivo] option[selected]") ?: unreadable("período atual")

    private fun Element.forTerm(term: Element) =
        SigForm(absUrl("action"), fixedFields() + ("cod_periodo_letivo" to term.attr("value")))

    private fun Element.fixedFields(): Map<String, String> =
        select("input[type=hidden], input[type=submit]").filter { it.hasAttr("name") }
            .associate { it.attr("name") to it.attr("value") }

    /** "18,6" e "30%". Nulo se estiver vazio, com "-" ou com o relógio de "Aguarde". */
    private fun Element.number(): Double? = numberOrNull(text())

    private fun numberOrNull(text: String): Double? = text.removeSuffix("%").trim().replace(',', '.').toDoubleOrNull()

    private fun dateOrNull(text: String): LocalDate? = try {
        LocalDate.parse(text, DATE_FORMAT)
    } catch (_: DateTimeParseException) {
        null
    }

    private fun unreadable(what: String): Nothing =
        throw SourceException(SourceError.UNREADABLE, "Não encontrei no SIG: $what")

    private const val PASSWORD_INPUT = "input[type=password]"
    private const val ASSESSMENT_HEADER = "th[id~=^coluna_n\\d+$]"
    private const val GRADE_COLUMN = 5
    private const val RECOVERED_GRADE_COLUMN = 6
    private const val SUBJECT_COLUMNS = 7
    private const val HOURS_COLUMNS = 5
    private const val ACTIVITY_COLUMNS = 3

    /** Esta página mistura duas codificações, e o "é" pode chegar trocado. */
    private val CREDITS_HEADER = Regex("Cr.ditos")
    private val TERM = Regex("\\d{4}/\\d")
    private val SUBJECT_CODE = Regex("[A-Z]{3}\\d{3}")
    private val CLASS_HOURS = Regex("(\\d{2}:\\d{2}):\\d{2} - (\\d{2}:\\d{2}):\\d{2}")
    private val ROOM_CAPACITY = Regex("\\(Capacidade[^)]*\\)")
    private val DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy")
    private val WEEK = listOf(DayOfWeek.SUNDAY) + DayOfWeek.entries.dropLast(1)
}
