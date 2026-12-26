package io.github.fernandoscarabeli.uflamobile.data.local

import androidx.datastore.core.CorruptionException
import androidx.datastore.core.Serializer
import java.io.InputStream
import java.io.OutputStream
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/** Guarda um objeto como JSON num arquivo do DataStore. */
class JsonSerializer<T>(private val serializer: KSerializer<T>, override val defaultValue: T) : Serializer<T> {
    override suspend fun readFrom(input: InputStream): T = try {
        JSON.decodeFromString(serializer, input.readBytes().decodeToString())
    } catch (e: SerializationException) {
        throw CorruptionException("Arquivo ilegível", e)
    }

    override suspend fun writeTo(t: T, output: OutputStream) =
        output.write(JSON.encodeToString(serializer, t).encodeToByteArray())

    private companion object {
        val JSON = Json { ignoreUnknownKeys = true }
    }
}
