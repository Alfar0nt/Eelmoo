package id.eelmoo.app.widget

import id.eelmoo.app.data.entity.DeadlineEntity
import id.eelmoo.app.domain.model.ScheduleItem
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetDataTest {
    private val zone = ZoneId.of("Asia/Jakarta")
    private val now = ZonedDateTime.of(2026, 12, 30, 9, 0, 0, 0, zone).toInstant().toEpochMilli()

    private fun slot(day: Int, start: Int, name: String = "Pemrograman Web") = ScheduleItem(
        slotId = start.toLong(),
        courseId = 1,
        courseName = name,
        room = "Lab 3",
        lecturer = null,
        dayOfWeek = day,
        startMinutes = start,
        endMinutes = start + 100,
    )

    private fun deadline(id: Long, dueAt: Long, title: String, done: Boolean = false) = DeadlineEntity(
        id = id,
        semesterId = 1,
        externalId = "ext-$id",
        title = title,
        dueAt = dueAt,
        component = "assign",
        eventType = "due",
        isDone = done,
        syncedAt = now,
    )

    @Test
    fun noClassesTodayReturnsEmptyClassData() {
        val data = WidgetDataProvider.build(now, listOf(slot(1, 8 * 60)), emptyList(), zone)
        assertNull(data.nextClass)
        assertNull(data.nearestDeadline)
    }

    @Test
    fun upcomingClassSelected() {
        val data = WidgetDataProvider.build(
            now,
            listOf(slot(3, 8 * 60, "Sudah lewat"), slot(3, 10 * 60, "Berikutnya")),
            emptyList(),
            zone,
        )
        assertEquals("Berikutnya", data.nextClass?.courseName)
        assertEquals("10.00", data.nextClass?.time)
        assertEquals("Lab 3", data.nextClass?.room)
    }

    @Test
    fun overdueDeadlineIsMarkedAndDoneExcluded() {
        val data = WidgetDataProvider.build(
            now,
            emptyList(),
            listOf(
                deadline(1, now + 60_000L, "Besok", done = true),
                deadline(2, now - 60_000L, "Terlambat"),
            ),
            zone,
        )
        assertEquals("Terlambat", data.nearestDeadline?.title)
        assertTrue(data.nearestDeadline?.overdue == true)
        assertEquals("Terlambat", data.nearestDeadline?.dueLabel)
    }

    @Test
    fun nearestDeadlineChosenByDueAt() {
        val data = WidgetDataProvider.build(
            now,
            emptyList(),
            listOf(
                deadline(1, now + 3 * 60_000L, "Jauh"),
                deadline(2, now + 60_000L, "Dekat"),
            ),
            zone,
        )
        assertEquals("Dekat", data.nearestDeadline?.title)
        assertFalse(data.nearestDeadline?.overdue == true)
    }
}
