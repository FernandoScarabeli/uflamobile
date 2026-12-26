package io.github.fernandoscarabeli.uflamobile.data.syllabus

import io.github.fernandoscarabeli.uflamobile.domain.MakeUpExam
import io.github.fernandoscarabeli.uflamobile.domain.Syllabus
import io.github.fernandoscarabeli.uflamobile.domain.SyllabusAssessment
import java.text.Normalizer
import java.time.DateTimeException
import java.time.LocalDate

/**
 * Lê o texto do plano de ensino do SIG.
 *
 * Na dúvida, não afirma: a avaliação fica sem data e, se houver, com sugestões.
 */
object SyllabusParser {
    /** Nulo se o texto não for de um plano de ensino do SIG. */
    fun parse(text: String): Syllabus? {
        val lines = text.lines().map { it.replace(WHITESPACE, " ").trim() }.filter { it.isNotEmpty() }
        val assessmentsStart = lines.indexOfFirst { it.startsWith(ASSESSMENTS_LABEL) }
        if (assessmentsStart < 0) return null

        val assessmentsText = lines
            .drop(assessmentsStart)
            .takeWhile { !it.startsWith(SYLLABUS_CONTENT_LABEL) }
            .joinToString(" ")
            .removePrefix(ASSESSMENTS_LABEL)
        val schedule = parseSchedule(lines)

        return Syllabus(
            assessments = ASSESSMENT.findAll(assessmentsText).map { match ->
                val (name, weight) = match.destructured
                datedAssessment(name.trim(), weight.replace(',', '.').toDouble(), schedule)
            }.toList(),
            makeUpExams = schedule.flatMap { entry ->
                entry.topics.filter(::isMakeUpExam).map { MakeUpExam(displayName(it), entry.date) }
            }
        )
    }

    private data class ScheduleEntry(val date: LocalDate, val description: String) {
        /** "Entrega dos Trabalhos + Prova (sala 3)" vira dois assuntos. */
        val topics: List<String> = splitTopics(description)
    }

    private fun parseSchedule(lines: List<String>): List<ScheduleEntry> {
        val start = lines.indexOfFirst { it.startsWith(SCHEDULE_LABEL) }
        if (start < 0) return emptyList()

        val entries = mutableListOf<ScheduleEntry>()
        for (line in lines.drop(start + 1)) {
            val row = SCHEDULE_ROW.matchEntire(line)
            val previous = entries.lastOrNull()
            if (row == null) {
                // Descrição que quebrou em mais de uma linha.
                if (previous != null) entries[entries.lastIndex] = previous.append(line)
                continue
            }
            val (day, month, year, description) = row.destructured
            val date = dateOrNull(year.toInt(), month.toInt(), day.toInt()) ?: continue
            if (previous != null && previous.date == date && hasOpenParenthesis(previous.description)) {
                // Professor que continua a mesma frase na linha seguinte da tabela.
                entries[entries.lastIndex] = previous.append(description)
            } else {
                entries += ScheduleEntry(date, description)
            }
        }
        return entries
    }

    private fun ScheduleEntry.append(text: String) = ScheduleEntry(date, "$description $text")

    private fun datedAssessment(name: String, weight: Double, schedule: List<ScheduleEntry>): SyllabusAssessment {
        val exactDates = schedule
            .filter { entry -> entry.topics.any { isSameAssessment(name, it) } }
            .map { it.date }
            .distinct()
        val candidates = exactDates.ifEmpty { datesMentioning(name, schedule) }
        return SyllabusAssessment(
            name = name,
            weightPercent = weight,
            date = exactDates.singleOrNull(),
            // Aparecer em quase toda aula, como "ANP", não ajuda a escolher.
            suggestedDates = if (exactDates.size == 1 || candidates.size > MAX_SUGGESTIONS) emptyList() else candidates
        )
    }

    private fun isSameAssessment(name: String, topic: String): Boolean {
        val nameWords = words(withoutParentheses(name))
        val topicText = withoutParentheses(topic)
        if (nameWords == words(topicText) || nameWords == words(topicText.substringBefore(','))) return true

        // "Parte 2: arquitetura de microsserviços" e "Parte 2: arquitetura" são a mesma, por causa do número.
        val nameHead = words(withoutParentheses(name).substringBefore(':'))
        return nameHead.any { it.isNumber() } && nameHead == words(topicText.substringBefore(':'))
    }

