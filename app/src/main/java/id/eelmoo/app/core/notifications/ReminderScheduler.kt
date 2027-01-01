package id.eelmoo.app.core.notifications

import android.content.Context
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import id.eelmoo.app.EelmooApp
import id.eelmoo.app.data.entity.DeadlineEntity
import id.eelmoo.app.domain.model.ScheduleItem
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

interface ReminderScheduler {
    fun rebuildAll()
    fun cancelAll()
    fun scheduleForDeadline(deadline: DeadlineEntity, now: Long)
    fun cancelForDeadline(deadlineId: Long)
}

class WorkManagerReminderScheduler(private val context: Context) : ReminderScheduler {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun cancelAll() {
        val workManager = WorkManager.getInstance(appContext)
        workManager.cancelAllWorkByTag(TAG_CLASS)
        workManager.cancelAllWorkByTag(TAG_DEADLINE)
    }

    override fun rebuildAll() {
        scope.launch {
            val container = (appContext as? EelmooApp)?.container ?: return@launch
            val active = container.semesterRepository.getActive() ?: return@launch
            val workManager = runCatching { WorkManager.getInstance(appContext) }.getOrNull() ?: return@launch
            workManager.cancelAllWorkByTag(TAG_CLASS)
            workManager.cancelAllWorkByTag(TAG_DEADLINE)
            if (!container.settingsRepository.notificationsEnabled.first()) return@launch
            val now = System.currentTimeMillis()

            val schedule = container.courseRepository.observeWeeklySchedule(active.id).first()
            schedule.forEach { scheduleForSlotInternal(it, now) }

            val deadlines = container.deadlineRepository.observeDeadlines(active.id).first()
            deadlines.filterNot { it.isDone }.forEach { scheduleForDeadline(it, now) }
        }
    }

    fun scheduleForSlot(slot: ScheduleItem, now: Long = System.currentTimeMillis()) {
        scope.launch { scheduleForSlotInternal(slot, now) }
    }

    private suspend fun scheduleForSlotInternal(slot: ScheduleItem, now: Long) {
        val container = (appContext as? EelmooApp)?.container ?: return
        if (!container.settingsRepository.notificationsEnabled.first()) return
        val offset = container.settingsRepository.classReminderOffsetMinutes.first()
        val trigger = ReminderPlanner.nextClassReminder(now, slot, offset) ?: return
        enqueueReminder(
            name = "class-${slot.slotId}-$trigger",
            tag = TAG_CLASS,
            type = TYPE_CLASS,
            id = slot.slotId,
            triggerAt = trigger,
            now = now,
        )
    }

    override fun scheduleForDeadline(deadline: DeadlineEntity, now: Long) {
        val container = (appContext as? EelmooApp)?.container
        if (container != null) {
            scope.launch {
                if (!container.settingsRepository.notificationsEnabled.first()) {
                    cancelForDeadline(deadline.id)
                } else {
                    scheduleForDeadlineInternal(deadline, now)
                }
            }
            return
        }
        scheduleForDeadlineInternal(deadline, now)
    }

    private fun scheduleForDeadlineInternal(deadline: DeadlineEntity, now: Long) {
        if (deadline.isDone) {
            cancelForDeadline(deadline.id)
            return
        }
        val workManager = WorkManager.getInstance(appContext)
        workManager.cancelUniqueWork("deadline-reminder-${deadline.id}")
        workManager.cancelUniqueWork("deadline-overdue-${deadline.id}")
        ReminderPlanner.deadlineReminderAt(now, deadline.dueAt)?.let { trigger ->
            enqueueReminder(
                name = "deadline-reminder-${deadline.id}",
                tag = TAG_DEADLINE,
                type = TYPE_DEADLINE_REMINDER,
                id = deadline.id,
                triggerAt = trigger,
                now = now,
            )
        }
        val overdueTrigger = ReminderPlanner.deadlineOverdueAt(now, deadline.dueAt)
        enqueueReminder(
            name = "deadline-overdue-${deadline.id}",
            tag = TAG_DEADLINE,
            type = TYPE_DEADLINE_OVERDUE,
            id = deadline.id,
            triggerAt = overdueTrigger,
            now = now,
        )
    }

    override fun cancelForDeadline(deadlineId: Long) {
        val workManager = WorkManager.getInstance(appContext)
        workManager.cancelUniqueWork("deadline-reminder-$deadlineId")
        workManager.cancelUniqueWork("deadline-overdue-$deadlineId")
    }

    private fun enqueueReminder(
        name: String,
        tag: String,
        type: String,
        id: Long,
        triggerAt: Long,
        now: Long,
    ) {
        val delay = (triggerAt - now).coerceAtLeast(0L)
        val request = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInitialDelay(delay, TimeUnit.MILLISECONDS)
            .setInputData(
                Data.Builder()
                    .putString(KEY_TYPE, type)
                    .putLong(KEY_ID, id)
                    .build(),
            )
            .addTag(tag)
            .build()
        WorkManager.getInstance(appContext).enqueueUniqueWork(name, ExistingWorkPolicy.REPLACE, request)
    }

    companion object {
        const val TAG_CLASS = "eelmoo_class_reminder"
        const val TAG_DEADLINE = "eelmoo_deadline_reminder"
        const val KEY_TYPE = "type"
        const val KEY_ID = "id"
        const val TYPE_CLASS = "class"
        const val TYPE_DEADLINE_REMINDER = "deadline_reminder"
        const val TYPE_DEADLINE_OVERDUE = "deadline_overdue"
    }
}
