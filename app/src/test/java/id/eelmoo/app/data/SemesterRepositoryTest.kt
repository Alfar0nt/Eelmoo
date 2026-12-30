package id.eelmoo.app.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import id.eelmoo.app.data.repository.SemesterRepository
import id.eelmoo.app.data.repository.SemesterRepositoryImpl
import id.eelmoo.app.domain.model.RolloverTarget
import id.eelmoo.app.domain.model.Term
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SemesterRepositoryTest {
    private lateinit var db: AppDatabase
    private lateinit var repository: SemesterRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = SemesterRepositoryImpl(db)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun rolloverArchivesOldAndCreatesNew() = runTest {
        val old = repository.ensureInitial(1_700_000_000_000L)
        val now = 1_800_000_000_000L
        val target = RolloverTarget("2030/2031", Term.GANJIL, 9)

        val result = repository.rollover(target, now)

        assertTrue(result.created)
        assertFalse(result.reactivated)
        assertEquals(1, db.semesterDao().getAll().count { it.isActive })

        val active = repository.observeActive().first()!!
        assertEquals("2030/2031", active.academicYear)
        assertEquals(Term.GANJIL, active.term)
        assertEquals(9, active.number)
        assertNotEquals(old.id, active.id)

        val archived = repository.observeArchived().first().single { it.id == old.id }
        assertFalse(archived.isActive)
        assertEquals(now, archived.archivedAt)
    }

    @Test
    fun rolloverToExistingArchivedReactivatesWithoutDuplicate() = runTest {
        repository.ensureInitial(1_700_000_000_000L)
        val firstTarget = RolloverTarget("2031/2032", Term.GENAP, 10)
        val first = repository.rollover(firstTarget, 1_800_000_000_000L)
        repository.rollover(RolloverTarget("2032/2033", Term.GANJIL, 11), 1_810_000_000_000L)

        val reactivated = repository.rollover(firstTarget, 1_820_000_000_000L)

        assertFalse(reactivated.created)
        assertTrue(reactivated.reactivated)
        val active = repository.observeActive().first()!!
        assertEquals(first.semester.id, active.id)
        assertEquals(
            1,
            db.semesterDao().getAll().count {
                it.academicYear == firstTarget.academicYear && it.term == firstTarget.term
            },
        )
        assertEquals(1, db.semesterDao().getAll().count { it.isActive })
    }

    @Test
    fun rolloverToActiveTargetIsNoOp() = runTest {
        val active = repository.ensureInitial(1_700_000_000_000L)

        val result = repository.rollover(
            RolloverTarget(active.academicYear, active.term, active.number),
            1_800_000_000_000L,
        )

        assertFalse(result.created)
        assertFalse(result.reactivated)
        val current = repository.observeActive().first()!!
        assertEquals(active.id, current.id)
        assertNull(current.archivedAt)
        assertEquals(1, db.semesterDao().getAll().count { it.isActive })
    }
}
