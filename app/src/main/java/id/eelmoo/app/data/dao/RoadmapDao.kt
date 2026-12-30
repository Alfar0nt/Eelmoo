package id.eelmoo.app.data.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import id.eelmoo.app.data.entity.RoadmapMilestoneEntity
import id.eelmoo.app.data.entity.RoadmapProdiEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface RoadmapDao {
    @Query("SELECT * FROM roadmap_milestones WHERE prodiId = :prodiId ORDER BY sortOrder")
    fun observeMilestones(prodiId: String): Flow<List<RoadmapMilestoneEntity>>

    @Query("SELECT * FROM roadmap_prodis WHERE prodiId = :prodiId")
    suspend fun getProdi(prodiId: String): RoadmapProdiEntity?

    @Upsert
    suspend fun upsertProdi(prodi: RoadmapProdiEntity)

    @Upsert
    suspend fun upsertMilestones(milestones: List<RoadmapMilestoneEntity>)

    @Query("DELETE FROM roadmap_milestones WHERE prodiId = :prodiId")
    suspend fun deleteMilestones(prodiId: String)
}
