package id.eelmoo.app.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import id.eelmoo.app.data.entity.SiamikPresensiEntity
import id.eelmoo.app.data.entity.SiamikTranscriptEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SiamikAcademicDao {
    @Query("SELECT * FROM siamik_transcript ORDER BY semester, courseName, key")
    fun observeTranscript(): Flow<List<SiamikTranscriptEntity>>

    @Query("SELECT * FROM siamik_presensi ORDER BY courseName, key")
    fun observePresensi(): Flow<List<SiamikPresensiEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTranscript(rows: List<SiamikTranscriptEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPresensi(rows: List<SiamikPresensiEntity>)

    @Query("DELETE FROM siamik_transcript")
    suspend fun clearTranscript()

    @Query("DELETE FROM siamik_presensi")
    suspend fun clearPresensi()
}