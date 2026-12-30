package id.eelmoo.app.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import id.eelmoo.app.data.repository.CourseRepository
import id.eelmoo.app.data.repository.CourseRepositoryImpl
import id.eelmoo.app.data.repository.SemesterRepositoryImpl
import id.eelmoo.app.domain.model.KrsCourseRow
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CourseRepositoryImportTest {
    private lateinit var db: AppDatabase
    private lateinit var repository: CourseRepository
    private var semesterId: Long = 0

    @Before
    fun setUp() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = CourseRepositoryImpl(db)
        semesterId = SemesterRepositoryImpl(db).ensureInitial(1_700_000_000_000L).id
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun reimportPreservesScheduleSlotsAndLecturer() = runTest {
        val row = KrsCourseRow(
            kode = "SI231110",
            nama = "Sistem Informasi",
            sks = 2,
            kelas = "A",
            ruang = "G1",
            dosen = "Bu Ani",
            dayOfWeek = 1,
            startMinutes = 480,
            endMinutes = 600,
        )
        val courseId = repository.addCourse(semesterId, row)
        val slotBefore = db.scheduleSlotDao().getForCourse(courseId).single()

        val result = repository.importCourses(
            semesterId,
            listOf(row.copy(nama = "Sistem Informasi Baru", sks = 3, ruang = "G2", dosen = null)),
        )

        assertEquals(0, result.added)
        assertEquals(1, result.updated)
        val updated = db.courseDao().getById(courseId)!!
        assertEquals("Sistem Informasi Baru", updated.nama)
        assertEquals(3, updated.sks)
        assertEquals("G2", updated.ruang)
        assertEquals("Bu Ani", updated.dosen)

        val slotsAfter = db.scheduleSlotDao().getForCourse(courseId)
        assertEquals(1, slotsAfter.size)
        assertEquals(slotBefore.id, slotsAfter.single().id)
    }

    @Test
    fun newRowWithoutDayTimeCreatesCourseOnly() = runTest {
        val result = repository.importCourses(
            semesterId,
            listOf(KrsCourseRow(kode = "SI231111", nama = "Basis Data", sks = 3, kelas = "B")),
        )

        assertEquals(1, result.added)
        assertEquals(0, result.updated)
        val course = db.courseDao().getBySemester(semesterId).single()
        assertNotNull(course)
        assertTrue(db.scheduleSlotDao().getForCourse(course.id).isEmpty())
    }

    @Test
    fun existingCourseWithoutSlotGetsOneFromImport() = runTest {
        val row = KrsCourseRow(kode = "SI231112", nama = "Jaringan", sks = 3, kelas = "C")
        val courseId = repository.addCourse(semesterId, row)

        repository.importCourses(
            semesterId,
            listOf(row.copy(dayOfWeek = 2, startMinutes = 600, endMinutes = 720)),
        )

        assertEquals(1, db.scheduleSlotDao().getForCourse(courseId).size)
    }

    @Test
    fun linkIlmuCourseStoresIdAndFillsLecturerOnlyWhenBlank() = runTest {
        val blank = repository.addCourse(
            semesterId,
            KrsCourseRow(kode = "SI231115", nama = "Interaksi Manusia Komputer", kelas = "A"),
        )
        repository.linkIlmuCourse(blank, ilmuCourseId = 55L, lecturer = "Bu Ani")
        val linked = db.courseDao().getById(blank)!!
        assertEquals(55L, linked.ilmuCourseId)
        assertEquals("Bu Ani", linked.dosen)

        val filled = repository.addCourse(
            semesterId,
            KrsCourseRow(kode = "SI231116", nama = "Basis Data", kelas = "B", dosen = "Pak Budi"),
        )
        repository.linkIlmuCourse(filled, ilmuCourseId = 56L, lecturer = "Bu Ani")
        val preserved = db.courseDao().getById(filled)!!
        assertEquals(56L, preserved.ilmuCourseId)
        assertEquals("Pak Budi", preserved.dosen)
    }

    @Test
    fun absentCourseIsNotDeleted() = runTest {
        val existingId = repository.addCourse(
            semesterId,
            KrsCourseRow(kode = "SI231113", nama = "Pemrograman", sks = 3, kelas = "D"),
        )

        repository.importCourses(
            semesterId,
            listOf(KrsCourseRow(kode = "SI231114", nama = "Statistika", sks = 2, kelas = "E")),
        )

        assertNotNull(db.courseDao().getById(existingId))
    }
}
