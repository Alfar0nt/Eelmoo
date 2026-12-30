package id.eelmoo.app.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import id.eelmoo.app.data.entity.AnnouncementEntity
import id.eelmoo.app.domain.model.PromptState
import kotlinx.coroutines.flow.Flow

@Dao
interface AnnouncementDao {
    @Query(
        "SELECT * FROM announcements WHERE expiresAt IS NULL OR expiresAt > :now ORDER BY publishedAt DESC",
    )
    fun observeVisible(now: Long): Flow<List<AnnouncementEntity>>

    @Query(
        """
        SELECT * FROM announcements
        WHERE promptState = 'PENDING'
          AND (expiresAt IS NULL OR expiresAt > :now)
        ORDER BY publishedAt DESC
        """,
    )
    fun observePending(now: Long): Flow<List<AnnouncementEntity>>

    @Query("SELECT * FROM announcements WHERE id = :id")
    suspend fun getById(id: String): AnnouncementEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(announcement: AnnouncementEntity): Long

    @Update
    suspend fun update(announcement: AnnouncementEntity)

    @Query("UPDATE announcements SET promptState = :state WHERE id = :id")
    suspend fun updatePromptState(id: String, state: PromptState)
}
