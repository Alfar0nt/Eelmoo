package id.eelmoo.app.data.repository

import id.eelmoo.app.core.debug.DebugLog
import id.eelmoo.app.core.notifications.AnnouncementNotifier
import id.eelmoo.app.data.dao.RoadmapDao
import id.eelmoo.app.data.entity.AnnouncementEntity
import id.eelmoo.app.data.entity.RoadmapMilestoneEntity
import id.eelmoo.app.data.entity.RoadmapProdiEntity
import id.eelmoo.app.data.prefs.SettingsRepository
import id.eelmoo.app.data.remote.RemoteAnnouncementDto
import id.eelmoo.app.data.remote.RemoteDataSource
import id.eelmoo.app.data.remote.RemoteJsonParser
import id.eelmoo.app.data.remote.RemoteSyncResult
import id.eelmoo.app.data.remote.UpdateCheck
import id.eelmoo.app.domain.model.PromptState
import java.time.Instant
import java.time.OffsetDateTime
import kotlinx.coroutines.flow.first

class RemoteSyncRepository(
    private val client: RemoteDataSource,
    private val announcementRepository: AnnouncementRepository,
    private val roadmapDao: RoadmapDao,
    private val settings: SettingsRepository,
    private val notifier: AnnouncementNotifier,
    private val updateRepository: UpdateRepository,
) {
    suspend fun refresh(now: Long = System.currentTimeMillis()): RemoteSyncResult {
        DebugLog.record("REMOTE", "fetch start")
        val updates = runCatching { client.fetchUpdates() }.getOrNull()
        DebugLog.record("REMOTE", "updates result=${updates != null}")
        val updateCheck = if (updates != null) {
            runCatching {
                updateRepository.save(updates)
                settings.setLastUpdateCheckAt(now)
            }
            updateRepository.decide(updates)
        } else {
            runCatching { updateRepository.observe().first() }.getOrDefault(UpdateCheck.None)
        }

        val freshAnnouncements = runCatching {
            val dto = client.fetchAnnouncements()
            val entities = dto.announcements.mapNotNull { it.toEntity() }
            val fresh = announcementRepository.upsertFromRemote(entities, now)
            if (settings.notificationsEnabled.first()) fresh.forEach { notifier.notify(it) }
            settings.setLastAnnouncementCheckAt(now)
            fresh
        }.getOrDefault(emptyList())

        val roadmapCount = runCatching {
            val dto = client.fetchRoadmap()
            dto.prodi_list.forEach { prodi ->
                roadmapDao.upsertProdi(
                    RoadmapProdiEntity(
                        prodiId = prodi.prodi_id,
                        prodiName = prodi.prodi_name,
                        fetchedAt = now,
                    ),
                )
                roadmapDao.deleteMilestones(prodi.prodi_id)
                roadmapDao.upsertMilestones(
                    prodi.milestones.mapIndexed { index, milestone ->
                        RoadmapMilestoneEntity(
                            id = "${prodi.prodi_id}:$index",
                            prodiId = prodi.prodi_id,
                            type = milestone.type,
                            semesterRange = milestone.semester_range,
                            summary = milestone.summary,
                            sortOrder = index,
                        )
                    },
                )
            }
            dto.prodi_list.size
        }.getOrDefault(0)

        DebugLog.record(
            "REMOTE",
            "fetch result announcements=${freshAnnouncements.size} roadmap=$roadmapCount",
        )
        return RemoteSyncResult(
            updates = updateCheck,
            newAnnouncements = freshAnnouncements,
            roadmapCount = roadmapCount,
        )
    }

    private fun RemoteAnnouncementDto.toEntity(): AnnouncementEntity? {
        if (id.isBlank()) return null
        val published = parseTimestamp(publishedAt) ?: return null
        val expires = expiresAt?.let { parseTimestamp(it) ?: return null }
        val action = RemoteJsonParser.validActionOrNull(action)
        return AnnouncementEntity(
            id = id,
            type = type,
            title = title,
            body = body,
            publishedAt = published,
            expiresAt = expires,
            actionUrl = actionUrl?.takeIf { it.startsWith("https://") },
            actionType = action?.type,
            actionAcademicYear = action?.academicYear,
            actionTerm = action?.term,
            actionSemester = action?.semester,
            promptState = if (action != null) PromptState.PENDING else PromptState.NONE,
            notified = false,
        )
    }

    private fun parseTimestamp(raw: String): Long? {
        if (raw.isBlank()) return null
        return runCatching { OffsetDateTime.parse(raw).toInstant().toEpochMilli() }.getOrNull()
            ?: runCatching { Instant.parse(raw).toEpochMilli() }.getOrNull()
    }
}
