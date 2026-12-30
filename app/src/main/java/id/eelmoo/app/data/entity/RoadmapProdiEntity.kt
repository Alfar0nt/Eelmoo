package id.eelmoo.app.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "roadmap_prodis")
data class RoadmapProdiEntity(
    @PrimaryKey val prodiId: String,
    val prodiName: String,
    val fetchedAt: Long,
)
