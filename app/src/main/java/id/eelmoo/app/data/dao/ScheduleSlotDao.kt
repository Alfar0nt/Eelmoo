package id.eelmoo.app.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import id.eelmoo.app.data.entity.ScheduleSlotEntity
import id.eelmoo.app.domain.model.ScheduleItem
import kotlinx.coroutines.flow.Flow

@Dao
interface ScheduleSlotDao {
    @Query("SELECT * FROM schedule_slots WHERE courseId = :courseId ORDER BY dayOfWeek, startMinutes")
    suspend fun getForCourse(courseId: Long): List<ScheduleSlotEntity>

    @Query("SELECT * FROM schedule_slots WHERE id = :id")
    suspend fun getById(id: Long): ScheduleSlotEntity?

    @Query("SELECT COUNT(*) FROM schedule_slots WHERE courseId = :courseId")
    suspend fun countForCourse(courseId: Long): Int

    @Insert
    suspend fun insert(slot: ScheduleSlotEntity): Long

    @Update
    suspend fun update(slot: ScheduleSlotEntity)

    @Query("DELETE FROM schedule_slots WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query(
        """
        SELECT s.id AS slotId,
               c.id AS courseId,
               c.nama AS courseName,
               c.sks AS sks,
               COALESCE(NULLIF(s.room, ''), c.ruang, '') AS room,
               c.dosen AS lecturer,
               s.dayOfWeek AS dayOfWeek,
               s.startMinutes AS startMinutes,
               s.endMinutes AS endMinutes
        FROM schedule_slots s
        JOIN courses c ON c.id = s.courseId
        WHERE c.semesterId = :semesterId
        ORDER BY s.dayOfWeek, s.startMinutes
        """,
    )
    fun observeWeeklySchedule(semesterId: Long): Flow<List<ScheduleItem>>
}
