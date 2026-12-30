package id.eelmoo.app.data.repository

import androidx.room.withTransaction
import id.eelmoo.app.data.AppDatabase
import id.eelmoo.app.data.entity.SemesterEntity
import id.eelmoo.app.domain.model.RolloverResult
import id.eelmoo.app.domain.model.RolloverTarget
import id.eelmoo.app.domain.model.Term
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.flow.Flow

interface SemesterRepository {
    fun observeActive(): Flow<SemesterEntity?>
    fun observeArchived(): Flow<List<SemesterEntity>>
    suspend fun getActive(): SemesterEntity?
    suspend fun ensureInitial(now: Long): SemesterEntity
    suspend fun updateActiveNumber(number: Int)
    suspend fun rollover(target: RolloverTarget, now: Long): RolloverResult
}

class SemesterRepositoryImpl(private val db: AppDatabase) : SemesterRepository {
    private val dao = db.semesterDao()

    override fun observeActive(): Flow<SemesterEntity?> = dao.observeActive()

    override fun observeArchived(): Flow<List<SemesterEntity>> = dao.observeArchived()

    override suspend fun getActive(): SemesterEntity? = dao.getActive()

    override suspend fun ensureInitial(now: Long): SemesterEntity = db.withTransaction {
        dao.getActive()?.let { return@withTransaction it }

        val date = Instant.ofEpochMilli(now).atZone(ZoneId.systemDefault())
        val month = date.monthValue
        val year = date.year
        val academicYear: String
        val term: Term
        when {
            month >= 8 -> {
                academicYear = "$year/${year + 1}"
                term = Term.GANJIL
            }
            month == 1 -> {
                academicYear = "${year - 1}/$year"
                term = Term.GANJIL
            }
            else -> {
                academicYear = "${year - 1}/$year"
                term = Term.GENAP
            }
        }

        val existing = dao.findByYearAndTerm(academicYear, term)
        if (existing != null) {
            dao.archiveActiveExcept(existing.id, now)
            dao.activate(existing.id)
            return@withTransaction dao.getById(existing.id)!!
        }

        val id = dao.insert(
            SemesterEntity(
                academicYear = academicYear,
                term = term,
                number = 1,
                isActive = true,
                createdAt = now,
            ),
        )
        dao.getById(id)!!
    }

    override suspend fun updateActiveNumber(number: Int) {
        require(number in 1..14) { "Semester harus antara 1 dan 14" }
        db.withTransaction {
            val active = dao.getActive() ?: error("Semester aktif tidak ditemukan")
            dao.update(active.copy(number = number))
        }
    }

    override suspend fun rollover(target: RolloverTarget, now: Long): RolloverResult =
        db.withTransaction {
            require(Regex("^\\d{4}/\\d{4}$").matches(target.academicYear)) {
                "Tahun akademik harus berformat YYYY/YYYY"
            }
            require(target.term == Term.GANJIL || target.term == Term.GENAP)
            require(target.number in 1..14) { "Semester harus antara 1 dan 14" }

            val current = dao.getActive()
            if (
                current != null &&
                current.academicYear == target.academicYear &&
                current.term == target.term
            ) {
                return@withTransaction RolloverResult(current, created = false, reactivated = false)
            }

            val existing = dao.findByYearAndTerm(target.academicYear, target.term)
            if (existing != null) {
                dao.archiveActiveExcept(existing.id, now)
                dao.activate(existing.id)
                return@withTransaction RolloverResult(
                    dao.getById(existing.id)!!,
                    created = false,
                    reactivated = true,
                )
            }

            val id = dao.insert(
                SemesterEntity(
                    academicYear = target.academicYear,
                    term = target.term,
                    number = target.number,
                    isActive = true,
                    createdAt = now,
                ),
            )
            dao.archiveActiveExcept(id, now)
            RolloverResult(dao.getById(id)!!, created = true, reactivated = false)
        }
}
