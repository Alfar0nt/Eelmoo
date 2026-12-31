package id.eelmoo.app.ui.academic

import id.eelmoo.app.data.entity.SiamikPresensiEntity
import id.eelmoo.app.data.entity.SiamikTranscriptEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AcademicHistoryMapperTest {
    @Test
    fun groupsKhsAndCalculatesSummaryAndAttendance() {
        val state = buildAcademicHistoryUiState(
            transcript = listOf(
                row("1", "SI101", "Algoritma", "A", 3.0, 12.0),
                row("1", "SI102", "Basis Data", "B", 3.0, 9.0),
                row("2", "SI201", "Jaringan", "A", 2.0, 8.0),
                row("2", "SI202", "Statistika", "C", 2.0, 4.0),
            ),
            presensi = listOf(
                presensi("SI101", "Algoritma", 85.0, "85%"),
                presensi("SI102", "Basis Data", 90.0, null),
            ),
        )

        assertTrue(state.hasData)
        assertEquals(listOf("1", "2"), state.khs.map { it.semester })
        assertEquals("3,50", state.khs[0].ips)
        assertEquals("6", state.khs[0].totalSks)
        assertEquals("3,30", state.summary.ipk)
        assertEquals("10", state.summary.totalSks)
        assertEquals("87,5%", state.summary.averageAttendance)
        assertEquals("85%", state.presensi.first().attendance)
        assertEquals("90%", state.presensi.last().attendance)
    }

    @Test
    fun emptyStateHasNoSummaryAndNoRows() {
        val state = buildAcademicHistoryUiState(emptyList(), emptyList())
        assertFalse(state.hasData)
        assertTrue(state.khs.isEmpty())
        assertNull(state.summary.ipk)
        assertNull(state.summary.totalSks)
        assertNull(state.summary.averageAttendance)
    }

    @Test
    fun presensiOnlyDoesNotInventTranscriptSummary() {
        val state = buildAcademicHistoryUiState(
            emptyList(),
            listOf(presensi("SI101", "Algoritma", 80.0, "80%"), presensi("SI102", "Basis Data", 90.0, "90%")),
        )
        assertTrue(state.hasData)
        assertNull(state.summary.ipk)
        assertNull(state.summary.totalSks)
        assertEquals("85%", state.summary.averageAttendance)
    }

    private fun row(semester: String, code: String, name: String, grade: String, sks: Double, weighted: Double) =
        SiamikTranscriptEntity(
            key = "$semester-$code", semester = semester, code = code, courseName = name,
            sks = sks, grade = grade, credit = weighted / sks, weighted = weighted,
            note = if (code == "SI101") "Ujian ulang" else null, syncedAt = 1L,
        )

    private fun presensi(code: String, name: String, percent: Double, text: String?) =
        SiamikPresensiEntity(
            key = code, code = code, courseName = name, sks = 3.0, className = "A",
            attendanceText = text, attendancePercent = percent, syncedAt = 1L,
        )
}
