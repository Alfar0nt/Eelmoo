package id.eelmoo.app.core.notifications

import id.eelmoo.app.domain.model.ScheduleItem
import java.time.DayOfWeek
import java.time.Instant
import java.time.ZoneId

object ReminderPlanner {
    fun nextClassReminder(
        now: Long,
        slot: ScheduleItem,
        offsetMinutes: Int,
        zone: ZoneId = ZoneId.systemDefault(),
    ): Long? {
        if (slot.dayOfWeek !in 1..7) return null
        if (slot.startMinutes !in 0..1439) return null
        val nowZoned = Instant.ofEpochMilli(now).atZone(zone)
        val nowLocal = nowZoned.toLocalDateTime()
        val classStartTime = java.time.LocalTime.of(slot.startMinutes / 60, slot.startMinutes % 60)
        val offset = offsetMinutes.coerceAtLeast(0).toLong()
        val todayTrigger = nowZoned.toLocalDate().atTime(classStartTime).minusMinutes(offset)

        if (nowZoned.dayOfWeek.value == slot.dayOfWeek && todayTrigger.isAfter(nowLocal)) {
            return todayTrigger.atZone(zone).toInstant().toEpochMilli()
        }

        val daysAhead = ((slot.dayOfWeek - nowZoned.dayOfWeek.value + 7) % 7).let { if (it == 0) 7 else it }
        var candidate = nowZoned.toLocalDate().plusDays(daysAhead.toLong())
            .atTime(classStartTime)
            .minusMinutes(offset)
        while (!candidate.isAfter(nowLocal)) {
            candidate = candidate.plusWeeks(1)
        }
        return candidate.atZone(zone).toInstant().toEpochMilli()
    }

    fun deadlineReminderAt(now: Long, dueAt: Long): Long? {
        if (dueAt <= now) return null
        val earliest = now + 60_000L
        val preferred = dueAt - 24L * 60L * 60L * 1000L
        return maxOf(earliest, preferred)
    }

    fun deadlineOverdueAt(now: Long, dueAt: Long): Long =
        if (dueAt > now) dueAt else now + 60_000L
}
