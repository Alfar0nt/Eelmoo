package id.eelmoo.app.data.prefs

import android.content.Context
import androidx.datastore.core.CorruptionException
import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import androidx.datastore.core.Serializer
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import com.google.protobuf.InvalidProtocolBufferException
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import kotlinx.coroutines.flow.Flow

class SettingsStore private constructor(private val dataStore: DataStore<SettingsProto>) {
    val data: Flow<SettingsProto> = dataStore.data

    suspend fun update(transform: (SettingsProto) -> SettingsProto) {
        dataStore.updateData { current -> transform(current) }
    }

    companion object {
        fun create(context: Context): SettingsStore =
            create(File(context.filesDir, "datastore/settings.preferences_pb"))

        internal fun create(file: File): SettingsStore =
            SettingsStore(createDataStore(file))

        private fun createDataStore(file: File): DataStore<SettingsProto> {
            file.parentFile?.mkdirs()
            return DataStoreFactory.create(
                serializer = SettingsProtoSerializer,
                corruptionHandler = ReplaceFileCorruptionHandler {
                    SettingsProto.getDefaultInstance()
                },
                produceFile = { file },
            )
        }
    }
}

internal object SettingsProtoSerializer : Serializer<SettingsProto> {
    override val defaultValue: SettingsProto = SettingsProto.getDefaultInstance()

    override suspend fun readFrom(input: InputStream): SettingsProto =
        try {
            SettingsProto.parseFrom(input)
        } catch (e: InvalidProtocolBufferException) {
            throw CorruptionException("Berkas pengaturan rusak", e)
        }

    override suspend fun writeTo(t: SettingsProto, output: OutputStream) {
        t.writeTo(output)
    }
}
