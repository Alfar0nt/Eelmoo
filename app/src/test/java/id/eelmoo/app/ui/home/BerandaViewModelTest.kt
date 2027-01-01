package id.eelmoo.app.ui.home

import id.eelmoo.app.core.network.ConnectivityObserver
import id.eelmoo.app.data.entity.AnnouncementEntity
import id.eelmoo.app.data.entity.CourseEntity
import id.eelmoo.app.data.entity.DeadlineEntity
import id.eelmoo.app.data.entity.ProfileEntity
import id.eelmoo.app.data.entity.SemesterEntity
import id.eelmoo.app.data.repository.AnnouncementRepository
import id.eelmoo.app.data.repository.CourseRepository
import id.eelmoo.app.data.repository.DeadlineRepository
import id.eelmoo.app.data.repository.Ilmu2SyncRepository
import id.eelmoo.app.data.repository.ProfileRepository
import id.eelmoo.app.data.repository.SemesterRepository
import id.eelmoo.app.domain.model.Ilmu2CoursePayload
import id.eelmoo.app.domain.model.Ilmu2DeadlinePayload
import id.eelmoo.app.domain.model.PromptState
import id.eelmoo.app.domain.model.ScheduleItem
import id.eelmoo.app.domain.model.Term
import id.eelmoo.app.ui.MainDispatcherRule
import java.time.ZoneId
import java.time.ZonedDateTime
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
class BerandaViewModelTest {
    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val now = ZonedDateTime.of(2026, 12, 30, 8, 0, 0, 0, ZoneId.of("Asia/Jakarta"))
        .toInstant().toEpochMilli()
    private val active = SemesterEntity(
        id = 1,
        academicYear = "2026/2027",
        term = Term.GANJIL,
        number = 5,
        isActive = true,
        createdAt = 0,
    )

    @Test
    fun loadingCompletesAfterLocalEmission() = runTest(mainDispatcher.testDispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        assertFalse(vm.uiState.value.loading.isInitialLoading)
        assertTrue(vm.uiState.value.loading.hasCachedContent)
    }

    @Test
    fun offlineBannerStateIsTrueWhenConnectivityOffline() = runTest(mainDispatcher.testDispatcher) {
        val vm = viewModel(online = false)
        advanceUntilIdle()

        assertTrue(vm.uiState.value.offline)
    }

    @Test
    fun nextClassAndNearestDeadlineComeFromActiveSemesterOnly() =
        runTest(mainDispatcher.testDispatcher) {
            val course = FakeCourseRepository(
                schedules = mapOf(
                    1L to listOf(schedule("Algoritma", 540)),
                    2L to listOf(schedule("Arsip", 480)),
                ),
            )
            val deadlines = FakeDeadlineRepository(
                deadlines = mapOf(
                    1L to listOf(deadline(1, "Tugas aktif", now - 60_000)),
                    2L to listOf(deadline(2, "Tugas arsip", now - 120_000)),
                ),
            )
            val vm = viewModel(course = course, deadlines = deadlines)
            advanceUntilIdle()

            val state = vm.uiState.value
            assertEquals("Algoritma", state.todayClasses.first().courseName)
            assertEquals(1, state.todayClassTotal)
            assertEquals(TodayClassStatus.NEXT, state.todayClasses.first().status)
            assertEquals("Tugas aktif", state.nearestDeadline?.title)
            assertTrue(state.nearestDeadline?.overdue == true)
        }

    @Test
    fun todayClassesHideFinishedShowOngoingAndCapAtTwo() =
        runTest(mainDispatcher.testDispatcher) {
            val course = FakeCourseRepository(
                schedules = mapOf(
                    1L to listOf(
                        schedule("Sudah Lewat", 300).copy(endMinutes = 460),
                        schedule("Sedang Jalan", 460).copy(endMinutes = 540),
                        schedule("Berikutnya", 560).copy(endMinutes = 640),
                        schedule("Nanti", 700).copy(endMinutes = 780),
                    ),
                ),
            )
            val vm = viewModel(course = course)
            advanceUntilIdle()

            val state = vm.uiState.value
            assertEquals(3, state.todayClassTotal)
            assertEquals(listOf("Sedang Jalan", "Berikutnya"), state.todayClasses.map { it.courseName })
            assertEquals(TodayClassStatus.ONGOING, state.todayClasses[0].status)
            assertEquals(TodayClassStatus.NEXT, state.todayClasses[1].status)
        }

