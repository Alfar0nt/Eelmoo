package id.eelmoo.app.ui.academic

import id.eelmoo.app.data.entity.SiamikPresensiEntity
import id.eelmoo.app.data.entity.SiamikTranscriptEntity
import id.eelmoo.app.data.repository.SiamikAcademicRepository
import id.eelmoo.app.domain.model.SiamikPresensiRow
import id.eelmoo.app.domain.model.SiamikTranscriptRow
import id.eelmoo.app.ui.MainDispatcherRule
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class AcademicHistoryViewModelTest {
    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    @Test
    fun observesTranscriptAndPresensiChanges() = runTest(mainDispatcher.testDispatcher) {
        val repository = FakeSiamikAcademicRepository()
        val viewModel = AcademicHistoryViewModel(repository)
        advanceUntilIdle()
        assertEquals(false, viewModel.uiState.value.hasData)

        repository.transcript.value = listOf(
            SiamikTranscriptEntity(
                key = "1-SI101", semester = "1", code = "SI101", courseName = "Algoritma",
                sks = 3.0, grade = "A", credit = 4.0, weighted = 12.0, note = null, syncedAt = 1L,
            ),
        )
        repository.presensi.value = listOf(
            SiamikPresensiEntity(
                key = "SI101", code = "SI101", courseName = "Algoritma", sks = 3.0,
                className = "A", attendanceText = "80%", attendancePercent = 80.0, syncedAt = 1L,
            ),
        )
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(true, state.hasData)
        assertEquals("4,00", state.summary.ipk)
        assertEquals("3", state.summary.totalSks)
        assertEquals("80%", state.summary.averageAttendance)
        assertEquals("Algoritma", state.khs.single().rows.single().courseName)
    }

    private class FakeSiamikAcademicRepository : SiamikAcademicRepository {
        val transcript = MutableStateFlow<List<SiamikTranscriptEntity>>(emptyList())
        val presensi = MutableStateFlow<List<SiamikPresensiEntity>>(emptyList())
        override fun observeTranscript(): Flow<List<SiamikTranscriptEntity>> = transcript
        override fun observePresensi(): Flow<List<SiamikPresensiEntity>> = presensi
        override suspend fun replaceTranscript(rows: List<SiamikTranscriptRow>, syncedAt: Long) = Unit
        override suspend fun replacePresensi(rows: List<SiamikPresensiRow>, syncedAt: Long) = Unit
    }
}
