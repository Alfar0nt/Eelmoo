package id.eelmoo.app.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import id.eelmoo.app.data.entity.CourseEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CourseDao {
    @Query("SELECT * FROM courses WHERE semesterId = :semesterId ORDER BY nama")
    fun observeBySemester(semesterId: Long): Flow<List<CourseEntity>>

    @Query("SELECT * FROM courses WHERE semesterId = :semesterId ORDER BY nama")
    suspend fun getBySemester(semesterId: Long): List<CourseEntity>

    @Query("SELECT * FROM courses WHERE id = :id")
    suspend fun getById(id: Long): CourseEntity?

    @Query("SELECT * FROM courses WHERE semesterId = :semesterId AND identityKey = :identityKey LIMIT 1")
    suspend fun findByIdentity(semesterId: Long, identityKey: String): CourseEntity?

    @Query("SELECT * FROM courses WHERE semesterId = :semesterId AND ilmuCourseId = :ilmuCourseId")
    suspend fun findByIlmuCourseId(semesterId: Long, ilmuCourseId: Long): List<CourseEntity>

    @Insert
    suspend fun insert(course: CourseEntity): Long

    @Update
    suspend fun update(course: CourseEntity)

    @Query("DELETE FROM courses WHERE id = :id")
    suspend fun deleteById(id: Long)
}
