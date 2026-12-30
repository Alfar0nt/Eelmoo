package id.eelmoo.app.core.notifications

import id.eelmoo.app.domain.model.ScheduleItem
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReminderPlannerTest {
    private val zone = ZoneId.of("Asia/Jakarta")

    private fun at(year: Int, month: Int, day: Int, hour: Int, minute: Int): Long =
        ZonedDateTime.of(year, month, day, hour, minute, 0, 0, zone).toInstant().toEpochMilli()

    private fun slot(day: Int, startMinutes: Int) = ScheduleItem(
        slotId = 1,
        courseId = 1,
        courseName = "Pemrograman Web",
        room = "Lab 3",
        lecturer = "Bu Rina",
        dayOfWeek = day,
        startMinutes = startMinutes,
        endMinutes = startMinutes + 100,
    )

    @Test
    fun nextClassTodayUsesOffset() {
        // 2026-12-30 is Wednesday (day 3); class at 08:00, offset 15 → 07:45 today.
        val now = at(2026, 12, 30, 7, 30)
        val trigger = ReminderPlanner.nextClassReminder(now, slot(3, 8 * 60), 15, zone)
        assertEquals(at(2026, 12, 30, 7, 45), trigger)
    }

    @Test
    fun nextClassWrapsToNextWeekWhenTodayPassed() {
        val now = at(2026, 12, 30, 8, 0)
        val trigger = ReminderPlanner.nextClassReminder(now, slot(3, 8 * 60), 15, zone)
        assertEquals(at(2027, 1, 6, 7, 45), trigger)
    }

    @Test
    fun nextClassForAnotherWeekdayIsInFuture() {
        val now = at(2026, 12, 30, 10, 0) // Wednesday
        val trigger = ReminderPlanner.nextClassReminder(now, slot(1, 8 * 60), 15, zone)
        assertEquals(at(2027, 1, 4, 7, 45), trigger)
    }

    @Test
    fun deadlineReminderNeverSchedulesInPast() {
        val now = 1_000_000L
        val dueInFiveMinutes = now + 5 * 60_000L
        assertEquals(now + 60_000L, ReminderPlanner.deadlineReminderAt(now, dueInFiveMinutes))
    }

    @Test
    fun deadlineInPastSchedulesOnlyOverdue() {
        val now = 1_000_000L
        val due = now - 60_000L
        assertNull(ReminderPlanner.deadlineReminderAt(now, due))
        assertEquals(now + 60_000L, ReminderPlanner.deadlineOverdueAt(now, due))
    }

    @Test
    fun overdueWorkerCanRunWhenDue() {
        val now = 1_000_000L
        val due = now - 1L
        assertEquals(now + 60_000L, ReminderPlanner.deadlineOverdueAt(now, due))
        assertEquals(due, ReminderPlanner.deadlineOverdueAt(now - 10_000L, due))
    }
}
