package io.github.fernandoscarabeli.uflamobile.data.local

import androidx.datastore.core.DataStoreFactory
import java.io.File
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.builtins.nullable
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** O Keystore só existe no aparelho; aqui a chave fica na memória. */
class MemoryKey : KeyProvider {
    private var key: SecretKey? = null

    override fun getOrCreate(): SecretKey =
        key ?: KeyGenerator.getInstance("AES").apply { init(256) }.generateKey().also { key = it }

    override fun delete() {
        key = null
    }
}

@RunWith(RobolectricTestRunner::class)
class CredentialStoreTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val file by lazy { File(folder.root, "credentials.json") }
    private val key = MemoryKey()

    private fun TestScope.newStore() = CredentialStore(
        DataStoreFactory.create(
            JsonSerializer(EncryptedCredentials.serializer().nullable, null),
            scope = backgroundScope
        ) { file },
        key
    )

    @Test
    fun `reads back what it saved, without the password in the file`() = runTest {
        val store = newStore()
        assertNull(store.read())

        store.save(Credentials("aluno", "senha-fictícia"))

        val credentials = store.read()!!
        assertEquals("aluno" to "senha-fictícia", credentials.username to credentials.password)
        assertFalse(file.readText().contains("senha-fict"))
        assertFalse(credentials.toString().contains("senha-fict"))
    }

    @Test
    fun `encrypts the same password differently each time`() = runTest {
        val store = newStore()
        store.save(Credentials("aluno", "senha"))
        val first = file.readText()
        store.save(Credentials("aluno", "senha"))

        assertNotEquals(first, file.readText())
    }

    @Test
    fun `forgets everything when cleared`() = runTest {
        val store = newStore()
        store.save(Credentials("aluno", "senha"))
        store.clear()

        assertNull(store.read())
        assertNull(store.username.first())
        assertFalse(file.readText().contains("aluno"))
    }

    @Test
    fun `is null when the device lost the key`() = runTest {
        val store = newStore()
        store.save(Credentials("aluno", "senha"))
        key.delete()

        assertNull(store.read())
    }
}
