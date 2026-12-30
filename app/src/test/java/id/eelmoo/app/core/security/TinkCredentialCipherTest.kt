package id.eelmoo.app.core.security

import com.google.crypto.tink.Aead
import com.google.crypto.tink.KeysetHandle
import com.google.crypto.tink.aead.AeadConfig
import com.google.crypto.tink.aead.AeadKeyTemplates
import id.eelmoo.app.data.prefs.SecureCredentialStoreImpl
import java.io.File
import java.nio.file.Files
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

class TinkCredentialCipherTest {
    private lateinit var cipher: TinkCredentialCipher

    @Before
    fun setUp() {
        AeadConfig.register()
        val keyset = KeysetHandle.generateNew(AeadKeyTemplates.AES256_GCM)
        cipher = TinkCredentialCipher.forTesting(keyset.getPrimitive(Aead::class.java))
    }

    @Test
    fun roundTrip() {
        val plaintext = "password-rahasia"

        val ciphertext = cipher.encrypt(plaintext)

        assertEquals(plaintext, cipher.decrypt(ciphertext))
    }

    @Test
    fun encryptionUsesRandomNonce() {
        val plaintext = "password-rahasia"

        assertNotEquals(cipher.encrypt(plaintext), cipher.encrypt(plaintext))
    }

    @Test
    fun blankShortAndLongValuesRoundTrip() {
        listOf("", "a", "x".repeat(10_000)).forEach { plaintext ->
            assertEquals(plaintext, cipher.decrypt(cipher.encrypt(plaintext)))
        }
    }

    @Test
    fun tamperedCiphertextReturnsNull() {
        val ciphertext = cipher.encrypt("password-rahasia")
        val tampered = ciphertext.dropLast(4) + "AAAA"

        assertNull(cipher.decrypt(tampered))
        assertNull(cipher.decrypt("not-base64!"))
    }

    @Test
    fun secureStoreClearsUnreadableCiphertext() = runTest {
        val file = File(
            Files.createTempDirectory("eelmoo-secure-").toFile(),
            "secure_credentials.preferences_pb",
        )
        val store = SecureCredentialStoreImpl(
            file,
            object : CredentialCipher {
                override fun encrypt(plaintext: String): String = "unreadable"
                override fun decrypt(ciphertext: String): String? = null
            },
        )

        store.save("21083010001", "password")

        assertNull(store.read())
        assertFalse(store.hasCredentials.first())
    }
}
