package id.eelmoo.app.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import id.eelmoo.app.data.prefs.SecureCredentialStore
import id.eelmoo.app.data.repository.KrsDraftStore
import id.eelmoo.app.data.repository.ProfileDraftStore
import id.eelmoo.app.data.repository.SemesterRepositoryImpl
import id.eelmoo.app.domain.model.KrsCourseRow
import id.eelmoo.app.domain.model.KrsHeader
import id.eelmoo.app.domain.model.KrsImportDraft
import id.eelmoo.app.domain.model.SiamikProfilePayload
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class WipeAllDataTest {
    private lateinit var db: AppDatabase

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun wipeClearsRoomCredentialAndDrafts() = runTest {
        SemesterRepositoryImpl(db).ensureInitial(1_700_000_000_000L)
        assertTrue(db.semesterDao().getAll().isNotEmpty())
        val credentials = FakeCredentialStore().apply { saved = "21083010001" to "rahasia" }
        val krs = KrsDraftStore().apply {
            set(
                KrsImportDraft(
                    rows = listOf(KrsCourseRow(nama = "Algoritma", sks = 3)),
                    header = KrsHeader(nama = "Sari Uji"),
                ),
            )
        }
        val profile = ProfileDraftStore().apply {
            set(
                SiamikProfilePayload(
                    nama = "Sari Uji",
                    npm = "21083010001",
                    prodi = "Sistem Informasi",
                ),
            )
        }
        var webCleanupCalls = 0
        val wipe = WipeAllData(
            db = db,
            credentialStore = credentials,
            draftStores = listOf(krs, profile),
            dataStoreCleanup = { webCleanupCalls++ },
        )

        wipe.wipeAllData()

        assertTrue(db.semesterDao().getAll().isEmpty())
        assertEquals(1, credentials.clearCalls)
        assertNull(credentials.saved)
        assertNull(krs.draft.value)
        assertNull(profile.draft.value)
        assertEquals(1, webCleanupCalls)
    }

    private class FakeCredentialStore : SecureCredentialStore {
        var saved: Pair<String, String>? = null
        var clearCalls = 0
        override val hasCredentials = MutableStateFlow(false)

        override suspend fun save(npm: String, password: String) {
            saved = npm to password
            hasCredentials.value = true
        }

        override suspend fun read(): Pair<String, String>? = saved

        override suspend fun clear() {
            clearCalls++
            saved = null
            hasCredentials.value = false
        }
    }
}
