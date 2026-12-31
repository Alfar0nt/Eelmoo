package id.eelmoo.app.data.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "siamik_transcript",
    indices = [Index("semester"), Index("code")],
)
data class SiamikTranscriptEntity(
    @PrimaryKey val key: String,
    val semester: String,
    val code: String?,
    val courseName: String,
    val sks: Double?,
    val grade: String?,
    val credit: Double?,
    val weighted: Double?,
    val note: String?,
    val syncedAt: Long,
)

@Entity(
    tableName = "siamik_presensi",
    indices = [Index("code")],
)
data class SiamikPresensiEntity(
    @PrimaryKey val key: String,
    val code: String?,
    val courseName: String,
    val sks: Double?,
    val className: String?,
    val attendanceText: String?,
    val attendancePercent: Double?,
    val syncedAt: Long,
)