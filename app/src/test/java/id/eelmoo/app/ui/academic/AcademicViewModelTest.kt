package id.eelmoo.app.ui.academic

import id.eelmoo.app.data.entity.CourseEntity
import id.eelmoo.app.data.entity.DeadlineEntity
import id.eelmoo.app.data.entity.ProfileEntity
import id.eelmoo.app.data.entity.SemesterEntity
import id.eelmoo.app.data.repository.CourseRepository
import id.eelmoo.app.data.repository.DeadlineRepository
import id.eelmoo.app.data.repository.ProfileDraftStore
import id.eelmoo.app.data.repository.ProfileRepository
import id.eelmoo.app.data.repository.SemesterRepository
import id.eelmoo.app.domain.model.KrsCourseRow
import id.eelmoo.app.domain.model.KrsImportResult
import id.eelmoo.app.domain.model.RolloverResult
import id.eelmoo.app.domain.model.RolloverTarget
import id.eelmoo.app.domain.model.ScheduleItem
import id.eelmoo.app.domain.model.SiamikProfilePayload
import id.eelmoo.app.domain.model.Term
import id.eelmoo.app.ui.MainDispatcherRule
import id.eelmoo.app.ui.profile.ProfileViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class AcademicViewModelTest {
    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val active = SemesterEntity(
        id = 1,
        academicYear = "2026/2027",
        term = Term.GANJIL,
        number = 5,
        isActive = true,
        createdAt = 0,
    )
    private val archived = SemesterEntity(
        id = 2,
        academicYear = "2025/2026",
        term = Term.GENAP,
        number = 4,
        isActive = false,
        createdAt = 0,
        archivedAt = 10,
    )

    @Test
    fun profileSemesterIsDerivedFromActiveSemester() = runTest(mainDispatcher.testDispatcher) {
        val vm = AcademicViewModel(
            profileRepository = FakeProfileRepository(profile(nama = "Sari")),
            semesterRepository = FakeSemesterRepository(active = active, archived = listOf(archived)),
            courseRepository = FakeCourseRepository(),
            deadlineRepository = FakeDeadlineRepository(),
        )
        advanceUntilIdle()

        val state = vm.uiState.value
        assertEquals("Sari", state.profile?.nama)
        assertEquals(5, state.profileSemesterNumber)
        assertEquals("2026/2027", state.activeSemester?.academicYear)
    }

    @Test
    fun selectingArchivedSemesterShowsReadOnlyContent() = runTest(mainDispatcher.testDispatcher) {
        val courses = FakeCourseRepository(
            courses = mapOf(2L to listOf(course(20, "Arsip Kuliah"))),
            schedules = mapOf(2L to listOf(schedule(20, "Arsip Kuliah"))),
        )
        val deadlines = FakeDeadlineRepository(
            deadlines = mapOf(2L to listOf(deadline(20, "Tugas Arsip"))),
        )
        val vm = AcademicViewModel(
            profileRepository = FakeProfileRepository(null),
            semesterRepository = FakeSemesterRepository(active = active, archived = listOf(archived)),
            courseRepository = courses,
            deadlineRepository = deadlines,
        )
        advanceUntilIdle()

        vm.selectArchive(archived.id)
        advanceUntilIdle()

        val state = vm.uiState.value
        assertEquals(archived.id, state.selectedArchiveId)
        assertTrue(state.selectedArchiveIsReadOnly)
        assertEquals(listOf("Arsip Kuliah"), state.archiveCourses.map { it.nama })
        assertEquals(listOf("Arsip Kuliah"), state.archiveSchedule.map { it.courseName })
        assertEquals(listOf("Tugas Arsip"), state.archiveDeadlines.map { it.title })
    }

    @Test
    fun siamikDraftIsPreviewOnlyUntilAcceptedAndSaved() = runTest(mainDispatcher.testDispatcher) {
        val profileRepo = FakeProfileRepository(profile(nama = "Lama", npm = "111", prodi = "Informatika"))
        val semesterRepo = FakeSemesterRepository(active = active, archived = emptyList())
        val draftStore = ProfileDraftStore()
        val vm = ProfileViewModel(
            profileRepository = profileRepo,
            semesterRepository = semesterRepo,
            profileDraftStore = draftStore,
        )
        advanceUntilIdle()

        draftStore.set(SiamikProfilePayload(nama = "Baru", npm = "222", prodi = "Sistem Informasi"))
        advanceUntilIdle()

        val preview = vm.uiState.value
        assertTrue(preview.showDraftConfirmation)
        assertEquals("Baru", preview.draftPreview?.nama)
        assertEquals("Lama", preview.nama)
        assertNull(profileRepo.saved)

        vm.acceptDraft()
        advanceUntilIdle()
        assertEquals("Baru", vm.uiState.value.nama)
        assertEquals("222", vm.uiState.value.npm)
        assertFalse(vm.uiState.value.showDraftConfirmation)
        assertNull(profileRepo.saved)

        vm.save()
        advanceUntilIdle()
        assertEquals("Baru", profileRepo.saved?.nama)
        assertEquals("Sistem Informasi", profileRepo.saved?.prodi)
        assertEquals("222", profileRepo.saved?.npm)
    }

    private fun profile(nama: String, npm: String = "111", prodi: String = "Informatika") =
        ProfileEntity(id = 1, nama = nama, npm = npm, prodi = prodi, updatedAt = 0)

    private fun course(id: Long, nama: String) = CourseEntity(
        id = id,
        semesterId = 2,
        identityKey = "k-$id",
        nama = nama,
        createdAt = 0,
        updatedAt = 0,
    )

    private fun schedule(courseId: Long, name: String) = ScheduleItem(
        slotId = 1,
        courseId = courseId,
        courseName = name,
        room = "R1",
        lecturer = null,
        dayOfWeek = 1,
        startMinutes = 480,
        endMinutes = 600,
    )

    private fun deadline(courseId: Long, title: String) = DeadlineEntity(
        id = 9,
        semesterId = 2,
        courseId = courseId,
        externalId = "e-$courseId",
        title = title,
        dueAt = 0,
        component = "mod_assign",
        eventType = "due",
        syncedAt = 0,
    )
}

