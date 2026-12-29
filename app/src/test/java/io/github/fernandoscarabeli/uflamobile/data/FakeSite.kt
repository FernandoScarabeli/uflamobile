package io.github.fernandoscarabeli.uflamobile.data

import java.time.LocalDate
import mockwebserver3.Dispatcher
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest

/** Um SIG e um Campus Virtual de mentira, com páginas fictícias. */
class FakeSite : AutoCloseable {
    private val server = MockWebServer()

    /** Troca a resposta de um pedido: [Request.target] pra resposta. */
    val overrides = mutableMapOf<String, MockResponse>()

    /** Períodos em que o aluno não tem matéria. */
    val emptyTerms = mutableSetOf<String>()

    /** Página do cardápio em cada dia. Os outros não têm. */
    val menus = mutableMapOf<LocalDate, String>()
    val requests = java.util.concurrent.ConcurrentLinkedQueue<Request>()

    class Request(val target: String, val fields: Map<String, String>, val cookie: String?)

    val sigUrl get() = server.url("/")
    val moodleUrl get() = server.url("/presencial/")

    init {
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse = respond(request)
        }
        server.start()
    }

    override fun close() = server.close()

    fun page(name: String): MockResponse = MockResponse(body = resource("sig/$name.html"))

    fun json(text: String): MockResponse = MockResponse(body = text)

    private fun respond(recorded: RecordedRequest): MockResponse {
        val fields = recorded.body?.utf8().orEmpty().split('&').filter { it.isNotEmpty() }.associate {
            decode(it.substringBefore('=')) to decode(it.substringAfter('='))
        }
        // As páginas do SIG se chamam index.php, então a do RU leva o nome da pasta.
        val path = if ("/utilizador/" in recorded.url.encodedPath) {
            "utilizador_ru.php"
        } else {
            recorded.url.encodedPath.substringAfterLast('/')
        }
        val target = listOfNotNull(recorded.method, path, recorded.url.query ?: fields["wsfunction"]).joinToString(" ")
        requests += Request(target, fields, recorded.headers["Cookie"])
        return overrides[target] ?: default(target, fields, recorded.headers["Cookie"])
    }

    private fun default(target: String, fields: Map<String, String>, cookie: String?): MockResponse = when {
        target == "GET index.php" -> page("login")

        target == "POST index.php" -> if (fields["login"] == USERNAME && fields["senha"] == PASSWORD) {
            MockResponse.Builder().addHeader(
                "Set-Cookie",
                "$SESSION; Path=/"
            ).body("<div id=conteudo>Central</div>").build()
        } else {
            page("login")
        }

        target == "POST token.php" -> json(
            if (fields["password"] == PASSWORD) {
                """{"token":"ficticio"}"""
            } else {
                """{"error":"Login inválido","errorcode":"invalidlogin"}"""
            }
        )

        fields["wstoken"] == "ficticio" -> json(resource("moodle/${fields["wsfunction"]}.json"))

        target == "POST consultar_cardapios.php" -> menu(fields)

        cookie != SESSION -> page("login")

        target == "GET utilizador_ru.php" -> page("ru")

        target == "GET disciplinas_cursadas.php" -> page("filtro")

        target == "POST disciplinas_cursadas.php" -> if (fields["cod_periodo_letivo"] in emptyTerms) {
            MockResponse(body = resource("sig/filtro.html").replace("token-do-filtro", "token-novo"))
        } else {
            page("disciplinas")
        }

        target.startsWith("GET notas_atividades.php") -> page("notas_" + target.substringAfter('='))

        target == "GET dados_matriz_curricular.php" -> page("matriz")

        target == "GET horario.php" -> page("horario")

        target == "GET progresso_curso.php" -> page("progresso")

        target == "GET dados_aluno.php" -> page("dados_aluno")

        target.startsWith("GET plano_aula.pdf.php") -> MockResponse(body = SYLLABUS)

        else -> MockResponse(code = 404)
    }

    private fun menu(fields: Map<String, String>): MockResponse {
        val (day, month, year) = listOf("dia", "mes", "ano").map { fields.getValue("data_$it") }
        val name = menus[LocalDate.of(year.toInt(), month.toInt(), day.toInt())] ?: "cardapio_vazio"
        val html = resource("sig/$name.html").replace("{dia}", day).replace("{mes}", month).replace("{ano}", year)
        return MockResponse(body = html)
    }

    private fun resource(name: String): String = checkNotNull(javaClass.getResource("/$name")) { name }.readText()
        .replace("https://sig.ufla.br/", sigUrl.toString())
        .replace("https://campusvirtual.ufla.br/presencial/", moodleUrl.toString())

    private fun decode(text: String) = java.net.URLDecoder.decode(text, "UTF-8")

    companion object {
        const val USERNAME = "aluno.ficticio"
        const val PASSWORD = "senha&fictícia"
        const val SYLLABUS = "plano fictício"
        private const val SESSION = "PHPSESSID=ficticia"
    }
}

/** Erro de [block], ou nulo se deu certo. */
suspend fun sourceErrorOf(block: suspend () -> Unit): SourceError? = try {
    block()
    null
} catch (e: SourceException) {
    e.error
}
