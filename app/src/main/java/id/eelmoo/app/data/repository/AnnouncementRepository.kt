package id.eelmoo.app.data.repository

import androidx.room.withTransaction
import id.eelmoo.app.data.AppDatabase
import id.eelmoo.app.data.entity.AnnouncementEntity
import id.eelmoo.app.domain.model.PromptState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

interface AnnouncementRepository {
    fun observeVisible(now: Long): Flow<List<AnnouncementEntity>>
    fun observePendingRollover(now: Long): Flow<AnnouncementEntity?>
    suspend fun setPromptState(id: String, state: PromptState)
    suspend fun upsertFromRemote(items: List<AnnouncementEntity>, now: Long): List<AnnouncementEntity>
}

class AnnouncementRepositoryImpl(private val db: AppDatabase) : AnnouncementRepository {
    private val dao = db.announcementDao()

    override fun observeVisible(now: Long): Flow<List<AnnouncementEntity>> =
        dao.observeVisible(now)

    override fun observePendingRollover(now: Long): Flow<AnnouncementEntity?> =
        dao.observePending(now).map { items -> items.firstOrNull(::hasValidAction) }

    override suspend fun setPromptState(id: String, state: PromptState) {
        dao.updatePromptState(id, state)
    }

    override suspend fun upsertFromRemote(
        items: List<AnnouncementEntity>,
        now: Long,
    ): List<AnnouncementEntity> = db.withTransaction {
        val fresh = mutableListOf<AnnouncementEntity>()

        items.forEach { item ->
            if (item.id.isBlank()) return@forEach
            if (item.expiresAt != null && item.expiresAt <= now) return@forEach
            val existing = dao.getById(item.id)
            if (existing == null) {
                val pending = if (hasValidAction(item)) PromptState.PENDING else PromptState.NONE
                val inserted = dao.insertIgnore(
                    item.copy(notified = true, promptState = pending),
                )
                if (inserted != -1L) {
                    fresh += item.copy(notified = true, promptState = pending)
                }
            } else {
                dao.update(
                    item.copy(
                        promptState = existing.promptState,
                        notified = existing.notified,
                    ),
                )
            }
        }

        fresh
    }

    private fun hasValidAction(item: AnnouncementEntity): Boolean {
        if (item.actionType != "start_new_semester") return false
        val year = item.actionAcademicYear ?: return false
        val term = item.actionTerm ?: return false
        val semester = item.actionSemester ?: return false
        return Regex("^\\d{4}/\\d{4}$").matches(year) &&
            (term == "Ganjil" || term == "Genap") &&
            semester in 1..14
    }
}
