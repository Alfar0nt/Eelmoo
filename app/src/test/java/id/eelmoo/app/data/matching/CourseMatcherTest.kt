package id.eelmoo.app.data.matching

import id.eelmoo.app.data.entity.CourseEntity
import id.eelmoo.app.domain.model.Ilmu2CoursePayload
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CourseMatcherTest {
    private fun course(id: Long, name: String) = CourseEntity(
        id = id, semesterId = 1, identityKey = "K$id", nama = name,
        createdAt = 1, updatedAt = 1,
    )

    @Test
    fun matchesExactName() {
        val matches = CourseMatcher.suggest(
            listOf(course(1, "Basis Data")),
            listOf(Ilmu2CoursePayload(99, "Basis Data")),
        )
        assertEquals(1, matches.size)
        assertEquals(1L, matches[0].courseId)
        assertEquals(99L, matches[0].ilmu2CourseId)
        assertEquals(1.0, matches[0].confidence, 0.001)
    }

    @Test
    fun matchesPartialNameAboveThreshold() {
        val matches = CourseMatcher.suggest(
            listOf(course(1, "Pemrograman Web")),
            listOf(Ilmu2CoursePayload(50, "Pemrograman Web Lanjut")),
        )
        assertEquals(1, matches.size)
        assertEquals(50L, matches[0].ilmu2CourseId)
        assertTrue(matches[0].confidence >= 0.5)
    }

    @Test
    fun rejectsUnrelatedAndEmptyNames() {
        assertTrue(
            CourseMatcher.suggest(
                listOf(course(1, "Basis Data")),
                listOf(Ilmu2CoursePayload(2, "Pendidikan Bela Negara")),
            ).isEmpty(),
        )
        assertTrue(
            CourseMatcher.suggest(
                listOf(course(1, "")),
                listOf(Ilmu2CoursePayload(2, "")),
            ).isEmpty(),
        )
    }

    @Test
    fun stripsTermAndLecturerSegments() {
        val matches = CourseMatcher.suggest(
            listOf(course(7, "IMK")),
            listOf(Ilmu2CoursePayload(8, "TA Gasal 26/27 - Bu Rina - IMK - Kelas A")),
        )
        assertEquals(1, matches.size)
        assertEquals(8L, matches[0].ilmu2CourseId)
    }
}
