package id.eelmoo.app.data.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "courses",
    foreignKeys = [
        ForeignKey(
            entity = SemesterEntity::class,
            parentColumns = ["id"],
            childColumns = ["semesterId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index("semesterId"),
        Index(value = ["semesterId", "identityKey"], unique = true),
        Index(value = ["semesterId", "ilmuCourseId"]),
    ],
)
data class CourseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val semesterId: Long,
    val identityKey: String,
    val kode: String? = null,
    val nama: String,
    val sks: Int? = null,
    val kelas: String? = null,
    val ruang: String? = null,
    val dosen: String? = null,
    val ilmuCourseId: Long? = null,
    val ilmuCourseName: String? = null,
    val createdAt: Long,
    val updatedAt: Long,
)