    @Test
    fun emptyStatesUseIndonesianCopy() = runTest(mainDispatcher.testDispatcher) {
        val vm = viewModel(course = FakeCourseRepository(emptyMap()), deadlines = FakeDeadlineRepository(emptyMap()))
        advanceUntilIdle()

        val state = vm.uiState.value
        assertTrue(state.todayClasses.isEmpty())
        assertEquals(0, state.todayClassTotal)
        assertNull(state.nearestDeadline)
        assertEquals("Tidak ada kelas hari ini", state.nextClassEmptyMessage)
        assertEquals("Belum ada tenggat", state.deadlineEmptyMessage)
        assertTrue(state.profilePrompt)
    }

    @Test
    fun profileNameIsExposedForAvatarInitials() = runTest(mainDispatcher.testDispatcher) {
        val vm = viewModel(
            profile = ProfileEntity(nama = "Sari Uji", npm = "21083010001", prodi = "Informatika", updatedAt = 0),
        )
        advanceUntilIdle()

        val state = vm.uiState.value
        assertEquals("Sari Uji", state.profileName)
        assertTrue(!state.profilePrompt)
    }

    @Test
    fun setupChecklistReflectsActiveCoursesIlmu2CacheAndProfile() =
        runTest(mainDispatcher.testDispatcher) {
            val course = CourseEntity(
                id = 5,
                semesterId = 1,
                identityKey = "BASIS DATA",
                nama = "Basis Data",
                createdAt = 0,
                updatedAt = 0,
            )
            val vm = viewModel(
                course = FakeCourseRepository(
                    schedules = mapOf(1L to emptyList()),
                    courses = mapOf(1L to listOf(course)),
                ),
                ilmu2Courses = 2,
            )
            advanceUntilIdle()

            val setup = vm.uiState.value.setup
            assertEquals(listOf("profile", "schedule"), setup.map { it.key })
            assertEquals(SetupChecklist.SCHEDULE_HINT, setup.last().hint)
        }

    private fun viewModel(
        online: Boolean = true,
        course: FakeCourseRepository = FakeCourseRepository(mapOf(1L to listOf(schedule("Algoritma", 540)))),
        deadlines: FakeDeadlineRepository = FakeDeadlineRepository(emptyMap()),
        profile: ProfileEntity? = null,
        ilmu2Courses: Int = 0,
    ) = BerandaViewModel(
        semesterRepository = FakeSemesterRepository(active),
        courseRepository = course,
        deadlineRepository = deadlines,
        announcementRepository = FakeAnnouncementRepository(),
        profileRepository = FakeProfileRepository(profile),
        ilmu2SyncRepository = FakeIlmu2SyncRepository(
            List(ilmu2Courses) { Ilmu2CoursePayload(courseId = it.toLong(), title = "Ilmu2 ${it + 1}") },
        ),
        connectivityObserver = FakeConnectivity(online),
        nowProvider = { now },
        zone = ZoneId.of("Asia/Jakarta"),
    )

    private fun schedule(name: String, startMinutes: Int) = ScheduleItem(
        slotId = startMinutes.toLong(),
        courseId = 10,
        courseName = name,
        room = "Lab 3",
        lecturer = "Bu Ani",
        dayOfWeek = 3,
        startMinutes = startMinutes,
        endMinutes = startMinutes + 100,
    )

    private fun deadline(id: Long, title: String, dueAt: Long) = DeadlineEntity(
        id = id,
        semesterId = 1,
        externalId = "event-$id",
        title = title,
        dueAt = dueAt,
        component = "mod_assign",
        eventType = "due",
        syncedAt = 0,
    )
}