    private fun datesMentioning(name: String, schedule: List<ScheduleEntry>): List<LocalDate> {
        val nameKeys = keywords(withoutParentheses(name).substringBefore(':'))
        if (nameKeys.isEmpty()) return emptyList()

        val mentions = schedule.flatMap { entry ->
            entry.topics
                .filter { !isMakeUpExam(it) && keywords(it).containsAll(nameKeys) }
                .map { topic -> topic to (deadlineIn(topic, entry.date) ?: entry.date) }
        }
        val deliveries = mentions.filter { (topic, _) -> keywords(topic).any { it in DELIVERY_WORDS } }
        return deliveries.ifEmpty { mentions }.map { it.second }.distinct()
    }

    /** "Questionário - até 19/10", numa aula de agosto, vence em outubro. */
    private fun deadlineIn(topic: String, classDate: LocalDate): LocalDate? {
        val (day, month) = DEADLINE.find(topic)?.destructured ?: return null
        val date = dateOrNull(classDate.year, month.toInt(), day.toInt()) ?: return null
        return if (date < classDate) date.plusYears(1) else date
    }

    private fun isMakeUpExam(topic: String): Boolean {
        val topicWords = words(withoutParentheses(topic))
        return topicWords.firstOrNull() in EXAM_WORDS &&
            topicWords.any { word -> MAKE_UP_PREFIXES.any(word::startsWith) }
    }

    private fun displayName(topic: String) = withoutParentheses(topic).trim(' ', '.', ';', ',', '-')

    private fun splitTopics(description: String): List<String> {
        val topics = mutableListOf(StringBuilder())
        var depth = 0
        for (char in description) {
            when (char) {
                '(' -> depth++
                ')' -> depth = maxOf(0, depth - 1)
            }
            if (depth == 0 && char in TOPIC_SEPARATORS) topics += StringBuilder() else topics.last().append(char)
        }
        return topics.map { it.trim().toString() }.filter { it.isNotEmpty() }
    }

    private fun hasOpenParenthesis(text: String) = text.count { it == '(' } > text.count { it == ')' }

    private fun withoutParentheses(text: String) = text.replace(PARENTHESES, " ")

    /** Palavras sem acento, em minúsculas e com número romano trocado: "PROVA II" e "Prova 2" ficam iguais. */
    private fun words(text: String): List<String> = Normalizer.normalize(text, Normalizer.Form.NFD)
        .replace(ACCENTS, "")
        .lowercase()
        .split(NOT_ALPHANUMERIC)
        .filter { it.isNotEmpty() }
        .map { ROMAN_NUMERALS[it] ?: it }

    private fun keywords(text: String): Set<String> = words(text)
        .filterNot { it.isNumber() || it in STOP_WORDS }
        .mapTo(mutableSetOf()) { it.removeSuffix("s") }

    private fun String.isNumber() = all(Char::isDigit)

    private fun dateOrNull(year: Int, month: Int, day: Int): LocalDate? = try {
        LocalDate.of(year, month, day)
    } catch (_: DateTimeException) {
        null
    }

    private const val ASSESSMENTS_LABEL = "Atividades Avaliativas:"
    private const val SYLLABUS_CONTENT_LABEL = "Dados da Ementa"
    private const val SCHEDULE_LABEL = "Cronograma de Atividades"
    private const val MAX_SUGGESTIONS = 5
    private const val TOPIC_SEPARATORS = ";+"

    private val WHITESPACE = Regex("[\\s\\u00a0]+")
    private val ASSESSMENT = Regex("([^;]+?):\\s*(\\d+(?:[.,]\\d+)?)\\s*%")
    private val SCHEDULE_ROW = Regex("\\d+ (\\d{2})/(\\d{2})/(\\d{4}) ?(.*)")
    private val DEADLINE = Regex("(?i)\\bat[ée]\\s+(\\d{1,2})/(\\d{1,2})")
    private val PARENTHESES = Regex("\\([^)]*\\)?")
    private val ACCENTS = Regex("\\p{Mn}+")
    private val NOT_ALPHANUMERIC = Regex("[^a-z0-9]+")
    private val ROMAN_NUMERALS = mapOf("i" to "1", "ii" to "2", "iii" to "3", "iv" to "4", "v" to "5", "vi" to "6")
    private val STOP_WORDS = setOf("a", "o", "e", "de", "do", "da", "dos", "das", "em", "no", "na", "para")
    private val EXAM_WORDS = setOf("prova", "avaliacao", "exame")
    private val MAKE_UP_PREFIXES = listOf("adicional", "recup", "substitutiv", "chamada")
    private val DELIVERY_WORDS = setOf("entrega", "apresentacao", "entrevista", "defesa", "ate")
}
