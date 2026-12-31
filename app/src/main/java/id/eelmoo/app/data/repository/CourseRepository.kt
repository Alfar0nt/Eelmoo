package id.eelmoo.app.data.repository

import androidx.room.withTransaction
import id.eelmoo.app.data.AppDatabase
import id.eelmoo.app.data.entity.CourseEntity
import id.eelmoo.app.data.entity.ScheduleSlotEntity
import id.eelmoo.app.domain.model.KrsCourseRow
import id.eelmoo.app.domain.model.KrsImportResult
import id.eelmoo.app.domain.model.ScheduleItem
import kotlinx.coroutines.flow.Flow

interface CourseRepository {
    fun observeCourses(semesterId: Long): Flow<List<CourseEntity>>
    fun observeWeeklySchedule(semesterId: Long): Flow<List<ScheduleItem>>
    suspend fun importCourses(semesterId: Long, rows: List<KrsCourseRow>): KrsImportResult
    suspend fun addCourse(semesterId: Long, row: KrsCourseRow): Long
    suspend fun updateCourse(courseId: Long, row: KrsCourseRow)
    suspend fun deleteCourse(courseId: Long)
    suspend fun addScheduleSlot(courseId: Long, dayOfWeek: Int, startMinutes: Int, endMinutes: Int, room: String?, note: String?)
    suspend fun updateScheduleSlot(slotId: Long, dayOfWeek: Int, startMinutes: Int, endMinutes: Int, room: String?, note: String?)
    suspend fun deleteScheduleSlot(slotId: Long)
    suspend fun linkIlmuCourse(courseId: Long, ilmuCourseId: Long, lecturer: String?)
}

class CourseRepositoryImpl(private val db: AppDatabase) : CourseRepository {
    private val courseDao = db.courseDao()
    private val slotDao = db.scheduleSlotDao()
    private val semesterDao = db.semesterDao()

    override fun observeCourses(semesterId: Long): Flow<List<CourseEntity>> =
        courseDao.observeBySemester(semesterId)

    override fun observeWeeklySchedule(semesterId: Long): Flow<List<ScheduleItem>> =
        slotDao.observeWeeklySchedule(semesterId)

    override suspend fun importCourses(
        semesterId: Long,
        rows: List<KrsCourseRow>,
    ): KrsImportResult = db.withTransaction {
        requireActiveSemester(semesterId)
        val now = System.currentTimeMillis()
        var added = 0
        var updated = 0

        rows.forEach { row ->
            require(row.nama.isNotBlank()) { "Nama mata kuliah wajib diisi" }
            val key = identityKey(row)
            val existing = courseDao.findByIdentity(semesterId, key)

            if (existing == null) {
                val courseId = courseDao.insert(
                    CourseEntity(
                        semesterId = semesterId,
                        identityKey = key,
                        kode = clean(row.kode),
                        nama = row.nama.trim(),
                        sks = row.sks,
                        kelas = clean(row.kelas),
                        ruang = clean(row.ruang),
                        dosen = clean(row.dosen),
                        createdAt = now,
                        updatedAt = now,
                    ),
                )
                if (hasValidSchedule(row)) {
                    insertSlot(courseId, row)
                }
                added++
            } else {
                var merged = existing.copy(
                    kode = clean(row.kode),
                    nama = row.nama.trim(),
                    sks = row.sks,
                    kelas = clean(row.kelas),
                    ruang = clean(row.ruang),
                    updatedAt = now,
                )
                if (merged.dosen.isNullOrBlank()) {
                    merged = merged.copy(dosen = clean(row.dosen))
                }
                courseDao.update(merged)
                if (slotDao.countForCourse(existing.id) == 0 && hasValidSchedule(row)) {
                    insertSlot(existing.id, row)
                }
                updated++
            }
        }

        KrsImportResult(added = added, updated = updated)
    }

    override suspend fun addCourse(semesterId: Long, row: KrsCourseRow): Long =
        db.withTransaction {
            requireActiveSemester(semesterId)
            require(row.nama.isNotBlank()) { "Nama mata kuliah wajib diisi" }
            val now = System.currentTimeMillis()
            val courseId = courseDao.insert(
                CourseEntity(
                    semesterId = semesterId,
                    identityKey = identityKey(row),
                    kode = clean(row.kode),
                    nama = row.nama.trim(),
                    sks = row.sks,
                    kelas = clean(row.kelas),
                    ruang = clean(row.ruang),
                    dosen = clean(row.dosen),
                    createdAt = now,
                    updatedAt = now,
                ),
            )
            if (hasValidSchedule(row)) {
                insertSlot(courseId, row)
            }
            courseId
        }

