package id.eelmoo.app.core.security

import android.content.Context
import com.google.crypto.tink.Aead
import com.google.crypto.tink.BinaryKeysetReader
import com.google.crypto.tink.BinaryKeysetWriter
import com.google.crypto.tink.KeysetHandle
import com.google.crypto.tink.aead.AeadConfig
import com.google.crypto.tink.aead.AeadKeyTemplates
import com.google.crypto.tink.integration.android.AndroidKeystore
import java.io.File
import java.util.Base64

class TinkCredentialCipher private constructor(private val aead: Aead) : CredentialCipher {
    constructor(context: Context) : this(loadAead(context))

    override fun encrypt(plaintext: String): String =
        Base64.getEncoder().encodeToString(
            aead.encrypt(plaintext.toByteArray(Charsets.UTF_8), null),
        )

    override fun decrypt(ciphertext: String): String? =
        try {
            String(
                aead.decrypt(Base64.getDecoder().decode(ciphertext), null),
                Charsets.UTF_8,
            )
        } catch (_: Exception) {
            null
        }

    companion object {
        private const val MASTER_KEY_ALIAS = "eelmoo_keyset_master"

        internal fun forTesting(aead: Aead): TinkCredentialCipher =
            TinkCredentialCipher(aead)

        private fun loadAead(context: Context): Aead {
            AeadConfig.register()
            val keysetFile = File(
                File(context.filesDir, "keyset").apply { mkdirs() },
                "eelmoo_keyset",
            )
            val masterKey = masterKey()
            val keysetHandle = if (keysetFile.isFile) {
                try {
                    KeysetHandle.read(BinaryKeysetReader.withFile(keysetFile), masterKey)
                } catch (_: Exception) {
                    keysetFile.delete()
                    createKeyset(keysetFile, masterKey)
                }
            } else {
                createKeyset(keysetFile, masterKey)
            }
            return keysetHandle.getPrimitive(Aead::class.java)
        }

        private fun masterKey(): Aead {
            if (!AndroidKeystore.hasKey(MASTER_KEY_ALIAS)) {
                AndroidKeystore.generateNewAes256GcmKey(MASTER_KEY_ALIAS)
            }
            return AndroidKeystore.getAead(MASTER_KEY_ALIAS)
        }

        private fun createKeyset(file: File, masterKey: Aead): KeysetHandle {
            val keysetHandle = KeysetHandle.generateNew(AeadKeyTemplates.AES256_GCM)
            keysetHandle.write(BinaryKeysetWriter.withFile(file), masterKey)
            return keysetHandle
        }
    }
}
