package id.eelmoo.app.data.repository

import id.eelmoo.app.BuildConfig
import id.eelmoo.app.data.dao.AppMetaDao
import id.eelmoo.app.data.entity.AppMetaEntity
import id.eelmoo.app.data.remote.RemoteJsonParser
import id.eelmoo.app.data.remote.UpdateCheck
import id.eelmoo.app.data.remote.UpdatesDto
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class UpdateRepository(private val appMetaDao: AppMetaDao) {
    fun decide(updates: UpdatesDto, currentVersionCode: Int = BuildConfig.VERSION_CODE): UpdateCheck =
        when {
            updates.minSupportedVersionCode > currentVersionCode -> UpdateCheck.Blocking(updates)
            updates.latestVersionCode > currentVersionCode -> UpdateCheck.Optional(updates)
            else -> UpdateCheck.None
        }

    suspend fun save(updates: UpdatesDto) {
        appMetaDao.upsert(AppMetaEntity(KEY_LAST_UPDATES, RemoteJsonParser.encodeUpdates(updates)))
    }

    fun observe(currentVersionCode: Int = BuildConfig.VERSION_CODE): Flow<UpdateCheck> =
        appMetaDao.observe(KEY_LAST_UPDATES).map { raw ->
            if (raw.isNullOrBlank()) return@map UpdateCheck.None
            runCatching {
                decide(RemoteJsonParser.parseUpdates(raw), currentVersionCode)
            }.getOrDefault(UpdateCheck.None)
        }

    private companion object {
        const val KEY_LAST_UPDATES = "last_updates_json"
    }
}