    override suspend fun updateCourse(courseId: Long, row: KrsCourseRow) =
        db.withTransaction {
            val course = courseDao.getById(courseId) ?: return@withTransaction
            requireActiveSemester(course.semesterId)
            require(row.nama.isNotBlank()) { "Nama mata kuliah wajib diisi" }
            val dosen = if (row.dosen == null) course.dosen else clean(row.dosen)
            courseDao.update(
                course.copy(
                    identityKey = identityKey(row),
                    kode = clean(row.kode),
                    nama = row.nama.trim(),
                    sks = row.sks,
                    kelas = clean(row.kelas),
                    ruang = clean(row.ruang),
                    dosen = dosen,
                    updatedAt = System.currentTimeMillis(),
                ),
            )
            if (slotDao.countForCourse(courseId) == 0 && hasValidSchedule(row)) {
                insertSlot(courseId, row)
            }
        }

    override suspend fun deleteCourse(courseId: Long) {
        db.withTransaction {
            val course = courseDao.getById(courseId) ?: return@withTransaction
            requireActiveSemester(course.semesterId)
            courseDao.deleteById(courseId)
        }
    }

    override suspend fun addScheduleSlot(
        courseId: Long,
        dayOfWeek: Int,
        startMinutes: Int,
        endMinutes: Int,
        room: String?,
        note: String?,
    ) {
        db.withTransaction {
            val course = requireActiveCourse(courseId)
            validateSchedule(dayOfWeek, startMinutes, endMinutes)
            slotDao.insert(
                ScheduleSlotEntity(
                    courseId = course.id,
                    dayOfWeek = dayOfWeek,
                    startMinutes = startMinutes,
                    endMinutes = endMinutes,
                    room = clean(room),
                    note = clean(note),
                ),
            )
        }
    }

    override suspend fun updateScheduleSlot(
        slotId: Long,
        dayOfWeek: Int,
        startMinutes: Int,
        endMinutes: Int,
        room: String?,
        note: String?,
    ) {
        db.withTransaction {
            val slot = slotDao.getById(slotId) ?: return@withTransaction
            requireActiveCourse(slot.courseId)
            validateSchedule(dayOfWeek, startMinutes, endMinutes)
            slotDao.update(
                slot.copy(
                    dayOfWeek = dayOfWeek,
                    startMinutes = startMinutes,
                    endMinutes = endMinutes,
                    room = clean(room),
                    note = clean(note),
                ),
            )
        }
    }

    override suspend fun deleteScheduleSlot(slotId: Long) {
        db.withTransaction {
            val slot = slotDao.getById(slotId) ?: return@withTransaction
            requireActiveCourse(slot.courseId)
            slotDao.deleteById(slotId)
        }
    }

    override suspend fun linkIlmuCourse(courseId: Long, ilmuCourseId: Long, lecturer: String?) {
        db.withTransaction {
            val course = requireActiveCourse(courseId)
            val dosen = course.dosen?.takeIf { it.isNotBlank() } ?: clean(lecturer)
            courseDao.update(
                course.copy(
                    ilmuCourseId = ilmuCourseId,
                    dosen = dosen,
                    updatedAt = System.currentTimeMillis(),
                ),
            )
        }
    }

    private suspend fun requireActiveSemester(semesterId: Long) {
        require(semesterDao.getById(semesterId)?.isActive == true) {
            "Arsip semester bersifat read-only"
        }
    }

    private suspend fun requireActiveCourse(courseId: Long): CourseEntity {
        val course = courseDao.getById(courseId) ?: error("Mata kuliah tidak ditemukan")
        requireActiveSemester(course.semesterId)
        return course
    }

    private suspend fun insertSlot(courseId: Long, row: KrsCourseRow) {
        slotDao.insert(
            ScheduleSlotEntity(
                courseId = courseId,
                dayOfWeek = row.dayOfWeek!!,
                startMinutes = row.startMinutes!!,
                endMinutes = row.endMinutes!!,
                room = clean(row.ruang),
            ),
        )
    }

    private fun validateSchedule(dayOfWeek: Int, startMinutes: Int, endMinutes: Int) {
        require(dayOfWeek in 1..7) { "Hari harus antara Senin dan Minggu" }
        require(startMinutes in 0..1439 && endMinutes in 0..1439) {
            "Jam harus berada di antara 00:00 dan 23:59"
        }
        require(startMinutes < endMinutes) { "Jam mulai harus sebelum jam selesai" }
    }

    private fun hasValidSchedule(row: KrsCourseRow): Boolean {
        val day = row.dayOfWeek ?: return false
        val start = row.startMinutes ?: return false
        val end = row.endMinutes ?: return false
        return day in 1..7 && start in 0..1439 && end in 0..1439 && start < end
    }

    private fun identityKey(row: KrsCourseRow): String {
        val kode = normalize(row.kode)
        return if (kode.isNotEmpty()) "$kode|${normalize(row.kelas)}" else normalize(row.nama)
    }

    private fun normalize(value: String?): String =
        value?.trim()?.replace(Regex("\\s+"), " ")?.uppercase().orEmpty()

    private fun clean(value: String?): String? =
        value?.trim()?.replace(Regex("\\s+"), " ")?.takeIf { it.isNotEmpty() }
}
