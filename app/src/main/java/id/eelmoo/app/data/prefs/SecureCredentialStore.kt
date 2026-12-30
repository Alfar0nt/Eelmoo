package id.eelmoo.app.data.prefs

import android.content.Context
import androidx.datastore.core.CorruptionException
import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import androidx.datastore.core.Serializer
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import com.google.protobuf.InvalidProtocolBufferException
import id.eelmoo.app.core.security.CredentialCipher
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

interface SecureCredentialStore {
    val hasCredentials: Flow<Boolean>
    suspend fun save(npm: String, password: String)
    suspend fun read(): Pair<String, String>?
    suspend fun clear()
}

class SecureCredentialStoreImpl private constructor(
    private val dataStore: DataStore<SecureCredentialsProto>,
    private val cipher: CredentialCipher,
) : SecureCredentialStore {
    constructor(context: Context, cipher: CredentialCipher) : this(
        createDataStore(File(context.filesDir, "datastore/secure_credentials.preferences_pb")),
        cipher,
    )

    internal constructor(file: File, cipher: CredentialCipher) : this(
        createDataStore(file),
        cipher,
    )

    override val hasCredentials: Flow<Boolean> = dataStore.data.map { proto ->
        proto.npmCipher.isNotBlank() && proto.passwordCipher.isNotBlank()
    }

    override suspend fun save(npm: String, password: String) {
        dataStore.updateData {
            SecureCredentialsProto.newBuilder()
                .setNpmCipher(cipher.encrypt(npm))
                .setPasswordCipher(cipher.encrypt(password))
                .build()
        }
    }

    override suspend fun read(): Pair<String, String>? {
        val proto = dataStore.data.first()
        if (proto.npmCipher.isBlank() || proto.passwordCipher.isBlank()) return null
        val npm = cipher.decrypt(proto.npmCipher)
        val password = cipher.decrypt(proto.passwordCipher)
        if (npm == null || password == null) {
            clear()
            return null
        }
        return npm to password
    }

    override suspend fun clear() {
        dataStore.updateData { SecureCredentialsProto.getDefaultInstance() }
    }

    companion object {
        private fun createDataStore(file: File): DataStore<SecureCredentialsProto> {
            file.parentFile?.mkdirs()
            return DataStoreFactory.create(
                serializer = SecureCredentialsProtoSerializer,
                corruptionHandler = ReplaceFileCorruptionHandler {
                    SecureCredentialsProto.getDefaultInstance()
                },
                produceFile = { file },
            )
        }
    }
}

internal object SecureCredentialsProtoSerializer : Serializer<SecureCredentialsProto> {
    override val defaultValue: SecureCredentialsProto =
        SecureCredentialsProto.getDefaultInstance()

    override suspend fun readFrom(input: InputStream): SecureCredentialsProto =
        try {
            SecureCredentialsProto.parseFrom(input)
        } catch (e: InvalidProtocolBufferException) {
            throw CorruptionException("Berkas kredensial rusak", e)
        }

    override suspend fun writeTo(t: SecureCredentialsProto, output: OutputStream) {
        t.writeTo(output)
    }
}
