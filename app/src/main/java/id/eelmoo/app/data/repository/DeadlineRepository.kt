package id.eelmoo.app.data.repository

import androidx.room.withTransaction
import id.eelmoo.app.data.AppDatabase
import id.eelmoo.app.data.entity.DeadlineEntity
import kotlinx.coroutines.flow.Flow

interface DeadlineRepository {
    fun observeDeadlines(semesterId: Long): Flow<List<DeadlineEntity>>
    suspend fun setDone(deadlineId: Long, done: Boolean)
}

class DeadlineRepositoryImpl(private val db: AppDatabase) : DeadlineRepository {
    private val deadlineDao = db.deadlineDao()
    private val semesterDao = db.semesterDao()

    override fun observeDeadlines(semesterId: Long): Flow<List<DeadlineEntity>> =
        deadlineDao.observeBySemester(semesterId)

    override suspend fun setDone(deadlineId: Long, done: Boolean) {
        db.withTransaction {
            val deadline = deadlineDao.getById(deadlineId) ?: return@withTransaction
            require(semesterDao.getById(deadline.semesterId)?.isActive == true) {
                "Semester arsip bersifat baca-saja"
            }
            deadlineDao.setDone(deadlineId, done)
        }
    }
}
