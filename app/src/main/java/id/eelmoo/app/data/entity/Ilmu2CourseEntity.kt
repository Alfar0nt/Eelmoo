package id.eelmoo.app.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "ilmu2_courses")
data class Ilmu2CourseEntity(
    @PrimaryKey val courseId: Long,
    val title: String,
    val updatedAt: Long,
)
