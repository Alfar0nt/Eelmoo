package id.eelmoo.app

import android.app.Application
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import id.eelmoo.app.core.notifications.NotificationChannels
import id.eelmoo.app.widget.WidgetRefreshWorker
import id.eelmoo.app.work.PeriodicReminderWorker
import id.eelmoo.app.work.RemoteRefreshWorker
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
        val workManager = WorkManager.getInstance(this)
        val widgetRequest = PeriodicWorkRequestBuilder<WidgetRefreshWorker>(15, TimeUnit.MINUTES).build()
        workManager.enqueueUniquePeriodicWork(
            "eelmoo-periodic-safety",
            ExistingPeriodicWorkPolicy.KEEP,
            widgetRequest,
        )
        val remoteRequest = PeriodicWorkRequestBuilder<RemoteRefreshWorker>(24, TimeUnit.HOURS)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .build()
        workManager.enqueueUniquePeriodicWork(
            "eelmoo_remote_refresh",
            ExistingPeriodicWorkPolicy.UPDATE,
            remoteRequest,
        )
        val reminderRequest = PeriodicWorkRequestBuilder<PeriodicReminderWorker>(12, TimeUnit.HOURS).build()
        workManager.enqueueUniquePeriodicWork(
            "eelmoo_periodic_reminder",
            ExistingPeriodicWorkPolicy.UPDATE,
            reminderRequest,
        )
    }
}
