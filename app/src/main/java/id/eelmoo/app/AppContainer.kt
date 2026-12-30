package id.eelmoo.app

import android.content.Context
import id.eelmoo.app.core.network.AndroidConnectivityObserver
import id.eelmoo.app.core.network.ConnectivityObserver
import id.eelmoo.app.core.notifications.NotificationPublisher
import id.eelmoo.app.core.notifications.ReminderScheduler
import id.eelmoo.app.core.notifications.WorkManagerReminderScheduler
import id.eelmoo.app.core.security.TinkCredentialCipher
import id.eelmoo.app.data.AppDatabase
import id.eelmoo.app.data.repository.AnnouncementRepository
import id.eelmoo.app.data.repository.AnnouncementRepositoryImpl
import id.eelmoo.app.data.repository.CourseRepository
import id.eelmoo.app.data.repository.CourseRepositoryImpl
import id.eelmoo.app.data.repository.DeadlineRepository
import id.eelmoo.app.data.repository.DeadlineRepositoryImpl
import id.eelmoo.app.data.repository.Ilmu2SyncRepository
import id.eelmoo.app.data.repository.Ilmu2SyncRepositoryImpl
import id.eelmoo.app.data.repository.KrsDraftStore
import id.eelmoo.app.data.repository.ProfileDraftStore
import id.eelmoo.app.data.repository.ProfileRepository
import id.eelmoo.app.data.repository.ProfileRepositoryImpl
import id.eelmoo.app.data.repository.RoadmapRepository
import id.eelmoo.app.data.repository.RoadmapRepositoryImpl
import id.eelmoo.app.data.repository.SemesterRepository
import id.eelmoo.app.data.repository.SemesterRepositoryImpl
import id.eelmoo.app.data.prefs.SecureCredentialStore
import id.eelmoo.app.data.prefs.SecureCredentialStoreImpl
import id.eelmoo.app.data.prefs.SettingsRepository
import id.eelmoo.app.data.prefs.SettingsRepositoryImpl
import id.eelmoo.app.data.prefs.SettingsStore

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val database: AppDatabase = AppDatabase.create(appContext)
    val settingsRepository: SettingsRepository by lazy {
        SettingsRepositoryImpl(SettingsStore.create(appContext))
    }
    val credentialStore: SecureCredentialStore by lazy {
        SecureCredentialStoreImpl(appContext, TinkCredentialCipher(appContext))
    }
    val semesterRepository: SemesterRepository = SemesterRepositoryImpl(database)
    val courseRepository: CourseRepository = CourseRepositoryImpl(database)
    val deadlineRepository: DeadlineRepository = DeadlineRepositoryImpl(database)
    val profileRepository: ProfileRepository = ProfileRepositoryImpl(database)
    val ilmu2SyncRepository: Ilmu2SyncRepository = Ilmu2SyncRepositoryImpl(database)
    val announcementRepository: AnnouncementRepository = AnnouncementRepositoryImpl(database)
    val roadmapRepository: RoadmapRepository = RoadmapRepositoryImpl(database)
    val connectivityObserver: ConnectivityObserver = AndroidConnectivityObserver(appContext)
    val krsDraftStore: KrsDraftStore = KrsDraftStore()
    val profileDraftStore: ProfileDraftStore = ProfileDraftStore()
    val notificationPublisher: NotificationPublisher by lazy { NotificationPublisher(appContext) }
    val reminderScheduler: ReminderScheduler by lazy { WorkManagerReminderScheduler(appContext) }
}
