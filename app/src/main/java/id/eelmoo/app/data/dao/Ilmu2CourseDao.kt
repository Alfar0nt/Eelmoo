package id.eelmoo.app.data.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import id.eelmoo.app.data.entity.Ilmu2CourseEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface Ilmu2CourseDao {
    @Query("SELECT * FROM ilmu2_courses ORDER BY title")
    fun observeAll(): Flow<List<Ilmu2CourseEntity>>

    @Query("SELECT * FROM ilmu2_courses WHERE courseId = :courseId")
    suspend fun getById(courseId: Long): Ilmu2CourseEntity?

    @Upsert
    suspend fun upsert(course: Ilmu2CourseEntity)
}
