package io.github.fernandoscarabeli.uflamobile.data.local

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.KeyStore
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey

/** Chave AES que nunca sai do Android Keystore. */
object KeystoreKey : KeyProvider {
    private const val PROVIDER = "AndroidKeyStore"
    private const val ALIAS = "credentials"
    private const val KEY_BITS = 256

    override fun getOrCreate(): SecretKey = keyStore().getKey(ALIAS, null) as SecretKey? ?: create()

    override fun delete() = keyStore().deleteEntry(ALIAS)

    private fun keyStore() = KeyStore.getInstance(PROVIDER).apply { load(null) }

    private fun create(): SecretKey {
        val purposes = KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        val spec = KeyGenParameterSpec.Builder(ALIAS, purposes)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(KEY_BITS)
            .build()
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, PROVIDER).run {
            init(spec)
            generateKey()
        }
    }
}
