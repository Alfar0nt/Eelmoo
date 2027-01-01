package id.eelmoo.app.data.remote

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import id.eelmoo.app.core.notifications.AnnouncementNotifier
import id.eelmoo.app.data.AppDatabase
import id.eelmoo.app.data.dao.AppMetaDao
import id.eelmoo.app.data.entity.AnnouncementEntity
import id.eelmoo.app.data.entity.AppMetaEntity
import id.eelmoo.app.data.prefs.SettingsRepository
import id.eelmoo.app.data.repository.AnnouncementRepositoryImpl
import id.eelmoo.app.data.repository.RemoteSyncRepository
import id.eelmoo.app.data.repository.UpdateRepository
import id.eelmoo.app.domain.model.PromptState
import id.eelmoo.app.domain.model.ThemeMode
import id.eelmoo.app.domain.model.VisualStyle
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class RemoteSyncRepositoryTest {
    private val now = 1798500000000L

    private fun updates(latest: Int = 2, min: Int = 1) = UpdatesDto(
        latestVersionCode = latest,
        latestVersionName = "2.0",
        minSupportedVersionCode = min,
        apkUrl = "https://github.com/Alfar0nt/Eelmoo/releases/latest",
        changelogId = "rilis",
    )

    private fun announcement(
        id: String = "a1",
        expiresAt: String? = null,
        action: RemoteActionDto? = null,
    ) = RemoteAnnouncementDto(
        id = id,
        title = "Pengumuman",
        body = "Isi",
        publishedAt = "2026-12-30T00:00:00+07:00",
        expiresAt = expiresAt,
        action = action,
    )

    private class FakeSettings : SettingsRepository {
        val style = MutableStateFlow(VisualStyle.NEO_BRUTALISM)
        val developer = MutableStateFlow(false)
        val onboarding = MutableStateFlow(false)
        val theme = MutableStateFlow(ThemeMode.DARK)
        val dynamic = MutableStateFlow(true)
        val offset = MutableStateFlow(15)
        val notifications = MutableStateFlow(true)
        val consent = MutableStateFlow(false)
        val autofill = MutableStateFlow(false)
        val lastAnnouncement = MutableStateFlow<Long?>(null)
        val lastUpdate = MutableStateFlow<Long?>(null)
        override val visualStyle: Flow<VisualStyle> = style
        override val developerMode: Flow<Boolean> = developer
        override val onboardingSeen: Flow<Boolean> = onboarding
        override val legalAccepted: Flow<Boolean> = kotlinx.coroutines.flow.MutableStateFlow(false)
        override val themeMode: Flow<ThemeMode> = theme
        override val dynamicColor: Flow<Boolean> = dynamic
        override val classReminderOffsetMinutes: Flow<Int> = offset
        override val notificationsEnabled: Flow<Boolean> = notifications
        override val consentNeverShowAgain: Flow<Boolean> = consent
        override val siamikAutofillEnabled: Flow<Boolean> = autofill
        override val lastAnnouncementCheckAt: Flow<Long?> = lastAnnouncement
        override val lastUpdateCheckAt: Flow<Long?> = lastUpdate
        override suspend fun setVisualStyle(style: VisualStyle) { this.style.value = style }
        override suspend fun setDeveloperMode(enabled: Boolean) { developer.value = enabled }
        override suspend fun setOnboardingSeen(seen: Boolean) { onboarding.value = seen }
        override suspend fun setLegalAccepted(accepted: Boolean) = Unit
        override suspend fun setThemeMode(mode: ThemeMode) { theme.value = mode }
        override suspend fun setDynamicColor(enabled: Boolean) { dynamic.value = enabled }
        override suspend fun setClassReminderOffsetMinutes(minutes: Int) { offset.value = minutes.coerceIn(5, 60) }
        override suspend fun setNotificationsEnabled(enabled: Boolean) { notifications.value = enabled }
        override suspend fun setConsentNeverShowAgain(never: Boolean) { consent.value = never }
        override suspend fun setSiamikAutofillEnabled(enabled: Boolean) { autofill.value = enabled }
        override suspend fun setLastAnnouncementCheckAt(epochMs: Long) { lastAnnouncement.value = epochMs }
        override suspend fun setLastUpdateCheckAt(epochMs: Long) { lastUpdate.value = epochMs }
    }

    private class FakeAppMetaDao : AppMetaDao {
        private val data = MutableStateFlow<Map<String, String>>(emptyMap())
        override suspend fun get(key: String): String? = data.value[key]
        override fun observe(key: String): Flow<String?> = data.map { it[key] }
        override suspend fun upsert(meta: AppMetaEntity) { data.value = data.value + (meta.key to meta.value) }
    }

    private class FakeNotifier : AnnouncementNotifier {
        val items = mutableListOf<AnnouncementEntity>()
        override fun notify(announcement: AnnouncementEntity) { items += announcement }
    }

    private class FakeRemote : RemoteDataSource {
        var updates: UpdatesDto? = null
        var announcements: AnnouncementsDto? = null
        var roadmap: RoadmapDto? = null
        var failUpdates = false
        override suspend fun fetchUpdates(): UpdatesDto = if (failUpdates) throw IOException("offline") else updates ?: throw IOException("no updates")
        override suspend fun fetchAnnouncements(): AnnouncementsDto = announcements ?: throw IOException("no announcements")
        override suspend fun fetchRoadmap(): RoadmapDto = roadmap ?: throw IOException("no roadmap")
    }

    private fun withRepo(block: suspend (RemoteSyncRepository, FakeNotifier, FakeSettings, AppDatabase, UpdateRepository) -> Unit) = runBlocking {
        val context: Context = ApplicationProvider.getApplicationContext()
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
        try {
            val notifier = FakeNotifier()
            val settings = FakeSettings()
            val updateRepository = UpdateRepository(FakeAppMetaDao())
            val remote = FakeRemote()
            val repo = RemoteSyncRepository(
                client = remote, announcementRepository = AnnouncementRepositoryImpl(db),
                roadmapDao = db.roadmapDao(), settings = settings, notifier = notifier,
                updateRepository = updateRepository,
            )
            block(repo, notifier, settings, db, updateRepository)
        } finally {
            db.close()
        }
    }

    @Test
    fun newAnnouncementNotifiesOnceAndPendingActionIsStored() = withRepo { repo, notifier, settings, db, _ ->
        val remote = FakeRemote().apply {
            updates = updates()
            announcements = AnnouncementsDto(listOf(announcement(action = RemoteActionDto("start_new_semester", "2026/2027", "Genap", 6))))
            roadmap = RoadmapDto(listOf(ProdiDto("informatika", "Informatika", listOf(MilestoneDto("PKL", "5-6", "s")))))
        }
        // rebind repo with remote that has data
        val r = RemoteSyncRepository(remote, AnnouncementRepositoryImpl(db), db.roadmapDao(), settings, notifier, UpdateRepository(FakeAppMetaDao()))
        val first = r.refresh(now)
        assertEquals(1, first.newAnnouncements.size)
        assertEquals(1, notifier.items.size)
        assertEquals(1, first.roadmapCount)
        assertEquals(now, settings.lastAnnouncement.value)
        val pending = AnnouncementRepositoryImpl(db).observePendingRollover(now).first()
        assertEquals("a1", pending?.id)
        assertEquals(PromptState.PENDING, pending?.promptState)
        val second = r.refresh(now + 1000)
        assertTrue(second.newAnnouncements.isEmpty())
        assertEquals(1, notifier.items.size)
    }

    @Test
    fun expiredAnnouncementIsNotInsertedOrNotified() = withRepo { _, notifier, settings, db, _ ->
        val remote = FakeRemote().apply {
            announcements = AnnouncementsDto(listOf(announcement(expiresAt = "2026-12-01T00:00:00+07:00")))
            roadmap = RoadmapDto(emptyList())
        }
        val r = RemoteSyncRepository(remote, AnnouncementRepositoryImpl(db), db.roadmapDao(), settings, notifier, UpdateRepository(FakeAppMetaDao()))
        val result = r.refresh(now)
        assertTrue(result.newAnnouncements.isEmpty())
        assertTrue(notifier.items.isEmpty())
        assertTrue(AnnouncementRepositoryImpl(db).observeVisible(now).first().isEmpty())
    }

    @Test
    fun oneEndpointFailureKeepsCachedUpdateDecisionAndSyncsOthers() = withRepo { _, notifier, settings, db, _ ->
        val remote = FakeRemote().apply {
            updates = updates(2, 1)
            announcements = AnnouncementsDto(listOf(announcement()))
            roadmap = RoadmapDto(listOf(ProdiDto("informatika", "Informatika", emptyList())))
        }
        val meta = FakeAppMetaDao()
        val r = RemoteSyncRepository(remote, AnnouncementRepositoryImpl(db), db.roadmapDao(), settings, notifier, UpdateRepository(meta))
        val first = r.refresh(now)
        assertTrue(first.updates is UpdateCheck.Optional)
        remote.failUpdates = true
        remote.announcements = AnnouncementsDto(listOf(announcement(id = "a2")))
        val second = r.refresh(now + 1000)
        assertTrue(second.updates is UpdateCheck.Optional)
        assertEquals(1, second.newAnnouncements.size)
        assertEquals(1, second.roadmapCount)
    }

    @Test
    fun updateRepositoryDecidesAndHandlesMalformedCache() = runBlocking {
        val dao = FakeAppMetaDao()
        val repo = UpdateRepository(dao)
        assertTrue(repo.decide(updates(2, 2), currentVersionCode = 1) is UpdateCheck.Blocking)
        assertTrue(repo.decide(updates(2, 1), currentVersionCode = 1) is UpdateCheck.Optional)
        assertTrue(repo.decide(updates(1, 1), currentVersionCode = 1) is UpdateCheck.None)
        repo.save(updates(2, 1))
        assertTrue(repo.observe(currentVersionCode = 1).first() is UpdateCheck.Optional)
        dao.upsert(AppMetaEntity("last_updates_json", "{broken"))
        assertTrue(repo.observe(currentVersionCode = 1).first() is UpdateCheck.None)
    }

    @Test
    fun remoteDataClientRejectsHttpBaseUrl() = runBlocking {
        val server = MockWebServer()
        server.start()
        try {
            val client = RemoteDataClient(OkHttpClient(), baseUrl = server.url("/").toString().removeSuffix("/"))
            var failed = false
            try {
                client.fetchUpdates()
            } catch (e: IOException) {
                failed = true
            }
            assertTrue(failed)
        } finally {
            server.shutdown()
        }
    }
}
