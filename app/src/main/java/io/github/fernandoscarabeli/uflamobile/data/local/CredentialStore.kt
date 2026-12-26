package io.github.fernandoscarabeli.uflamobile.data.local

import androidx.datastore.core.DataStore
import java.security.GeneralSecurityException
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable

/** Não é `data class` pra senha não aparecer no `toString`. */
class Credentials(val username: String, val password: String)

/** A senha só existe aqui cifrada. */
@Serializable
class EncryptedCredentials(val username: String, val iv: String, val password: String)

/** Dona da chave que cifra a senha. No aparelho, é o [KeystoreKey]. */
interface KeyProvider {
    @Throws(GeneralSecurityException::class)
    fun getOrCreate(): SecretKey

    @Throws(GeneralSecurityException::class)
    fun delete()
}

/** Guarda usuário e senha, com a senha cifrada em AES-GCM. */
class CredentialStore(private val store: DataStore<EncryptedCredentials?>, private val key: KeyProvider) {
    /** Usuário que está dentro do app, ou nulo. */
    val username: Flow<String?> = store.data.map { it?.username }.distinctUntilChanged()

    suspend fun save(credentials: Credentials) {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key.getOrCreate())
        cipher.updateAAD(credentials.username.encodeToByteArray())
        val password = cipher.doFinal(credentials.password.encodeToByteArray())
        val base64 = Base64.getEncoder()
        val encrypted = EncryptedCredentials(
            credentials.username,
            base64.encodeToString(cipher.iv),
            base64.encodeToString(password)
        )
        store.updateData { encrypted }
    }

    /** Nulo se ninguém entrou ou se o aparelho perdeu a chave. */
    suspend fun read(): Credentials? {
        val encrypted = store.data.first() ?: return null
        val base64 = Base64.getDecoder()
        return try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            val iv = GCMParameterSpec(TAG_BITS, base64.decode(encrypted.iv))
            cipher.init(Cipher.DECRYPT_MODE, key.getOrCreate(), iv)
            cipher.updateAAD(encrypted.username.encodeToByteArray())
            Credentials(encrypted.username, cipher.doFinal(base64.decode(encrypted.password)).decodeToString())
        } catch (_: GeneralSecurityException) {
            null
        }
    }

    suspend fun clear() {
        store.updateData { null }
        try {
            key.delete()
        } catch (_: GeneralSecurityException) {
            // A senha cifrada já foi apagada, e sem ela a chave não serve pra nada.
        }
    }

    private companion object {
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val TAG_BITS = 128
    }
}
