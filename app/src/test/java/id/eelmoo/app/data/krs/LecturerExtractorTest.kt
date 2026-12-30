package id.eelmoo.app.data.krs

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LecturerExtractorTest {
    @Test
    fun extractsHonorificSegment() {
        assertEquals(
            "Bu X & Pak Y",
            LecturerExtractor.extractLecturer("TA Gasal 26/27 - Bu X & Pak Y - IMK - Kelas A"),
        )
    }

    @Test
    fun usesSegmentAfterMku() {
        assertEquals(
            "Bu X & Bu Y",
            LecturerExtractor.extractLecturer("TA Gasal 2026/2027 - MKU - Bu X & Bu Y - Pendidikan Bela Negara - Kelas G215"),
        )
    }

    @Test
    fun returnsNullWhenCourseOnly() {
        assertNull(LecturerExtractor.extractLecturer("Metodologi Penelitian 2026 Gasal"))
    }

    @Test
    fun extractsAcademicTitle() {
        assertEquals("Dr. Budi", LecturerExtractor.extractLecturer("Dr. Budi - Basis Data"))
    }

    @Test
    fun returnsNullForBlank() {
        assertNull(LecturerExtractor.extractLecturer(""))
    }
}
