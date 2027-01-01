package id.eelmoo.app.core.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import id.eelmoo.app.EelmooApp
import kotlinx.coroutines.flow.first

class ReminderWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val container = (applicationContext as? EelmooApp)?.container ?: return Result.success()
        if (!container.settingsRepository.notificationsEnabled.first()) return Result.success()
        val type = inputData.getString(WorkManagerReminderScheduler.KEY_TYPE) ?: return Result.success()
        val id = inputData.getLong(WorkManagerReminderScheduler.KEY_ID, -1L)
        if (id < 0) return Result.success()
        val publisher = NotificationPublisher(applicationContext)
        val active = container.semesterRepository.getActive() ?: return Result.success()

        return when (type) {
            WorkManagerReminderScheduler.TYPE_CLASS -> {
                val slot = container.courseRepository.observeWeeklySchedule(active.id).first()
                    .firstOrNull { it.slotId == id }
                if (slot != null) {
                    publisher.notifyClass(slot)
                    (container.reminderScheduler as? WorkManagerReminderScheduler)
                        ?.scheduleForSlot(slot, System.currentTimeMillis() + 1_000L)
                }
                Result.success()
            }
            WorkManagerReminderScheduler.TYPE_DEADLINE_REMINDER -> {
                val deadline = container.database.deadlineDao().getById(id)
                if (deadline != null && !deadline.isDone) {
                    publisher.notifyDeadline(deadline, overdue = false)
                }
                Result.success()
            }
            WorkManagerReminderScheduler.TYPE_DEADLINE_OVERDUE -> {
                val deadline = container.database.deadlineDao().getById(id)
                if (deadline != null && !deadline.isDone) {
                    publisher.notifyDeadline(deadline, overdue = true)
                }
                Result.success()
            }
            else -> Result.success()
        }
    }
}
