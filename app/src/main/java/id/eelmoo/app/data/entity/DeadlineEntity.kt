package id.eelmoo.app.data.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "deadlines",
    foreignKeys = [
        ForeignKey(
            entity = SemesterEntity::class,
            parentColumns = ["id"],
            childColumns = ["semesterId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = CourseEntity::class,
            parentColumns = ["id"],
            childColumns = ["courseId"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [
        Index("semesterId"),
        Index("courseId"),
        Index(value = ["semesterId", "source", "externalId"], unique = true),
    ],
)
data class DeadlineEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val semesterId: Long,
    val courseId: Long? = null,
    val ilmuCourseName: String? = null,
    val source: String = SOURCE_ILMU2,
    val externalId: String,
    val title: String,
    val dueAt: Long,
    val component: String,
    val eventType: String,
    val url: String? = null,
    val isDone: Boolean = false,
    val syncedAt: Long,
) {
    companion object {
        const val SOURCE_ILMU2 = "ilmu2"
    }
}
