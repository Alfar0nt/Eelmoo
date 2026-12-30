package id.eelmoo.app.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class UpdatesDto(
    @SerialName("latest_version_code") val latestVersionCode: Int,
    @SerialName("latest_version_name") val latestVersionName: String,
    @SerialName("min_supported_version_code") val minSupportedVersionCode: Int,
    @SerialName("apk_url") val apkUrl: String,
    @SerialName("changelog_id") val changelogId: String,
)

@Serializable
data class AnnouncementsDto(val announcements: List<RemoteAnnouncementDto>)

@Serializable
data class RemoteAnnouncementDto(
    val id: String,
    val type: String = "info",
    val title: String,
    val body: String,
    @SerialName("published_at") val publishedAt: String,
    @SerialName("expires_at") val expiresAt: String? = null,
    @SerialName("action_url") val actionUrl: String? = null,
    val action: RemoteActionDto? = null,
)

@Serializable
data class RemoteActionDto(
    val type: String,
    @SerialName("academic_year") val academicYear: String? = null,
    val term: String? = null,
    val semester: Int? = null,
)

@Serializable
data class RoadmapDto(val prodi_list: List<ProdiDto>)

@Serializable
data class ProdiDto(
    val prodi_id: String,
    val prodi_name: String,
    val milestones: List<MilestoneDto>,
)

@Serializable
data class MilestoneDto(val type: String, val semester_range: String, val summary: String)

sealed interface UpdateCheck {
    data object None : UpdateCheck
    data class Optional(val updates: UpdatesDto) : UpdateCheck
    data class Blocking(val updates: UpdatesDto) : UpdateCheck
}

data class RemoteSyncResult(
    val updates: UpdateCheck,
    val newAnnouncements: List<id.eelmoo.app.data.entity.AnnouncementEntity>,
    val roadmapCount: Int,
)

interface RemoteDataSource {
    suspend fun fetchUpdates(): UpdatesDto
    suspend fun fetchAnnouncements(): AnnouncementsDto
    suspend fun fetchRoadmap(): RoadmapDto
}