private class FakeSemesterRepository(private val active: SemesterEntity?) : SemesterRepository {
    override fun observeActive(): Flow<SemesterEntity?> = flowOf(active)
    override fun observeArchived(): Flow<List<SemesterEntity>> = flowOf(emptyList())
    override suspend fun getActive(): SemesterEntity? = active
    override suspend fun ensureInitial(now: Long): SemesterEntity = error("not used")
    override suspend fun updateActiveNumber(number: Int) = Unit
    override suspend fun rollover(target: id.eelmoo.app.domain.model.RolloverTarget, now: Long) = error("not used")
}

private class FakeCourseRepository(
    private val schedules: Map<Long, List<ScheduleItem>>,
    private val courses: Map<Long, List<CourseEntity>> = emptyMap(),
) : CourseRepository {
    override fun observeCourses(semesterId: Long): Flow<List<CourseEntity>> = flowOf(courses[semesterId].orEmpty())
    override fun observeWeeklySchedule(semesterId: Long): Flow<List<ScheduleItem>> = flowOf(schedules[semesterId].orEmpty())
    override suspend fun importCourses(semesterId: Long, rows: List<id.eelmoo.app.domain.model.KrsCourseRow>) = error("not used")
    override suspend fun addCourse(semesterId: Long, row: id.eelmoo.app.domain.model.KrsCourseRow): Long = error("not used")
    override suspend fun updateCourse(courseId: Long, row: id.eelmoo.app.domain.model.KrsCourseRow) = Unit
    override suspend fun deleteCourse(courseId: Long) = Unit
    override suspend fun addScheduleSlot(courseId: Long, dayOfWeek: Int, startMinutes: Int, endMinutes: Int, room: String?, note: String?) = Unit
    override suspend fun updateScheduleSlot(slotId: Long, dayOfWeek: Int, startMinutes: Int, endMinutes: Int, room: String?, note: String?) = Unit
    override suspend fun deleteScheduleSlot(slotId: Long) = Unit
    override suspend fun linkIlmuCourse(courseId: Long, ilmuCourseId: Long, lecturer: String?) = Unit
}

private class FakeDeadlineRepository(
    deadlines: Map<Long, List<DeadlineEntity>>,
) : DeadlineRepository {
    private val data = deadlines.mapValues { (_, list) -> MutableStateFlow(list) }.toMutableMap()

    override fun observeDeadlines(semesterId: Long): Flow<List<DeadlineEntity>> = data[semesterId] ?: flowOf(emptyList())
    override suspend fun setDone(deadlineId: Long, done: Boolean) = Unit
}

private class FakeIlmu2SyncRepository(
    private val cached: List<Ilmu2CoursePayload>,
) : Ilmu2SyncRepository {
    override fun observeCachedCourses(): Flow<List<Ilmu2CoursePayload>> = flowOf(cached)
    override suspend fun applyCourses(semesterId: Long, courses: List<Ilmu2CoursePayload>): Int = error("not used")
    override suspend fun applyDeadlines(semesterId: Long, deadlines: List<Ilmu2DeadlinePayload>): Int = error("not used")
}

private class FakeAnnouncementRepository : AnnouncementRepository {
    override fun observeVisible(now: Long): Flow<List<AnnouncementEntity>> = flowOf(emptyList())
    override fun observePendingRollover(now: Long): Flow<AnnouncementEntity?> = flowOf(null)
    override suspend fun setPromptState(id: String, state: PromptState) = Unit
    override suspend fun upsertFromRemote(items: List<AnnouncementEntity>, now: Long) = emptyList<AnnouncementEntity>()
}

private class FakeProfileRepository(private val profile: ProfileEntity?) : ProfileRepository {
    override fun observeProfile(): Flow<ProfileEntity?> = flowOf(profile)
    override suspend fun saveProfile(profile: ProfileEntity) = Unit
}

private class FakeConnectivity(private val online: Boolean) : ConnectivityObserver {
    override val isOnline: Flow<Boolean> = flowOf(online)
}

