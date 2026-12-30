package id.eelmoo.app.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import id.eelmoo.app.data.entity.SemesterEntity
import id.eelmoo.app.domain.model.Term
import kotlinx.coroutines.flow.Flow

@Dao
interface SemesterDao {
    @Query("SELECT * FROM semesters WHERE isActive = 1 LIMIT 1")
    fun observeActive(): Flow<SemesterEntity?>

    @Query("SELECT * FROM semesters WHERE isActive = 0 ORDER BY archivedAt DESC")
    fun observeArchived(): Flow<List<SemesterEntity>>

    @Query("SELECT * FROM semesters WHERE isActive = 1 LIMIT 1")
    suspend fun getActive(): SemesterEntity?

    @Query("SELECT * FROM semesters ORDER BY id")
    suspend fun getAll(): List<SemesterEntity>

    @Query("SELECT * FROM semesters WHERE id = :id")
    suspend fun getById(id: Long): SemesterEntity?

    @Query("SELECT * FROM semesters WHERE academicYear = :academicYear AND term = :term LIMIT 1")
    suspend fun findByYearAndTerm(academicYear: String, term: Term): SemesterEntity?

    @Insert
    suspend fun insert(semester: SemesterEntity): Long

    @Update
    suspend fun update(semester: SemesterEntity)

    @Query("UPDATE semesters SET isActive = 0, archivedAt = :now WHERE isActive = 1 AND id != :exceptId")
    suspend fun archiveActiveExcept(exceptId: Long, now: Long)

    @Query("UPDATE semesters SET isActive = 1, archivedAt = NULL WHERE id = :id")
    suspend fun activate(id: Long)
}
