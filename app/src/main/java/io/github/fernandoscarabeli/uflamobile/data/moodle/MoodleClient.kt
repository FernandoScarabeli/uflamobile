package io.github.fernandoscarabeli.uflamobile.data.moodle

import io.github.fernandoscarabeli.uflamobile.data.SourceError
import io.github.fernandoscarabeli.uflamobile.data.SourceException
import io.github.fernandoscarabeli.uflamobile.data.newHttpClient
import io.github.fernandoscarabeli.uflamobile.data.postForm
import io.github.fernandoscarabeli.uflamobile.domain.Delivery
import io.github.fernandoscarabeli.uflamobile.domain.DueDate
import io.github.fernandoscarabeli.uflamobile.domain.Material
import io.github.fernandoscarabeli.uflamobile.domain.findSubjectCode
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import org.jsoup.parser.Parser

/** Uma sessão no Campus Virtual, pela mesma API do app oficial do Moodle. Chame [signIn] antes do resto. */
class MoodleClient(private val baseUrl: HttpUrl = "https://campusvirtual.ufla.br/presencial/".toHttpUrl()) {
    private val http = newHttpClient()
    private val slots = Semaphore(MAX_PARALLEL_REQUESTS)
    private var token = ""

    suspend fun signIn(username: String, password: String) {
        val answer = http.postForm(
            url("login/token.php"),
            mapOf("username" to username, "password" to password, "service" to "moodle_mobile_app")
        ).parse(TokenAnswer.serializer())
        token = answer.token ?: throw SourceException(
            if (answer.errorcode == "invalidlogin") SourceError.REJECTED else SourceError.UNAVAILABLE,
            "Campus Virtual não deu acesso: ${answer.errorcode}"
        )
    }

    /** Entregas com prazo de [now] em diante. */
    suspend fun fetchDeliveries(now: Instant): List<Delivery> = call(
        "core_calendar_get_action_events_by_timesort",
        EventList.serializer(),
        mapOf("timesortfrom" to now.epochSecond.toString(), "limitnum" to MAX_EVENTS.toString())
    ).events.map { event ->
        val due = Instant.ofEpochSecond(event.timesort).atZone(CAMPUS_ZONE)
        Delivery(
            id = event.id,
            title = plainText(event.activityname ?: event.name),
            subjectCode = event.course?.subjectCode,
            due = DueDate(due.toLocalDate(), due.toLocalTime()),
            url = event.url?.takeIf(::isOwnUrl)
        )
    }

    /** Materiais das matérias do período mais recente. */
    suspend fun fetchMaterials(): List<Material> = coroutineScope {
        val userId = call("core_webservice_get_site_info", SiteInfo.serializer()).userid
        val courses = call(
            "core_enrol_get_users_courses",
            ListSerializer(Course.serializer()),
            mapOf("userid" to userId.toString())
        )
        val currentTerm = courses.filter { it.subjectCode != null }.mapNotNull { it.term }.maxOrNull()
        courses
            .filter { it.term == currentTerm }
            .mapNotNull { course -> course.subjectCode?.let { code -> async { fetchMaterials(course.id, code) } } }
            .awaitAll()
            .flatten()
    }

    private suspend fun fetchMaterials(courseId: Long, subjectCode: String): List<Material> = call(
        "core_course_get_contents",
        ListSerializer(Section.serializer()),
        mapOf("courseid" to courseId.toString())
    ).flatMap { section ->
        section.modules
            .filter { it.modname in MATERIAL_TYPES && it.uservisible && it.url != null && isOwnUrl(it.url) }
            .map { Material(it.id, plainText(it.name), subjectCode, plainText(section.name), it.url!!) }
    }

    private suspend fun <T> call(
        function: String,
        serializer: KSerializer<T>,
        parameters: Map<String, String> = emptyMap()
    ): T {
        val fields = mapOf("wstoken" to token, "wsfunction" to function, "moodlewsrestformat" to "json") + parameters
        val body = slots.withPermit { http.postForm(url("webservice/rest/server.php"), fields) }
        // Um erro do Moodle vem com status 200, no lugar da resposta.
        val error = (body.parse(JsonElement.serializer()) as? JsonObject)?.get("errorcode")
        if (error != null) {
            val expired = error.toString().contains("invalidtoken")
            throw SourceException(
                if (expired) SourceError.SESSION_EXPIRED else SourceError.UNAVAILABLE,
                "$function: $error"
            )
        }
        return body.parse(serializer)
    }

    private fun <T> String.parse(serializer: KSerializer<T>): T = try {
        JSON.decodeFromString(serializer, this)
    } catch (_: SerializationException) {
        // Sem a causa: a mensagem dela traz um pedaço da resposta.
        throw SourceException(SourceError.UNREADABLE, "Resposta desconhecida do Campus Virtual")
    }

    private fun url(path: String): HttpUrl = baseUrl.newBuilder().addPathSegments(path).build()

    private fun isOwnUrl(address: String) = address.startsWith(baseUrl.toString())

    /** O nome curto é como "ABC123-2030/1--10A-14A". */
    private val Course.subjectCode: String? get() = findSubjectCode(shortname)

    private val Course.term: String? get() = TERM.find(shortname)?.value

    @Serializable
    private class TokenAnswer(val token: String? = null, val errorcode: String? = null)

    @Serializable
    private class SiteInfo(val userid: Long)

    @Serializable
    private class EventList(val events: List<Event>)

    @Serializable
    private class Event(
        val id: Long,
        val name: String,
        val activityname: String? = null,
        val timesort: Long,
        val course: Course? = null,
        val url: String? = null
    )

    @Serializable
    private class Course(val id: Long, val shortname: String = "")

    @Serializable
    private class Section(val name: String = "", val modules: List<Module> = emptyList())

    @Serializable
    private class Module(
        val id: Long,
        val name: String,
        val modname: String,
        val url: String? = null,
        val uservisible: Boolean = true
    )

    private companion object {
        /** O maior valor que o Moodle aceita. */
        const val MAX_EVENTS = 50
        const val MAX_PARALLEL_REQUESTS = 3
        val TERM = Regex("\\d{4}/\\d")
        val CAMPUS_ZONE: ZoneId = ZoneId.of("America/Sao_Paulo")
        val MATERIAL_TYPES = setOf("resource", "folder", "url", "page", "book")
        val JSON = Json {
            ignoreUnknownKeys = true
            coerceInputValues = true
        }

        /** O Moodle manda "P&amp;D" no lugar de "P&D". */
        fun plainText(text: String): String = Parser.unescapeEntities(text, false).trim()
    }
}
