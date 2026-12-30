package id.eelmoo.app.data.repository

import id.eelmoo.app.data.AppDatabase
import id.eelmoo.app.data.entity.ProfileEntity
import kotlinx.coroutines.flow.Flow

interface ProfileRepository {
    fun observeProfile(): Flow<ProfileEntity?>
    suspend fun saveProfile(profile: ProfileEntity)
}

class ProfileRepositoryImpl(private val db: AppDatabase) : ProfileRepository {
    override fun observeProfile(): Flow<ProfileEntity?> = db.profileDao().observe()

    override suspend fun saveProfile(profile: ProfileEntity) {
        db.profileDao().upsert(profile.copy(id = 1))
    }
}
