package id.eelmoo.app.data.repository

import androidx.room.withTransaction
import id.eelmoo.app.data.AppDatabase
import id.eelmoo.app.data.entity.DeadlineEntity
import id.eelmoo.app.data.entity.Ilmu2CourseEntity
import id.eelmoo.app.domain.model.Ilmu2CoursePayload
import id.eelmoo.app.domain.model.Ilmu2DeadlinePayload
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

interface Ilmu2SyncRepository {
    fun observeCachedCourses(): Flow<List<Ilmu2CoursePayload>>
    suspend fun applyCourses(semesterId: Long, courses: List<Ilmu2CoursePayload>): Int
    suspend fun applyDeadlines(semesterId: Long, deadlines: List<Ilmu2DeadlinePayload>): Int
}

class Ilmu2SyncRepositoryImpl(private val db: AppDatabase) : Ilmu2SyncRepository {
    private val courseDao = db.courseDao()
    private val deadlineDao = db.deadlineDao()
    private val ilmu2CourseDao = db.ilmu2CourseDao()
    private val semesterDao = db.semesterDao()

    override fun observeCachedCourses(): Flow<List<Ilmu2CoursePayload>> =
        ilmu2CourseDao.observeAll().map { rows ->
            rows.map { Ilmu2CoursePayload(courseId = it.courseId, title = it.title) }
        }

    override suspend fun applyCourses(
        semesterId: Long,
        courses: List<Ilmu2CoursePayload>,
    ): Int = db.withTransaction {
        requireActiveSemester(semesterId)
        val now = System.currentTimeMillis()

        courses.forEach { payload ->
            ilmu2CourseDao.upsert(
                Ilmu2CourseEntity(
                    courseId = payload.courseId,
                    title = payload.title,
                    updatedAt = now,
                ),
            )
            courseDao.findByIlmuCourseId(semesterId, payload.courseId).forEach { local ->
                val lecturer = local.dosen?.takeIf { it.isNotBlank() }
                    ?: payload.lecturer?.trim()?.takeIf { it.isNotBlank() }
                courseDao.update(
                    local.copy(
                        ilmuCourseName = payload.title,
                        dosen = lecturer,
                        updatedAt = now,
                    ),
                )
            }
        }

        courses.size
    }

    override suspend fun applyDeadlines(
        semesterId: Long,
        deadlines: List<Ilmu2DeadlinePayload>,
    ): Int = db.withTransaction {
        requireActiveSemester(semesterId)
        val now = System.currentTimeMillis()

        deadlines.forEach { payload ->
            val localCourseId = payload.courseId?.let { ilmuCourseId ->
                courseDao.findByIlmuCourseId(semesterId, ilmuCourseId).firstOrNull()?.id
            }
            val existing = deadlineDao.findByExternalId(
                semesterId = semesterId,
                source = DeadlineEntity.SOURCE_ILMU2,
                externalId = payload.externalId,
            )
            if (existing == null) {
                deadlineDao.insert(
                    DeadlineEntity(
                        semesterId = semesterId,
                        courseId = localCourseId,
                        ilmuCourseName = payload.courseName,
                        externalId = payload.externalId,
                        title = payload.title,
                        dueAt = payload.dueAt,
                        component = payload.component,
                        eventType = payload.eventType,
                        url = payload.url,
                        isDone = payload.isDone ?: false,
                        syncedAt = now,
                    ),
                )
            } else {
                deadlineDao.update(
                    existing.copy(
                        courseId = localCourseId,
                        ilmuCourseName = payload.courseName,
                        title = payload.title,
                        dueAt = payload.dueAt,
                        component = payload.component,
                        eventType = payload.eventType,
                        url = payload.url,
                        isDone = payload.isDone ?: existing.isDone,
                        syncedAt = now,
                    ),
                )
            }
        }

        deadlines.size
    }

    private suspend fun requireActiveSemester(semesterId: Long) {
        require(semesterDao.getById(semesterId)?.isActive == true) {
            "Arsip semester bersifat read-only"
        }
    }
}
