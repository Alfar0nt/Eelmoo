package id.eelmoo.app.ui.home

import id.eelmoo.app.data.entity.CourseEntity
import id.eelmoo.app.data.entity.ProfileEntity
import id.eelmoo.app.domain.model.ScheduleItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SetupChecklistTest {
    @Test
    fun emptyDataShowsFourPendingItemsInOrder() {
        val items = checklist()

        assertEquals(
            listOf("siamik_login_sync", "ilmu2_login_sync", "profile", "schedule"),
            items.map { it.key },
        )
        assertTrue(items.all { !it.done })
        assertTrue(items.all { it.title.isNotBlank() })
        assertTrue(items.single { it.key == "schedule" }.hint.isNullOrBlank())
    }

    @Test
    fun courseWithoutSlotKeepsSchedulePendingWithHint() {
        val items = checklist(courses = listOf(course(id = 7, name = "Basis Data")))

        val schedule = items.single { it.key == "schedule" }
        assertFalse(schedule.done)
        assertEquals(
            "Ada mata kuliah yang belum punya jadwal. Buka Jadwal lalu pilih Atur jadwal.",
            schedule.hint,
        )
    }

    @Test
    fun everyCourseWithSlotDropsScheduleItem() {
        val course = course(id = 7, name = "Basis Data")
        val items = checklist(courses = listOf(course), slots = listOf(slot(courseId = 7)))

        assertTrue(items.none { it.key == "schedule" })
        assertEquals(listOf("siamik_login_sync", "ilmu2_login_sync", "profile"), items.map { it.key })
    }

    @Test
    fun oneUnscheduledCourseAmongScheduledOnesKeepsSchedulePending() {
        val scheduled = course(id = 7, name = "Basis Data")
        val unscheduled = course(id = 8, name = "Jaringan")
        val items = checklist(
            courses = listOf(scheduled, unscheduled),
            slots = listOf(slot(courseId = 7)),
        )

        assertEquals(
            "Ada mata kuliah yang belum punya jadwal. Buka Jadwal lalu pilih Atur jadwal.",
            items.single { it.key == "schedule" }.hint,
        )
    }

    @Test
    fun blankProfileFieldsKeepProfilePending() {
        val items = checklist(
            profile = ProfileEntity(nama = " ", npm = "", prodi = "Informatika", updatedAt = 0),
        )

        assertTrue(items.any { it.key == "profile" })
    }

    @Test
    fun syncedSourcesDropTheirItemsButPartialSetupStays() {
        val items = checklist(ilmu2Courses = 3, siamikKrs = 2)

        assertEquals(listOf("profile", "schedule"), items.map { it.key })
    }

    @Test
    fun allDoneHidesChecklist() {
        val course = course(id = 7, name = "Basis Data")
        val items = checklist(
            profile = ProfileEntity(nama = "Sari Uji", npm = "21083010001", prodi = "Informatika", updatedAt = 0),
            courses = listOf(course),
            slots = listOf(slot(courseId = 7)),
            ilmu2Courses = 3,
            siamikKrs = 2,
        )

        assertTrue(items.isEmpty())
    }

    private fun checklist(
        profile: ProfileEntity? = null,
        courses: List<CourseEntity> = emptyList(),
        slots: List<ScheduleItem> = emptyList(),
        ilmu2Courses: Int = 0,
        siamikKrs: Int = 0,
    ): List<SetupItem> = SetupChecklist.from(
        profile = profile,
        courses = courses,
        slots = slots,
        ilmu2Courses = ilmu2Courses,
        siamikKrs = siamikKrs,
    )

    private fun course(id: Long, name: String) = CourseEntity(
        id = id,
        semesterId = 1,
        identityKey = name.uppercase(),
        nama = name,
        createdAt = 0,
        updatedAt = 0,
    )

    private fun slot(courseId: Long) = ScheduleItem(
        slotId = courseId * 10,
        courseId = courseId,
        courseName = "Matkul",
        room = "Lab 3",
        lecturer = null,
        dayOfWeek = 1,
        startMinutes = 480,
        endMinutes = 580,
    )
}
