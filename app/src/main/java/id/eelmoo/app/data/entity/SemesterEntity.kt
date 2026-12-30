package id.eelmoo.app.data.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import id.eelmoo.app.domain.model.Term

@Entity(
    tableName = "semesters",
    indices = [
        Index(value = ["academicYear", "term"], unique = true),
        Index("isActive"),
    ],
)
data class SemesterEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val academicYear: String,
    val term: Term,
    val number: Int,
    val isActive: Boolean,
    val createdAt: Long,
    val archivedAt: Long? = null,
)
