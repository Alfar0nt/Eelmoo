package id.eelmoo.app

import android.app.Application
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import id.eelmoo.app.core.notifications.NotificationChannels
import id.eelmoo.app.widget.WidgetRefreshWorker
import java.util.concurrent.TimeUnit

class EelmooApp : Application() {
    lateinit var container: AppContainer

    override fun onCreate() {
        super.onCreate()
        NotificationChannels.create(this)
        container = AppContainer(this)
        runCatching { container.reminderScheduler.rebuildAll() }
        runCatching { enqueuePeriodicRefresh() }
    }

    private fun enqueuePeriodicRefresh() {
        val request = PeriodicWorkRequestBuilder<WidgetRefreshWorker>(15, TimeUnit.MINUTES).build()
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "eelmoo-periodic-safety",
            ExistingPeriodicWorkPolicy.KEEP,
            request,
        )
    }
}
