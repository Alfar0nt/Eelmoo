package id.eelmoo.app.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import id.eelmoo.app.EelmooApp

class PeriodicReminderWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val container = (applicationContext as? EelmooApp)?.container ?: return Result.success()
        runCatching { container.reminderScheduler.rebuildAll() }
        return Result.success()
    }
}
