package id.eelmoo.app.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import id.eelmoo.app.data.repository.DeadlineRepositoryImpl
import id.eelmoo.app.data.repository.Ilmu2SyncRepositoryImpl
import id.eelmoo.app.data.repository.SemesterRepositoryImpl
import id.eelmoo.app.domain.model.Ilmu2DeadlinePayload
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class DeadlineRepositoryTest {
    private lateinit var db: AppDatabase
    private lateinit var repository: DeadlineRepositoryImpl
    private lateinit var syncRepository: Ilmu2SyncRepositoryImpl
    private var semesterId: Long = 0

    @Before
    fun setUp() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = DeadlineRepositoryImpl(db)
        syncRepository = Ilmu2SyncRepositoryImpl(db)
        semesterId = SemesterRepositoryImpl(db).ensureInitial(1_700_000_000_000L).id
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun setDoneSurvivesSecondIlmu2UpsertWithChangedTitle() = runTest {
        val payload = Ilmu2DeadlinePayload(
            externalId = "event-1",
            title = "Tugas 1",
            dueAt = 1_900_000_000_000L,
            component = "mod_assign",
            eventType = "due",
            url = "https://ilmu2.upnjatim.ac.id/mod/assign/view.php?id=1",
            courseId = null,
            courseName = "Algoritma",
        )
        syncRepository.applyDeadlines(semesterId, listOf(payload))
        val deadline = repository.observeDeadlines(semesterId).first().single()

        repository.setDone(deadline.id, true)
        syncRepository.applyDeadlines(semesterId, listOf(payload.copy(title = "Tugas 1 Revisi")))

        val updated = db.deadlineDao().getById(deadline.id)!!
        assertTrue(updated.isDone)
        assertEquals("Tugas 1 Revisi", updated.title)
    }
}
