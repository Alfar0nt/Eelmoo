package id.eelmoo.app.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import id.eelmoo.app.data.repository.SiamikAcademicRepositoryImpl
import id.eelmoo.app.data.repository.SiamikAcademicSummaryCalculator
import id.eelmoo.app.domain.model.SiamikPresensiRow
import id.eelmoo.app.domain.model.SiamikTranscriptRow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SiamikAcademicRepositoryTest {
    private lateinit var db: AppDatabase
    private lateinit var repository: SiamikAcademicRepositoryImpl

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = SiamikAcademicRepositoryImpl(db)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun replaceStoresStableKeysAndSyncTimestampAndDropsStaleRows() = runTest {
        repository.replaceTranscript(
            listOf(
                transcript("1", "SI101", "Algoritma", "A", sks = 3.0, weighted = 12.0),
                transcript("1", "SI102", "Basis Data", "B", sks = 3.0, weighted = 9.0),
            ),
            syncedAt = 100L,
        )
        repository.replacePresensi(
            listOf(
                SiamikPresensiRow(
                    code = "SI101",
                    courseName = "Algoritma",
                    sks = 3.0,
                    className = "A",
                    attendanceText = "85%",
                    attendancePercent = 85.0,
                ),
            ),
            syncedAt = 200L,
        )

        val first = repository.observeTranscript().first()
        assertEquals(2, first.size)
        assertEquals(100L, first.first().syncedAt)
        assertTrue(first.all { it.key.isNotBlank() })

        repository.replaceTranscript(
            listOf(transcript("1", "SI101", "Algoritma", "A", sks = 3.0, weighted = 12.0)),
            syncedAt = 300L,
        )

        val second = repository.observeTranscript().first()
        assertEquals(1, second.size)
        assertEquals(first.first { it.code == "SI101" }.key, second.single().key)
        assertEquals(300L, second.single().syncedAt)

        val presensi = repository.observePresensi().first()
        assertEquals(1, presensi.size)
        assertEquals(85.0, presensi.single().attendancePercent!!, 0.001)
        assertEquals(200L, presensi.single().syncedAt)
    }

    @Test
    fun duplicateRowsStillReceiveUniqueStableKeys() = runTest {
        val duplicate = transcript("2", "SI202", "Jaringan", "A", sks = 2.0, weighted = 8.0)
        repository.replaceTranscript(listOf(duplicate, duplicate), syncedAt = 1L)

        val rows = repository.observeTranscript().first()
        assertEquals(2, rows.size)
        assertNotEquals(rows[0].key, rows[1].key)

        repository.replaceTranscript(listOf(duplicate, duplicate), syncedAt = 2L)
        val again = repository.observeTranscript().first()
        assertEquals(rows.map { it.key }.toSet(), again.map { it.key }.toSet())
    }

    @Test
    fun summaryGroupsSemestersAndDerivesIpsIpkFromTranscriptRows() = runTest {
        repository.replaceTranscript(
            listOf(
                transcript("1", "SI101", "Algoritma", "A", sks = 3.0, weighted = 12.0),
                transcript("1", "SI102", "Basis Data", "B", sks = 3.0, weighted = 9.0),
                transcript("2", "SI201", "Jaringan", "A", sks = 2.0, weighted = 8.0),
                transcript("2", "SI202", "Statistika", "C", sks = 2.0, weighted = 4.0),
            ),
            syncedAt = 1L,
        )
        val summary = SiamikAcademicSummaryCalculator.calculate(
            repository.observeTranscript().first(),
        )

        assertEquals(listOf("1", "2"), summary.semesters.map { it.semester })
        assertEquals(3.5, summary.semesters[0].ips!!, 0.001)
        assertEquals(6.0, summary.semesters[0].totalSks, 0.001)
        assertEquals(3.0, summary.semesters[1].ips!!, 0.001)
        assertEquals(3.3, summary.ipk!!, 0.001)
        assertEquals(10.0, summary.totalSks, 0.001)
    }

    private fun transcript(
        semester: String,
        code: String,
        name: String,
        grade: String,
        sks: Double,
        weighted: Double,
    ) = SiamikTranscriptRow(
        semester = semester,
        code = code,
        courseName = name,
        sks = sks,
        grade = grade,
        credit = weighted / sks,
        weighted = weighted,
    )
}