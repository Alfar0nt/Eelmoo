package id.eelmoo.app.widget

import android.content.Context
import id.eelmoo.app.EelmooApp
import id.eelmoo.app.data.entity.DeadlineEntity
import id.eelmoo.app.domain.model.ScheduleItem
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.flow.first

object WidgetDataProvider {
    fun build(
        now: Long,
        schedule: List<ScheduleItem>,
        deadlines: List<DeadlineEntity>,
        zone: ZoneId = ZoneId.systemDefault(),
    ): WidgetData {
        val nowZoned = Instant.ofEpochMilli(now).atZone(zone)
        val today = nowZoned.dayOfWeek.value
        val nowMinutes = nowZoned.hour * 60 + nowZoned.minute

        val nextClass = schedule
            .filter { it.dayOfWeek == today && it.startMinutes > nowMinutes }
            .minByOrNull { it.startMinutes }
            ?.let {
                WidgetClass(
                    courseName = it.courseName,
                    time = formatMinutes(it.startMinutes),
                    room = it.room,
                )
            }

        val nearestDeadline = deadlines
            .filterNot { it.isDone }
            .minByOrNull { it.dueAt }
            ?.let { deadline ->
                val overdue = deadline.dueAt <= now
                WidgetDeadline(
                    title = deadline.title,
                    dueLabel = if (overdue) "Terlambat" else formatDue(deadline.dueAt, zone),
                    overdue = overdue,
                )
            }

        return WidgetData(nextClass = nextClass, nearestDeadline = nearestDeadline)
    }

    suspend fun load(context: Context, now: Long = System.currentTimeMillis()): WidgetData {
        val container = (context.applicationContext as? EelmooApp)?.container
            ?: return WidgetData(null, null)
        val active = container.semesterRepository.getActive() ?: return WidgetData(null, null)
        val schedule = container.courseRepository.observeWeeklySchedule(active.id).first()
        val deadlines = container.deadlineRepository.observeDeadlines(active.id).first()
        return build(now, schedule, deadlines)
    }

    private fun formatMinutes(minutes: Int): String =
        String.format(Locale.US, "%02d.%02d", minutes / 60, minutes % 60)

    private fun formatDue(epochMs: Long, zone: ZoneId): String =
        Instant.ofEpochMilli(epochMs).atZone(zone)
            .format(DateTimeFormatter.ofPattern("d MMM, HH.mm", Locale("id", "ID")))
}
