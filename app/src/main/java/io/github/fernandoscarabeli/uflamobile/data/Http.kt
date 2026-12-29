package io.github.fernandoscarabeli.uflamobile.data

import java.io.IOException
import java.time.Duration
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.FormBody
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.coroutines.executeAsync

/** Por que o SIG ou o Campus Virtual não atualizou. */
enum class SourceError {
    /** Sem internet, ou o site não respondeu. */
    OFFLINE,

    /** O site respondeu com erro. */
    UNAVAILABLE,

    /** Usuário ou senha recusados. */
    REJECTED,

    /** O site pediu login de novo no meio da atualização. */
    SESSION_EXPIRED,

    /** A página veio num formato que o app não conhece. */
    UNREADABLE
}

/** A mensagem é técnica e nunca leva dado do aluno. */
class SourceException(val error: SourceError, message: String) : IOException(message)

/** As conexões são de todos. Criar isso a cada atualização deixaria conexões e threads sobrando por minutos. */
private val sharedClient: OkHttpClient = OkHttpClient.Builder()
    .connectTimeout(Duration.ofSeconds(20))
    .readTimeout(Duration.ofSeconds(30))
    // Nunca sai de https pra http no meio do caminho.
    .followSslRedirects(false)
    .addInterceptor { chain ->
        chain.proceed(chain.request().newBuilder().header("User-Agent", USER_AGENT).build())
    }
    .build()

/** Um cliente por atualização: os cookies da sessão ficam só na memória e somem com ele. */
fun newHttpClient(): OkHttpClient = sharedClient.newBuilder().cookieJar(MemoryCookieJar()).build()

internal suspend fun OkHttpClient.getBytes(url: HttpUrl): ByteArray = fetch(Request.Builder().url(url).build())

internal suspend fun OkHttpClient.getText(url: HttpUrl): String = getBytes(url).decodeToString()

internal suspend fun OkHttpClient.postForm(url: HttpUrl, fields: Map<String, String>): String {
    val form = FormBody.Builder().apply { fields.forEach { (name, value) -> add(name, value) } }.build()
    return fetch(Request.Builder().url(url).post(form).build()).decodeToString()
}

private suspend fun OkHttpClient.fetch(request: Request): ByteArray = newCall(request).executeAsync().use { response ->
    if (!response.isSuccessful) {
        throw SourceException(SourceError.UNAVAILABLE, "HTTP ${response.code} em ${request.url.encodedPath}")
    }
    withContext(Dispatchers.IO) { response.body.bytes() }
}

private class MemoryCookieJar : CookieJar {
    private val cookies = mutableListOf<Cookie>()

    @Synchronized
    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
        for (cookie in cookies) {
            this.cookies.removeAll {
                it.name == cookie.name && it.domain == cookie.domain && it.path == cookie.path
            }
            this.cookies += cookie
        }
    }

    @Synchronized
    override fun loadForRequest(url: HttpUrl): List<Cookie> {
        cookies.removeAll { it.expiresAt < System.currentTimeMillis() }
        return cookies.filter { it.matches(url) }
    }
}

private const val USER_AGENT = "Mozilla/5.0 (Linux; Android) UFLAmobile"
