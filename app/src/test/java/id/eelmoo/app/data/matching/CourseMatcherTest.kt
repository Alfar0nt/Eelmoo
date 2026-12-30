package id.eelmoo.app.data.matching

import id.eelmoo.app.data.entity.CourseEntity
import id.eelmoo.app.domain.model.Ilmu2CoursePayload
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CourseMatcherTest {
    @Test
    fun exactNormalizedNameMatchHasFullConfidence() {
        val matches = CourseMatcher.suggest(
            local = listOf(course(id = 1, name = "Sistem Informasi")),
            ilmu2 = listOf(payload(id = 10, title = "TA Gasal - Bu Ani - Sistem Informasi - Kelas A")),
        )

        assertEquals(1, matches.size)
        assertEquals(1L, matches.first().courseId)
        assertEquals(10L, matches.first().ilmu2CourseId)
        assertTrue(matches.first().confidence >= 0.99)
    }

    @Test
    fun partialMatchThreshold() {
        val matches = CourseMatcher.suggest(
            local = listOf(course(id = 2, name = "Sistem Informasi")),
            ilmu2 = listOf(payload(id = 20, title = "Sistem Informasi Manajemen")),
        )
        // 2 common tokens / 3 total tokens = 0.66
        assertEquals(1, matches.size)
        assertTrue(matches.first().confidence > 0.6 && matches.first().confidence < 0.7)
    }

    @Test
    fun unrelatedNamesHaveNoSuggestions() {
        val matches = CourseMatcher.suggest(
            local = listOf(course(id = 3, name = "Algoritma")),
            ilmu2 = listOf(payload(id = 30, title = "Pendidikan Bela Negara")),
        )
        assertTrue(matches.isEmpty())
    }

    private fun course(id: Long, name: String) = CourseEntity(
        id = id,
        semesterId = 1,
        identityKey = "KEY",
        nama = name,
        createdAt = 0,
        updatedAt = 0,
    )

    private fun payload(id: Long, title: String) = Ilmu2CoursePayload(
        courseId = id,
        title = title,
    )
}
