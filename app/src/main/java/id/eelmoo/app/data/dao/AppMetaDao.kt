package id.eelmoo.app.data.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import id.eelmoo.app.data.entity.AppMetaEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AppMetaDao {
    @Query("SELECT value FROM app_meta WHERE `key` = :key")
    suspend fun get(key: String): String?

    @Query("SELECT value FROM app_meta WHERE `key` = :key")
    fun observe(key: String): Flow<String?>

    @Upsert
    suspend fun upsert(meta: AppMetaEntity)
}
