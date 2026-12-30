package id.eelmoo.app.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import id.eelmoo.app.data.entity.DeadlineEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DeadlineDao {
    @Query("SELECT * FROM deadlines WHERE semesterId = :semesterId ORDER BY dueAt ASC")
    fun observeBySemester(semesterId: Long): Flow<List<DeadlineEntity>>

    @Query("SELECT * FROM deadlines WHERE id = :id")
    suspend fun getById(id: Long): DeadlineEntity?

    @Query(
        "SELECT * FROM deadlines WHERE semesterId = :semesterId AND source = :source AND externalId = :externalId LIMIT 1",
    )
    suspend fun findByExternalId(semesterId: Long, source: String, externalId: String): DeadlineEntity?

    @Query("SELECT * FROM deadlines WHERE semesterId = :semesterId")
    suspend fun getBySemester(semesterId: Long): List<DeadlineEntity>

    @Insert
    suspend fun insert(deadline: DeadlineEntity): Long

    @Update
    suspend fun update(deadline: DeadlineEntity)

    @Query("UPDATE deadlines SET isDone = :done WHERE id = :id")
    suspend fun setDone(id: Long, done: Boolean)
}