private class FakeProfileRepository(initial: ProfileEntity?) : ProfileRepository {
    private val state = MutableStateFlow(initial)
    var saved: ProfileEntity? = null

    override fun observeProfile(): Flow<ProfileEntity?> = state
    override suspend fun saveProfile(profile: ProfileEntity) {
        saved = profile
        state.value = profile
    }
}

private class FakeSemesterRepository(
    private val active: SemesterEntity?,
    private val archived: List<SemesterEntity>,
) : SemesterRepository {
    var activeNumberUpdate: Int? = null
    var rolloverCalls = 0

    override fun observeActive(): Flow<SemesterEntity?> = flowOf(active)
    override fun observeArchived(): Flow<List<SemesterEntity>> = flowOf(archived)
    override suspend fun getActive(): SemesterEntity? = active
    override suspend fun ensureInitial(now: Long): SemesterEntity = active ?: error("no active")
    override suspend fun updateActiveNumber(number: Int) {
        activeNumberUpdate = number
    }
    override suspend fun rollover(target: RolloverTarget, now: Long): RolloverResult {
        rolloverCalls++
        error("not used")
    }
}

private class FakeCourseRepository(
    private val courses: Map<Long, List<CourseEntity>> = emptyMap(),
    private val schedules: Map<Long, List<ScheduleItem>> = emptyMap(),
) : CourseRepository {
    override fun observeCourses(semesterId: Long): Flow<List<CourseEntity>> = flowOf(courses[semesterId].orEmpty())
    override fun observeWeeklySchedule(semesterId: Long): Flow<List<ScheduleItem>> = flowOf(schedules[semesterId].orEmpty())
    override suspend fun importCourses(semesterId: Long, rows: List<KrsCourseRow>): KrsImportResult = error("not used")
    override suspend fun addCourse(semesterId: Long, row: KrsCourseRow): Long = error("not used")
    override suspend fun updateCourse(courseId: Long, row: KrsCourseRow) = Unit
    override suspend fun deleteCourse(courseId: Long) = Unit
    override suspend fun addScheduleSlot(courseId: Long, dayOfWeek: Int, startMinutes: Int, endMinutes: Int, room: String?, note: String?) = Unit
    override suspend fun updateScheduleSlot(slotId: Long, dayOfWeek: Int, startMinutes: Int, endMinutes: Int, room: String?, note: String?) = Unit
    override suspend fun deleteScheduleSlot(slotId: Long) = Unit
    override suspend fun linkIlmuCourse(courseId: Long, ilmuCourseId: Long, lecturer: String?) = Unit
}

private class FakeDeadlineRepository(
    private val deadlines: Map<Long, List<DeadlineEntity>> = emptyMap(),
) : DeadlineRepository {
    override fun observeDeadlines(semesterId: Long): Flow<List<DeadlineEntity>> = flowOf(deadlines[semesterId].orEmpty())
    override suspend fun setDone(deadlineId: Long, done: Boolean) = Unit
}
