package id.eelmoo.app.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import id.eelmoo.app.data.repository.CourseRepositoryImpl
import id.eelmoo.app.data.repository.DeadlineRepositoryImpl
import id.eelmoo.app.data.repository.Ilmu2SyncRepositoryImpl
import id.eelmoo.app.data.repository.SemesterRepositoryImpl
import id.eelmoo.app.domain.model.Ilmu2CoursePayload
import id.eelmoo.app.domain.model.Ilmu2DeadlinePayload
import id.eelmoo.app.domain.model.KrsCourseRow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class Ilmu2SyncRepositoryTest {
    private lateinit var db: AppDatabase
    private lateinit var courseRepository: CourseRepositoryImpl
    private lateinit var deadlineRepository: DeadlineRepositoryImpl
    private lateinit var syncRepository: Ilmu2SyncRepositoryImpl
    private var semesterId: Long = 0

    @Before
    fun setUp() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        courseRepository = CourseRepositoryImpl(db)
        deadlineRepository = DeadlineRepositoryImpl(db)
        syncRepository = Ilmu2SyncRepositoryImpl(db)
        semesterId = SemesterRepositoryImpl(db).ensureInitial(1_700_000_000_000L).id
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun unmatchedCourseCreatesNoPlaceholder() = runTest {
        syncRepository.applyCourses(
            semesterId,
            listOf(Ilmu2CoursePayload(courseId = 99L, title = "Algoritma")),
        )

        assertTrue(db.courseDao().getBySemester(semesterId).isEmpty())
        assertEquals("Algoritma", db.ilmu2CourseDao().getById(99L)?.title)
    }

    @Test
    fun unmatchedDeadlineHasNullCourseId() = runTest {
        syncRepository.applyDeadlines(semesterId, listOf(deadlinePayload(courseId = 99L)))

        assertNull(deadlineRepository.observeDeadlines(semesterId).first().single().courseId)
    }

    @Test
    fun matchedDeadlineResolvesLocalCourseId() = runTest {
        val courseId = courseRepository.addCourse(
            semesterId,
            KrsCourseRow(kode = "SI231120", nama = "Algoritma", kelas = "A"),
        )
        db.courseDao().update(db.courseDao().getById(courseId)!!.copy(ilmuCourseId = 42L))

        syncRepository.applyDeadlines(semesterId, listOf(deadlinePayload(courseId = 42L)))

        assertEquals(
            courseId,
            deadlineRepository.observeDeadlines(semesterId).first().single().courseId,
        )
    }

    @Test
    fun lecturerIsNotOverwrittenWhenNonBlank() = runTest {
        val courseId = courseRepository.addCourse(
            semesterId,
            KrsCourseRow(kode = "SI231121", nama = "Algoritma", kelas = "A", dosen = "Bu Ani"),
        )
        db.courseDao().update(db.courseDao().getById(courseId)!!.copy(ilmuCourseId = 7L))

        syncRepository.applyCourses(
            semesterId,
            listOf(Ilmu2CoursePayload(courseId = 7L, title = "Algoritma - Pak Baru", lecturer = "Pak Baru")),
        )

        val local = db.courseDao().getById(courseId)!!
        assertEquals("Bu Ani", local.dosen)
        assertEquals("Algoritma - Pak Baru", local.ilmuCourseName)
    }

    @Test
    fun blankLecturerIsFilledFromPayload() = runTest {
        val courseId = courseRepository.addCourse(
            semesterId,
            KrsCourseRow(kode = "SI231122", nama = "Algoritma", kelas = "A"),
        )
        db.courseDao().update(db.courseDao().getById(courseId)!!.copy(ilmuCourseId = 8L))

        syncRepository.applyCourses(
            semesterId,
            listOf(Ilmu2CoursePayload(courseId = 8L, title = "Algoritma - Bu Baru", lecturer = "Bu Baru")),
        )

        assertEquals("Bu Baru", db.courseDao().getById(courseId)!!.dosen)
    }

    @Test
    fun submittedAssignmentMarksTaskDone() = runTest {
        syncRepository.applyDeadlines(
            semesterId,
            listOf(deadlinePayload(courseId = null, isDone = true)),
        )

        assertTrue(deadlineRepository.observeDeadlines(semesterId).first().single().isDone)
    }

    @Test
    fun missingSubmissionSignalKeepsExistingDoneState() = runTest {
        syncRepository.applyDeadlines(
            semesterId,
            listOf(deadlinePayload(courseId = null, isDone = true)),
        )
        syncRepository.applyDeadlines(
            semesterId,
            listOf(deadlinePayload(courseId = null, isDone = null)),
        )

        assertTrue(deadlineRepository.observeDeadlines(semesterId).first().single().isDone)
    }

    @Test
    fun unsubmittedAssignmentClearsDoneState() = runTest {
        syncRepository.applyDeadlines(
            semesterId,
            listOf(deadlinePayload(courseId = null, isDone = true)),
        )
        syncRepository.applyDeadlines(
            semesterId,
            listOf(deadlinePayload(courseId = null, isDone = false)),
        )

        assertTrue(!deadlineRepository.observeDeadlines(semesterId).first().single().isDone)
    }

    private fun deadlinePayload(courseId: Long?, isDone: Boolean? = null) = Ilmu2DeadlinePayload(
        externalId = "event-$courseId",
        title = "Tugas",
        dueAt = 1_900_000_000_000L,
        component = "mod_assign",
        eventType = "due",
        url = null,
        courseId = courseId,
        courseName = "Algoritma",
        isDone = isDone,
    )
}
