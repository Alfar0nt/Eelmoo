package id.eelmoo.app.widget

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import id.eelmoo.app.EelmooApp

class WidgetRefreshWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        WidgetUpdater.updateAll(applicationContext)
        (applicationContext as? EelmooApp)?.container?.reminderScheduler?.rebuildAll()
        return Result.success()
    }
}
