package id.eelmoo.app.data.repository

import id.eelmoo.app.data.AppDatabase
import id.eelmoo.app.data.entity.RoadmapMilestoneEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

object RoadmapProdiMatcher {
    fun normalize(prodi: String): String =
        prodi.trim().lowercase().replace(Regex("\\s+"), "-")
}

interface RoadmapRepository {
    fun observeMilestones(prodi: String): Flow<List<RoadmapMilestoneEntity>>
}

class RoadmapRepositoryImpl(private val db: AppDatabase) : RoadmapRepository {
    override fun observeMilestones(prodi: String): Flow<List<RoadmapMilestoneEntity>> {
        val prodiId = RoadmapProdiMatcher.normalize(prodi)
        if (prodiId.isEmpty()) return flowOf(emptyList())
        return db.roadmapDao().observeMilestones(prodiId)
    }
}
