package id.eelmoo.app.data.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "roadmap_milestones",
    foreignKeys = [
        ForeignKey(
            entity = RoadmapProdiEntity::class,
            parentColumns = ["prodiId"],
            childColumns = ["prodiId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("prodiId")],
)
data class RoadmapMilestoneEntity(
    @PrimaryKey val id: String,
    val prodiId: String,
    val type: String,
    val semesterRange: String,
    val summary: String,
    val sortOrder: Int,
)
