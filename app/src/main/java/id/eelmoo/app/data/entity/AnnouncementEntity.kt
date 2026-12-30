package id.eelmoo.app.data.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import id.eelmoo.app.domain.model.PromptState

@Entity(
    tableName = "announcements",
    indices = [Index("expiresAt"), Index("promptState")],
)
data class AnnouncementEntity(
    @PrimaryKey val id: String,
    val type: String,
    val title: String,
    val body: String,
    val publishedAt: Long,
    val expiresAt: Long? = null,
    val actionUrl: String? = null,
    val actionType: String? = null,
    val actionAcademicYear: String? = null,
    val actionTerm: String? = null,
    val actionSemester: Int? = null,
    val promptState: PromptState = PromptState.NONE,
    val notified: Boolean = false,
)
