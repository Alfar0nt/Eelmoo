package id.eelmoo.app

import android.content.Context
import id.eelmoo.app.core.network.AndroidConnectivityObserver
import id.eelmoo.app.core.network.ConnectivityObserver
import id.eelmoo.app.core.notifications.NotificationPublisher
import id.eelmoo.app.core.notifications.ReminderScheduler
import id.eelmoo.app.core.notifications.WorkManagerReminderScheduler
import id.eelmoo.app.core.security.TinkCredentialCipher
import android.webkit.CookieManager
import android.webkit.WebStorage
import android.webkit.WebView
import id.eelmoo.app.data.AppDatabase
import id.eelmoo.app.data.WipeAllData
import id.eelmoo.app.data.krs.AndroidKrsOcrExtractor
import id.eelmoo.app.data.krs.KrsOcrExtractor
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
import id.eelmoo.app.data.repository.SiamikAcademicRepository
import id.eelmoo.app.data.repository.SiamikAcademicRepositoryImpl
import id.eelmoo.app.data.prefs.SecureCredentialStore
import id.eelmoo.app.data.prefs.SecureCredentialStoreImpl
import id.eelmoo.app.data.prefs.SettingsRepository
import id.eelmoo.app.data.prefs.SettingsRepositoryImpl
import id.eelmoo.app.data.prefs.SettingsStore
import id.eelmoo.app.data.remote.RemoteDataClient
import id.eelmoo.app.data.remote.RemoteDataSource
import id.eelmoo.app.data.repository.RemoteSyncRepository
import id.eelmoo.app.data.repository.UpdateRepository
import java.util.concurrent.TimeUnit
import okhttp3.OkHttpClient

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
    val siamikAcademicRepository: SiamikAcademicRepository = SiamikAcademicRepositoryImpl(database)
    val announcementRepository: AnnouncementRepository = AnnouncementRepositoryImpl(database)
    val roadmapRepository: RoadmapRepository = RoadmapRepositoryImpl(database)
    val connectivityObserver: ConnectivityObserver = AndroidConnectivityObserver(appContext)
    val krsDraftStore: KrsDraftStore = KrsDraftStore()
    val profileDraftStore: ProfileDraftStore = ProfileDraftStore()
    val krsOcrExtractor: KrsOcrExtractor by lazy { AndroidKrsOcrExtractor(appContext) }
    val notificationPublisher: NotificationPublisher by lazy { NotificationPublisher(appContext) }
    val reminderScheduler: ReminderScheduler by lazy { WorkManagerReminderScheduler(appContext) }
    val updateRepository: UpdateRepository by lazy { UpdateRepository(database.appMetaDao()) }
    val remoteDataSource: RemoteDataSource by lazy {
        RemoteDataClient(
            OkHttpClient.Builder()
                .connectTimeout(10, TimeUnit.SECONDS)
                .readTimeout(15, TimeUnit.SECONDS)
                .followRedirects(false)
                .build(),
            baseUrl = id.eelmoo.app.data.remote.RemoteConfig.BASE_URL,
        )
    }
    val wipeAllData: WipeAllData by lazy {
        WipeAllData(
            db = database,
            credentialStore = credentialStore,
            draftStores = listOf(krsDraftStore, profileDraftStore),
            dataStoreCleanup = {
                runCatching {
                    CookieManager.getInstance().removeAllCookies(null)
                    CookieManager.getInstance().flush()
                    WebStorage.getInstance().deleteAllData()
                    WebView(appContext).clearCache(true)
                }
            },
        )
    }
    val remoteSyncRepository: RemoteSyncRepository by lazy {
        RemoteSyncRepository(
            client = remoteDataSource,
            announcementRepository = announcementRepository,
            roadmapDao = database.roadmapDao(),
            settings = settingsRepository,
            notifier = notificationPublisher,
            updateRepository = updateRepository,
        )
    }
}
